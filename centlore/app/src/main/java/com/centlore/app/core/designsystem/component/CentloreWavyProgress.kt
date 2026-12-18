package com.centlore.app.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// M3 Expressive 官方日期波浪进度条（时光进度 · 非预算）：
// - 常驻事件/月度视角按 30 天周期推进，阶段性事件按起止日期天次推进
// - 进入视口时由 0f → targetProgress 弹簧推进；退到后台（ON_PAUSE）时振幅平滑归零以省电
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CentloreWavyProgress(
    targetProgress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
) {
    var hasEnteredViewport by remember { mutableStateOf(false) }
    var isForeground by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        hasEnteredViewport = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (hasEnteredViewport) targetProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "wavy_date_progress",
    )

    val animatedAmplitude by animateFloatAsState(
        targetValue = if (isForeground) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "wavy_date_amplitude",
    )

    LinearWavyProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
        color = activeColor,
        trackColor = trackColor,
        amplitude = { animatedAmplitude },
        wavelength = 16.dp,
        waveSpeed = 8.dp,
    )
}
