package com.akiskounellis.dailytasks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.akiskounellis.dailytasks.data.ThemePref
import com.akiskounellis.dailytasks.ui.DailyTasksApp
import com.akiskounellis.dailytasks.ui.DemoLaunch
import com.akiskounellis.dailytasks.ui.TasksViewModel
import com.akiskounellis.dailytasks.ui.theme.DailyTasksTheme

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
            DailyTasksTheme(darkTheme = dark) {
                DailyTasksApp(vm = vm, dark = dark, demo = demo)
            }
        }
    }
}
