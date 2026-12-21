package com.example.services

import android.util.Base64
import com.example.data.model.CryptoSpecs
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class CipherPayload(
    val ciphertextBase64: String,
    val ivBase64: String,
)

/**
 * Zero-knowledge client-side cryptography engine.
 * - AES-256-GCM authenticated encryption with unique 12-byte random IV per payload
 * - PBKDF2WithHmacSHA256 (120,000 iterations, random 16-byte salt)
 * - In-memory key cache only; explicitly zeroed on lock or timeout
 */
class CryptoService {
    private val secureRandom = SecureRandom()

    @Volatile
    private var inMemoryMasterKeyBytes: ByteArray? = null

    fun isUnlocked(): Boolean = inMemoryMasterKeyBytes != null

    fun generateSaltBase64(): String {
        val salt = ByteArray(CryptoSpecs.SALT_BYTES)
        secureRandom.nextBytes(salt)
        return encode(salt)
    }

    fun deriveKeyBytes(
        passphrase: CharArray,
        saltBytes: ByteArray,
        iterations: Int = CryptoSpecs.PBKDF2_ITERATIONS,
    ): ByteArray {
        val spec = PBEKeySpec(passphrase, saltBytes, iterations, CryptoSpecs.KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(CryptoSpecs.KDF_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Domain-separated verification hash so the actual AES encryption key is never stored on disk.
     */
    fun computeVerifierBase64(masterKeyBytes: ByteArray, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("CipherVault::Verifier::v2::".toByteArray(Charsets.UTF_8))
        digest.update(decode(saltBase64))
        digest.update(masterKeyBytes)
        return encode(digest.digest())
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    fun initializeSession(masterPassword: String, saltBase64: String, iterations: Int): Pair<String, ByteArray> {
        val chars = masterPassword.toCharArray()
        val keyBytes = try {
            deriveKeyBytes(chars, decode(saltBase64), iterations)
        } finally {
            chars.fill('\u0000')
        }
        val verifier = computeVerifierBase64(keyBytes, saltBase64)
        setInMemoryMasterKey(keyBytes)
        val callerCopy = keyBytes.copyOf()
        keyBytes.fill(0)
        return verifier to callerCopy
    }

    fun verifyAndUnlock(
        masterPassword: String,
        saltBase64: String,
        expectedVerifierBase64: String,
        iterations: Int,
    ): Boolean {
        val chars = masterPassword.toCharArray()
        val candidateBytes = try {
            deriveKeyBytes(chars, decode(saltBase64), iterations)
        } finally {
            chars.fill('\u0000')
        }
        val candidateVerifier = computeVerifierBase64(candidateBytes, saltBase64)
        return try {
            if (constantTimeEquals(candidateVerifier, expectedVerifierBase64)) {
                setInMemoryMasterKey(candidateBytes)
                true
            } else {
                false
            }
        } finally {
            candidateBytes.fill(0)
        }
    }

    fun verifyPassphraseOnly(
        passphrase: String,
        saltBase64: String,
        expectedVerifierBase64: String,
        iterations: Int,
    ): Boolean {
        val chars = passphrase.toCharArray()
        val candidateBytes = try {
            deriveKeyBytes(chars, decode(saltBase64), iterations)
        } finally {
            chars.fill('\u0000')
        }
        val verifier = computeVerifierBase64(candidateBytes, saltBase64)
        candidateBytes.fill(0)
        return constantTimeEquals(verifier, expectedVerifierBase64)
    }

    fun getSessionKeyCopy(): ByteArray? = inMemoryMasterKeyBytes?.copyOf()

    fun restoreSessionKey(keyBytes: ByteArray) {
        setInMemoryMasterKey(keyBytes.copyOf())
    }

    fun lockAndPurge() {
        inMemoryMasterKeyBytes?.fill(0)
        inMemoryMasterKeyBytes = null
    }

    fun encryptWithMasterKey(plaintext: String): CipherPayload {
        val keyBytes = inMemoryMasterKeyBytes ?: error("Vault is locked")
        return encrypt(plaintext, SecretKeySpec(keyBytes, "AES"))
    }

    fun decryptWithMasterKey(ciphertextBase64: String, ivBase64: String): String {
        val keyBytes = inMemoryMasterKeyBytes ?: error("Vault is locked")
        return decrypt(ciphertextBase64, ivBase64, SecretKeySpec(keyBytes, "AES"))
    }

    /**
     * One-time recovery helper strictly for notes created during the first-session bug
     * where the caller zeroed the aliased in-memory key buffer right after vault init.
     * AES-256-GCM 128-bit auth tag ensures only genuinely affected payloads succeed.
     */
    fun decryptWithLegacyZeroKey(ciphertextBase64: String, ivBase64: String): String? {
        if (inMemoryMasterKeyBytes == null) return null
        val zeroKey = ByteArray(CryptoSpecs.KEY_BITS / 8)
        return runCatching {
            decrypt(ciphertextBase64, ivBase64, SecretKeySpec(zeroKey, "AES"))
        }.getOrNull()
    }

    fun encryptWithCustomPin(plaintext: String, pin: String, noteSaltBase64: String): CipherPayload {
        val chars = pin.toCharArray()
        val keyBytes = try {
            deriveKeyBytes(chars, decode(noteSaltBase64), CryptoSpecs.PBKDF2_ITERATIONS)
        } finally {
            chars.fill('\u0000')
        }
        return try {
            encrypt(plaintext, SecretKeySpec(keyBytes, "AES"))
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decryptWithCustomPin(
        ciphertextBase64: String,
        ivBase64: String,
        pin: String,
        noteSaltBase64: String,
    ): String {
        val chars = pin.toCharArray()
        val keyBytes = try {
            deriveKeyBytes(chars, decode(noteSaltBase64), CryptoSpecs.PBKDF2_ITERATIONS)
        } finally {
            chars.fill('\u0000')
        }
        return try {
            decrypt(ciphertextBase64, ivBase64, SecretKeySpec(keyBytes, "AES"))
        } finally {
            keyBytes.fill(0)
        }
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun shortIvTag(ivBase64: String): String =
        if (ivBase64.length >= 8) ivBase64.take(8) else ivBase64

    fun computePasswordStrength(password: String): Int {
        if (password.isEmpty()) return 0
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() } && password.any { !it.isLetterOrDigit() }) score++
        return score.coerceIn(1, 4)
    }

    private fun setInMemoryMasterKey(bytes: ByteArray) {
        inMemoryMasterKeyBytes?.fill(0)
        inMemoryMasterKeyBytes = bytes.copyOf()
    }

    private fun encrypt(plaintext: String, key: SecretKey): CipherPayload {
        val iv = ByteArray(CryptoSpecs.IV_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(CryptoSpecs.GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return CipherPayload(
            ciphertextBase64 = encode(ciphertext),
            ivBase64 = encode(iv),
        )
    }

    private fun decrypt(ciphertextBase64: String, ivBase64: String, key: SecretKey): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(CryptoSpecs.GCM_TAG_BITS, decode(ivBase64))
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        val plainBytes = cipher.doFinal(decode(ciphertextBase64))
        return try {
            String(plainBytes, Charsets.UTF_8)
        } finally {
            plainBytes.fill(0)
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(b64: String): ByteArray = Base64.decode(b64, Base64.NO_WRAP)
}
