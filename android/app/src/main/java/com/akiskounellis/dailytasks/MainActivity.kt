package com.akiskounellis.dailytasks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.akiskounellis.dailytasks.data.ThemePref
import com.akiskounellis.dailytasks.ui.DailyTasksApp
import com.akiskounellis.dailytasks.ui.TasksViewModel
import com.akiskounellis.dailytasks.ui.theme.DailyTasksTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: TasksViewModel = viewModel()
            val pref by vm.themePref.collectAsStateWithLifecycle()
            val dark = when (pref) {
                ThemePref.SYSTEM -> isSystemInDarkTheme()
                ThemePref.LIGHT -> false
                ThemePref.DARK -> true
            }
            DailyTasksTheme(darkTheme = dark) {
                DailyTasksApp(vm = vm, dark = dark)
            }
        }
    }
}
