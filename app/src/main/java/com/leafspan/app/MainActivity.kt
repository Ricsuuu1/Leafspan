package com.leafspan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.leafspan.app.ui.LeafspanApp
import com.leafspan.app.ui.theme.LeafspanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LeafspanTheme {
                LeafspanApp()
            }
        }
    }
}
