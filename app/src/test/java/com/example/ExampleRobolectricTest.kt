package com.example

import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.services.AppUpdaterService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `main activity renders vault setup and keeps flag secure off by default`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("CipherVault").assertIsDisplayed()
    composeTestRule.activityRule.scenario.onActivity { activity ->
      val flags = activity.window.attributes.flags
      assertEquals(0, flags and WindowManager.LayoutParams.FLAG_SECURE)
    }
  }

  @Test
  fun `github updater parses repo slugs and compares versions accurately`() {
    assertEquals(
      "ganesh00030" to "CipherVault",
      AppUpdaterService.parseGitHubRepo("ganesh00030/CipherVault"),
    )
    assertEquals(
      "ganesh00030" to "CipherVault",
      AppUpdaterService.parseGitHubRepo("https://github.com/ganesh00030/CipherVault.git"),
    )
    assertNull(AppUpdaterService.parseGitHubRepo("https://evil.example/a/b/c"))
    assertNull(AppUpdaterService.parseGitHubRepo("../etc/passwd"))

    assertTrue(AppUpdaterService.compareSemanticVersions("v1.1", "1.0") > 0)
    assertTrue(AppUpdaterService.compareSemanticVersions("v1.10.0", "1.2.9") > 0)
    assertEquals(0, AppUpdaterService.compareSemanticVersions("v1.0.0", "1.0"))
    assertTrue(AppUpdaterService.compareSemanticVersions("v1.0-beta.1", "1.0") < 0)
    assertTrue(AppUpdaterService.compareSemanticVersions("v0.9", "1.0") < 0)

    assertTrue(AppUpdaterService.isGitHubApiUrl("https://api.github.com/repos/ganesh00030/CipherVault/releases/latest"))
    assertTrue(!AppUpdaterService.isGitHubApiUrl("https://objects.githubusercontent.com/some-asset"))
  }
}
