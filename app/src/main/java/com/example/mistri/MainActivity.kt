package com.example.mistri

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.mistri.core.Engine
import com.example.mistri.core.Owner
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t
import com.example.mistri.ui.MistriApp
import com.example.mistri.ui.MistriTheme
import com.example.mistri.ui.SplashScreen

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        Settings.init(this)
        Engine.init(this, t(Settings.lang, S.DEFAULT_MACHINE))
        Owner.init(this)
        if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MistriTheme {
                var splash by rememberSaveable { mutableStateOf(true) }
                if (splash) SplashScreen { splash = false } else MistriApp()
            }
        }
    }
}
