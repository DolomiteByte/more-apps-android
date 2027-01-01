package com.dolomitebyte.moreapps

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h760dp-xhdpi")
class MoreAppsScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun renderLightScreen() {
        render("more-apps-light.png", darkTheme = false)
    }

    @Test
    fun renderDarkScreen() {
        render("more-apps-dark.png", darkTheme = true)
    }

    private fun render(name: String, darkTheme: Boolean) {
        composeRule.setContent {
            com.dolomitebyte.alpine.components.theme.AlpineTheme(darkTheme = darkTheme) {
            MoreAppsPreviewTheme(darkTheme = darkTheme) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    MoreAppsScreen(
                        hostPackageName = DolomiteApp.THERABUDDY.packageName,
                        onBack = {},
                        onOpenApp = {},
                    )
                }
            }
            }
        }
        composeRule.waitForIdle()
        val bitmap = composeRule.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val width = view.width.coerceAtLeast(1)
            val height = view.height.coerceAtLeast(1)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { output ->
                view.draw(Canvas(output))
            }
        }
        val outputDir = File(System.getProperty("moreapps.screenshotDir") ?: "build/outputs/moreapps-screenshots")
        val output = File(outputDir, name)
        output.parentFile?.mkdirs()
        output.outputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "Failed to write $name" }
        }
        check(output.exists() && output.length() > 0L) { "$name was not written" }
    }
}
