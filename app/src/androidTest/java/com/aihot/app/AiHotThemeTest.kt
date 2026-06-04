package com.aihot.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.aihot.app.core.designsystem.AiHotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AiHotThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightThemeUsesBrandSkyPrimary() {
        var primary = Color.Unspecified

        composeRule.setContent {
            AiHotTheme(darkTheme = false) {
                primary = MaterialTheme.colorScheme.primary
                Text("light-theme-probe")
            }
        }

        composeRule.onNodeWithText("light-theme-probe").assertIsDisplayed()
        assertEquals(Color(0xFF0EA5E9), primary)
    }

    @Test
    fun darkThemeUsesBrandDarkPrimary() {
        var primary = Color.Unspecified

        composeRule.setContent {
            AiHotTheme(darkTheme = true) {
                primary = MaterialTheme.colorScheme.primary
                Text("dark-theme-probe")
            }
        }

        composeRule.onNodeWithText("dark-theme-probe").assertIsDisplayed()
        assertEquals(Color(0xFF7CD2F5), primary)
    }

    @Test
    fun typographyRendersWithLargeSystemFontScale() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                AiHotTheme(darkTheme = false) {
                    Text(
                        text = "large-font-probe",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }

        composeRule.onNodeWithText("large-font-probe").assertIsDisplayed()
    }
}
