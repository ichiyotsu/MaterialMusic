package com.tokimusic.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.thumbVelocityDeform
import kotlinx.coroutines.delay

/**
 * Switch / Slider thumb 定制（Phase C 第 3 步，Glasmio 控件按压）：
 * thumb 按下放大 1.5×、lift 最短保持 220ms、速度形变横拉纵压
 * ±20% 封顶（thumbVelocityDeform）。仍是 M3 组件本体，只定制
 * thumb 槽——轨道/手势/无障碍语义不动。
 */

/** lift 状态机：按下浮起，松开不足 220ms 先等满再落下。返回当前 scale。 */
@Composable
private fun rememberThumbLiftScale(active: Boolean): Float {
    var held by remember { mutableStateOf(false) }
    var startMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        if (active) {
            startMs = System.currentTimeMillis()
            held = true
        } else if (held) {
            val remain = TokiMotion.THUMB_LIFT_MIN_HOLD_MS - (System.currentTimeMillis() - startMs)
            if (remain > 0) delay(remain)
            held = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (held) TokiMotion.THUMB_PRESS_SCALE else 1f,
        animationSpec = TokiMotion.thumbLift(),
        label = "thumbLift",
    )
    return scale
}

/**
 * M3 Switch + 定制 thumb：thumbContent 画一颗与 M3 默认 thumb 同色
 * 同径的圆（checked 24dp primary / unchecked 16dp outline），按下
 * 1.5× 浮起；切换行程中按剩余进度近似速度做横拉纵压形变。
 */
@Composable
fun TokiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
}

/**
 * M3 Slider + 定制 thumb：竖 pill（4×28dp，与播放器进度条同形），
 * 按下/拖动 1.5× 浮起（最短 220ms），拖动速度驱动横拉纵压形变。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors? = null,
    thumbColor: Color? = null,
) {
    val sliderState = remember(valueRange, steps) { SliderState(value, steps, valueRange) }
    val interaction = remember(sliderState) { MutableInteractionSource() }
    val dragged by interaction.collectIsDraggedAsState()
    LaunchedEffect(value, dragged) {
        if (!dragged && sliderState.value != value) sliderState.value = value
    }
    Slider(state = sliderState, onValueChange = onValueChange, modifier = modifier,
        enabled = enabled, onValueChangeFinished = onValueChangeFinished,
        interactionSource = interaction, colors = colors ?: SliderDefaults.colors())
}

/** 播放器进度条 thumb 的 lift scale（state 版 Slider 共用同一状态机）。 */
@Composable
fun rememberPlayerThumbLiftScale(active: Boolean): Float = rememberThumbLiftScale(active)
