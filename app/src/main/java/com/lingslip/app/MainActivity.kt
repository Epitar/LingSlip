package com.lingslip.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.lingslip.app.ui.LingSlipRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 必须在 super.onCreate 之前安装，才能在首帧前接管系统闪屏。
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as LingSlipApp
        val startedAt = SystemClock.uptimeMillis()
        // 等 Compose 首帧渲染完成再放行；800ms 为防御性兜底，异常时也不会卡住启动。
        splash.setKeepOnScreenCondition {
            !app.uiReady && SystemClock.uptimeMillis() - startedAt < 800L
        }
        enableEdgeToEdge()
        setContent {
            LingSlipRoot(app)
        }
    }
}
