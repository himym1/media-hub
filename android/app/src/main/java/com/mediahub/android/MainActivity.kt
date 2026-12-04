package com.mediahub.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mediahub.android.feature.tv.MediaHubTvApp
import com.mediahub.android.feature.tv.isTvDevice

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val tvMode = isTvDevice(this)
        setContent {
            if (tvMode) {
                MediaHubTvApp()
            } else {
                MediaHubApp()
            }
        }
    }
}
