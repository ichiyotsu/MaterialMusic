package com.tokimusic.app.ui.components

import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 预测性返回（2026-12-13 第 13 项）：Android 14+（API 34）系统
 * 边缘手势的进度驱动预览——手势进行中页面/面板随进度缩放、位移、
 * 圆角渐入，取消回弹、确认执行返回。manifest 已开
 * enableOnBackInvokedCallback；minSdk 36 恒可用，[predictiveBackAvailable]
 * 仍做版本判定，低版本（或三键导航按键返回）时 PredictiveBackHandler
 * 退化为普通返回回调（无进度事件、直接确认），行为与旧 BackHandler 一致。
 *
 * 手势分工：系统手势区（左右边缘）归系统预测返回；应用内左边缘
 * swipe-back 只在无系统边缘手势时启用（TokiMusicApp 按
 * WindowInsets.systemGestures 判定），两者不双重触发。
 */
fun predictiveBackAvailable(): Boolean = Build.VERSION.SDK_INT >= 34

/** 预测预览缩放（纯函数，单测覆盖）：进度 0→1，页面 1→0.92。 */
internal fun predictiveBackScale(progress: Float): Float =
    1f - 0.08f * progress.coerceIn(0f, 1f)

/**
 * 预测预览横移（纯函数，单测覆盖）：左边缘手势页面右移、右边缘
 * 左移，满进度移屏宽 6%（与缩放叠加出「被手势带走」的预览感，
 * 不整页滑出——确认后才走正式 pop 转场）。
 */
internal fun predictiveBackTranslationX(progress: Float, swipeEdge: Int, widthPx: Float): Float {
    val dir = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
    return dir * progress.coerceIn(0f, 1f) * widthPx * 0.06f
}

/** 预测预览圆角 dp（纯函数，单测覆盖）：0→28dp 随进度渐入。 */
internal fun predictiveBackCornerDp(progress: Float): Float =
    28f * progress.coerceIn(0f, 1f)

/**
 * 预测预览状态：进度 Animatable（手势中 snap 跟手、取消 spring
 * 回弹、确认后由调用方决定回正时机）+ 手势边缘。
 */
class PredictiveBackState {
    val progress = Animatable(0f)
    var swipeEdge by mutableIntStateOf(BackEventCompat.EDGE_LEFT)
        internal set
}

@Composable
fun rememberPredictiveBackState(): PredictiveBackState = remember { PredictiveBackState() }

/**
 * 把预测预览变换挂到页面/面板根层：缩放 + 横移 + 圆角裁剪，
 * 全在 graphicsLayer 绘制期读进度，不触发重组。
 */
fun Modifier.predictiveBackTransform(state: PredictiveBackState): Modifier =
    graphicsLayer {
        val p = state.progress.value
        if (p > 0f) {
            val s = predictiveBackScale(p)
            scaleX = s
            scaleY = s
            translationX = predictiveBackTranslationX(p, state.swipeEdge, size.width)
            shape = RoundedCornerShape(predictiveBackCornerDp(p).dp)
            clip = true
        }
    }

/**
 * 预测返回接线：手势进度默认驱动 [state]（配合
 * [predictiveBackTransform] 做页面预览）；传 [onProgress] 时由
 * 调用方自定义驱动（如播放 sheet 的 progress、两档面板的
 * offsetY），取消走 [onCancel] 回弹。确认（手势完成或按键
 * 返回）调 [onBack]；默认驱动下确认后进度 spring 回 0（新页
 * 从预览缩放态回正，与 pop 淡入衔接）。
 */
@Composable
fun PredictiveBackPreview(
    enabled: Boolean = true,
    state: PredictiveBackState? = null,
    onProgress: ((progress: Float, swipeEdge: Int) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnBack by rememberUpdatedState(onBack)
    val reduceMotion by rememberUpdatedState(LocalReduceMotion.current)
    PredictiveBackHandler(enabled = enabled) { flow ->
        try {
            flow.collect { event ->
                if (reduceMotion) return@collect
                val custom = currentOnProgress
                if (custom != null) {
                    custom(event.progress, event.swipeEdge)
                } else if (state != null) {
                    state.swipeEdge = event.swipeEdge
                    state.progress.snapTo(event.progress)
                }
            }
            // 手势确认（或按键返回无进度事件直接到这里）。
            currentOnBack()
            if (currentOnProgress == null && state != null && state.progress.value > 0f) {
                scope.launch {
                    if (reduceMotion) state.progress.snapTo(0f)
                    else state.progress.animateTo(0f, TokiMotion.standard())
                }
            }
        } catch (e: CancellationException) {
            // 手势取消：预览回弹，不执行返回。
            val cancel = currentOnCancel
            if (reduceMotion) {
                if (state != null) scope.launch { state.progress.snapTo(0f) }
            } else if (cancel != null) {
                cancel()
            } else if (state != null) {
                scope.launch { state.progress.animateTo(0f, TokiMotion.standard()) }
            }
            throw e
        }
    }
}
