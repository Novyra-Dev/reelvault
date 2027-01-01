package org.reelvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.reelvault.ui.ReelvaultApp
import org.reelvault.ui.ReelvaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ReelvaultTheme {
                ReelvaultApp()
            }
        }
    }
}
