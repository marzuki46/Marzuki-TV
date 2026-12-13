package com.marzuki.movietv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.marzuki.movietv.ui.AppRoot
import com.marzuki.movietv.ui.theme.MarzukiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            MarzukiTheme {
                AppRoot()
            }
        }
    }
}
