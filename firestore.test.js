const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function sampleNote(userId, override = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    categoryId: "cat_personal",
    pinned: true,
    lockMode: "NONE",
    titleCiphertext: "dGVzdC10aXRsZS1jaXBoZXI=",
    titleIv: "MTIzNDU2Nzg5MDEy",
    bodyCiphertext: "dGVzdC1ib2R5LWNpcGhlcg==",
    bodyIv: "MTIzNDU2Nzg5MDEy",
    noteSalt: "",
    wordCount: 10,
    charCount: 48,
    checklistTotal: 2,
    checklistDone: 1,
    clientCreatedAt: Date.now() - 5000,
    clientUpdatedAt: Date.now() - 2000,
    versionHash: "abcdef0123456789",
    createdAt: now,
    updatedAt: now,
    ...override,
  };
}

test("Unauthenticated users cannot read or write encrypted notes or backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/encrypted_notes`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/encrypted_notes/note-1`).set(sampleNote(ALICE_UID)));
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/vault_backups/latest`).get());
});

test("Owner can create, update, list, and delete encrypted notes with exact Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.doc(`users/${ALICE_UID}/encrypted_notes/note-1`);
  const payload = sampleNote(ALICE_UID);

  await assertSucceeds(ref.set(payload));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/encrypted_notes`).get());
  await assertSucceeds(
    ref.update({
      bodyCiphertext: "dXBkYXRlZC1jaXBoZXI=",
      clientUpdatedAt: Date.now() - 500,
      versionHash: "fedcba9876543210",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Rejects cross-user reads/writes, extra keys, future timestamps, and immutable field edits", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/encrypted_notes/bob-note`).set(sampleNote(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/encrypted_notes/bob-note`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/encrypted_notes/bob-note`).update({ pinned: false }));
  await assertFails(aliceDb.collection(`users/${BOB_UID}/encrypted_notes`).get());

  // Extra ghost field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/encrypted_notes/note-extra`).set({
      ...sampleNote(ALICE_UID),
      id: "note-extra",
    })
  );

  // Invalid lockMode rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/encrypted_notes/note-badmode`).set(
      sampleNote(ALICE_UID, { lockMode: "OPEN" })
    )
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/encrypted_notes/note-future`).set(
      sampleNote(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Mutating createdAt rejected
  const ownRef = aliceDb.doc(`users/${ALICE_UID}/encrypted_notes/note-imm`);
  await assertSucceeds(ownRef.set(sampleNote(ALICE_UID)));
  await assertFails(
    ownRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner can manage vault backup meta and categories; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const metaRef = aliceDb.doc(`users/${ALICE_UID}/vault_backups/latest`);
  await assertSucceeds(
    metaRef.set({
      userId: ALICE_UID,
      kdfSalt: "c2FsdDEyMzQ1Njc4OTA=",
      kdfIterations: 120000,
      cipher: "AES-256-GCM",
      schemaVersion: 2,
      noteCount: 3,
      categoryCount: 4,
      checksum: "abc123checksum",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/vault_backups/latest`).get());

  const catRef = aliceDb.doc(`users/${ALICE_UID}/categories/cat_work`);
  await assertSucceeds(
    catRef.set({
      userId: ALICE_UID,
      name: "Work",
      colorHex: 4294286859,
      defaultCategory: true,
      clientCreatedAt: Date.now() - 5000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/categories/cat_work`).delete());
});
