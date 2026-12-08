package com.atanpa.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.atanpa.app.ui.AppRoot
import com.atanpa.app.ui.theme.AtanPaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtanPaTheme {
                AppRoot()
            }
        }
    }
}
