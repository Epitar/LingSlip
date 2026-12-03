package com.lingslip.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lingslip.app.R
import kotlinx.coroutines.delay

private val SplashBackgroundLight = Color(0xFFF3F7F5)
private val SplashBackgroundDark = Color(0xFF0E1418)
private val SloganColorLight = Color(0xFF46605B)
private val SloganColorDark = Color(0xFFC7D3CF)

/**
 * 轻量开屏遮罩：系统 SplashScreen 放行后接管同一视觉，Slogan 淡入、停留、再整体淡出。
 *
 * 时序：120ms 等待首帧稳定 → Logo 弹簧缩放 + 400ms 淡入 → 500ms 停留 → 300ms 淡出 → 从组合树移除。
 * 深浅色跟随应用主题（由 AppRoot 传入 darkTheme），与系统 Splash 及设置中的主题模式一致。
 * 全部动画在协程中完成，不阻塞主线程，底层 NavHost 与数据库 Flow 同时加载。
 */
@Composable
fun SplashOverlay(dark: Boolean, onFinished: () -> Unit) {
    val background = if (dark) SplashBackgroundDark else SplashBackgroundLight
    val sloganColor = if (dark) SloganColorDark else SloganColorLight

    var started by remember { mutableStateOf(false) }
    var sloganVisible by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(1f) }
    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.9f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splash-logo-scale"
    )

    LaunchedEffect(Unit) {
        delay(120)
        started = true
        sloganVisible = true
        delay(400 + 500)
        alpha.animateTo(0f, animationSpec = tween(300))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(2f)
            .graphicsLayer { this.alpha = alpha.value }
            .background(background)
            // 启动期吞掉点击，避免用户“隔空”点到下方医生列表。
            .pointerInput(Unit) { detectTapGestures(onTap = {}) },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_app_logo),
                contentDescription = "青苓笺",
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .clip(RoundedCornerShape(30.dp))
            )
            Spacer(Modifier.height(12.dp))
            AnimatedVisibility(
                visible = sloganVisible,
                enter = fadeIn(animationSpec = tween(400))
            ) {
                Text(
                    text = "青衿习案，指下成笺",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 4.sp,
                    color = sloganColor
                )
            }
        }
    }
}
