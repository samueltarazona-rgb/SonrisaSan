package com.sonrisasana.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sonrisasana.app.ui.AppNavegacion
import com.sonrisasana.app.ui.SonrisaSanaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonrisaSanaTheme {
                AppNavegacion()
            }
        }
    }
}
