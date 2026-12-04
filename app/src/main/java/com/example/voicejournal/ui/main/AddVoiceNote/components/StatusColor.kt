package com.example.voicejournal.ui.main.AddVoiceNote.components

import android.app.Activity
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun SetStatusBarContentColor(
    darkIcons: Boolean,
    navigationBarColor: Color? = null,
    darkNavigationBarIcons: Boolean? = null
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            if (navigationBarColor != null) {
                @Suppress("DEPRECATION")
                window.navigationBarColor = navigationBarColor.toArgb()
            }
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = darkIcons
            if (darkNavigationBarIcons != null) {
                insetsController.isAppearanceLightNavigationBars = darkNavigationBarIcons
            }
        }
    }
}