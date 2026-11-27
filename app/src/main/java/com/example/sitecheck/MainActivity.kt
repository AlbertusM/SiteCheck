package com.sitecheck.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sitecheck.app.ui.navigation.SiteCheckNavHost
import com.sitecheck.app.ui.theme.SiteCheckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SiteCheckTheme {
                SiteCheckNavHost()
            }
        }
    }
}