package com.ehan.widgetapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.ehan.widgetapp.ui.theme.WidgetAppTheme
import com.ehan.widgetapp.ui.screens.HomeScreen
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
    composeTestRule.setContent {
      // Robolectric does not provide Android's dynamic wallpaper color resources.
      WidgetAppTheme(dynamicColor = false) {
        HomeScreen(
          widgets = emptyList(),
          themeMode = "System",
          onAddWidgetClick = {},
          onLaunchApp = {},
          onPinWidgetToHome = {},
          onEditWidget = {},
          onDeleteWidget = {},
          onOpenSettings = {},
          getAppIconDrawable = { null },
          userMessageEvent = null
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
