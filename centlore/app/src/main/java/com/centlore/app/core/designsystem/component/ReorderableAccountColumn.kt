package com.centlore.app.core.designsystem.component

import android.os.SystemClock
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.centlore.app.core.model.Account

// 账户连续分组列表（支持长按浮起拖动重新排序，短按照常响应点击编辑，普通上下滑照常滚动页面）
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReorderableAccountColumn(
    accounts: List<Account>,
    onReorder: (orderedIds: List<String>) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 3.dp,
    itemContent: @Composable (account: Account, shape: RoundedCornerShape, isDragging: Boolean, onTapGuard: (() -> Unit) -> Unit) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacing.toPx() }

    val latestAccounts by rememberUpdatedState(accounts)
    val latestOnReorder by rememberUpdatedState(onReorder)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var draggedIds by remember { mutableStateOf<List<String>?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var lastDragEndUptimeMs by remember { mutableLongStateOf(0L) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }

    val displayAccounts = remember(accounts, draggedIds) {
        val activeIds = draggedIds
        if (activeIds == null) {
            accounts
        } else {
            val byId = accounts.associateBy { it.id }
            val ordered = activeIds.mapNotNull { byId[it] }
            val extras = accounts.filter { it.id !in activeIds }
            ordered + extras
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        displayAccounts.forEachIndexed { idx, acc ->
            key(acc.id) {
                val isDragging = draggingId == acc.id
                val rowShape = if (isDragging) {
                    RoundedCornerShape(22.dp)
                } else {
                    contiguousGroupItemShape(index = idx, count = displayAccounts.size)
                }
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.025f else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "reorder_scale_${acc.id}",
                )
                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 12.dp else 0.dp,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "reorder_elev_${acc.id}",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .onSizeChanged { itemHeights[acc.id] = it.height }
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = scale
                            scaleY = scale
                            shadowElevation = elevation.toPx()
                            shape = rowShape
                            clip = false
                        }
                        .pointerInput(acc.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (latestAccounts.size <= 1) return@detectDragGesturesAfterLongPress
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingId = acc.id
                                    draggedIds = latestAccounts.map { it.id }
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggingId != acc.id) return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                    val currentIds = draggedIds ?: return@detectDragGesturesAfterLongPress
                                    val curIdx = currentIds.indexOf(acc.id)
                                    if (curIdx < 0) return@detectDragGesturesAfterLongPress

                                    if (dragOffsetY > 0f && curIdx < currentIds.lastIndex) {
                                        val nextId = currentIds[curIdx + 1]
                                        val step = (itemHeights[nextId] ?: itemHeights[acc.id] ?: 160).toFloat() + spacingPx
                                        if (dragOffsetY > step * 0.5f) {
                                            val updated = currentIds.toMutableList()
                                            updated[curIdx] = nextId
                                            updated[curIdx + 1] = acc.id
                                            draggedIds = updated
                                            dragOffsetY -= step
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    } else if (dragOffsetY < 0f && curIdx > 0) {
                                        val prevId = currentIds[curIdx - 1]
                                        val step = (itemHeights[prevId] ?: itemHeights[acc.id] ?: 160).toFloat() + spacingPx
                                        if (dragOffsetY < -step * 0.5f) {
                                            val updated = currentIds.toMutableList()
                                            updated[curIdx] = prevId
                                            updated[curIdx - 1] = acc.id
                                            draggedIds = updated
                                            dragOffsetY += step
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val finalIds = draggedIds
                                    lastDragEndUptimeMs = SystemClock.uptimeMillis()
                                    draggingId = null
                                    dragOffsetY = 0f
                                    draggedIds = null
                                    if (finalIds != null && finalIds != latestAccounts.map { it.id }) {
                                        latestOnReorder(finalIds)
                                    }
                                },
                                onDragCancel = {
                                    lastDragEndUptimeMs = SystemClock.uptimeMillis()
                                    draggingId = null
                                    dragOffsetY = 0f
                                    draggedIds = null
                                },
                            )
                        },
                ) {
                    itemContent(acc, rowShape, isDragging) { action ->
                        if (draggingId == null && SystemClock.uptimeMillis() - lastDragEndUptimeMs > 180L) {
                            action()
                        }
                    }
                }
            }
        }
    }
}
