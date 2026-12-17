package com.ayushashutoshgupta.escapecall

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.ayushashutoshgupta.escapecall.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val settings = com.ayushashutoshgupta.escapecall.data.EscapeCallSettings(
        callerName = "Mom",
        callerNumber = "+1 (555) 349-8201",
        callerLocation = "Mobile",
        avatarKey = "mom"
    )
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        com.ayushashutoshgupta.escapecall.ui.call.FakeCallScreen(
          settings = settings,
          onAcceptCall = {},
          onDeclineCall = {},
          onEndCall = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
