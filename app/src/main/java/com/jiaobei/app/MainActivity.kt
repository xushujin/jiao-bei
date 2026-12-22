package com.jiaobei.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiaobei.app.ui.JiaoBeiRoot
import com.jiaobei.app.ui.MainViewModel
import com.jiaobei.app.ui.theme.JiaoBeiTheme
import com.jiaobei.app.ui.theme.JbTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as JiaoBeiApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            JiaoBeiTheme(themeId = settings.theme) {
                val palette = JbTheme.palette
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !palette.isDark
                        controller.isAppearanceLightNavigationBars = !palette.isDark
                    }
                }
                JiaoBeiRoot(viewModel = viewModel)
            }
        }
    }
}