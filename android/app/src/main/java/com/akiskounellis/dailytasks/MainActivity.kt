package com.akiskounellis.dailytasks

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.akiskounellis.dailytasks.data.ThemePref
import com.akiskounellis.dailytasks.ui.DailyTasksApp
import com.akiskounellis.dailytasks.ui.DemoLaunch
import com.akiskounellis.dailytasks.ui.TasksViewModel
import com.akiskounellis.dailytasks.ui.theme.DailyTasksTheme

/** The default navigation bar scrims used by enableEdgeToEdge for three-button navigation. */
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    private val vm: TasksViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Debug builds only: sample data for screenshots (see DemoLaunch).
        val demo = DemoLaunch.from(this, intent)
        if (demo != null) vm.startDemo(demo)
        setContent {
            val pref by vm.themePref.collectAsStateWithLifecycle()
            val dark = when (pref) {
                ThemePref.SYSTEM -> isSystemInDarkTheme()
                ThemePref.LIGHT -> false
                ThemePref.DARK -> true
            }
            // Status and navigation bar icons follow the app's theme, not only the system's, so they stay
            // visible when the in-app choice differs from the system setting.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose { }
            }
            DailyTasksTheme(darkTheme = dark) {
                DailyTasksApp(vm = vm, dark = dark, demo = demo)
            }
        }
    }
}
