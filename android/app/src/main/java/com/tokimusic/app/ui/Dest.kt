package com.tokimusic.app.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.tokimusic.app.ui.theme.TokiMotion

/**
 * 一级区域（2026-12-11 大改版 Phase A）：主页 / 探索 / 媒体库 /
 * 搜索 / 我的五区，顺序即底栏胶囊顺序（tab 切换滑入方向按 ordinal）。
 * 探索承接原主页的推荐歌单/推荐新歌与原媒体库的最近添加；我的即
 * 原设置覆盖页内容，升为一级区（头像入口保留为快捷方式）。
 */
enum class Dest { Home, Explore, Library, Search }

/**
 * 玻璃件按压反馈（Phase C 第 1 步）：按下**膨胀**而非 Material 式缩小
 * （Glasmio 控件按压机制——玻璃浮起），叠一层白色高光快入慢出
 * （highlightIn 1.0/0.1、highlightOut 1.0/0.5，峰值 alpha 0.12）。
 *
 * [pressedScale] 参数语义保留兼容旧调用方：它仍表达「按压强度」，由
 * 1 + (1 − pressedScale) × 0.75 推导膨胀量——默认 0.92 → 1.06，
 * 0.96 → 1.03，0.89 → 1.0825。graphicsLayer 的 clip=true 维持既有
 * 行为：外层已有 clip 的调用方（底栏项、封面等）膨胀被裁在原边界内、
 * 只见内容长大+高光，无外层 clip 的玻璃件则整体浮起越界绘制。
 *
 * 高光用径向渐变而非矩形填充：形状无关，圆角/胶囊/封面都不会露出
 * 方角，中心亮、边缘消散即玻璃镜面感。
 */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.92f): Modifier =
    pressGlass(interaction, pressedScale, releaseSpec = { TokiMotion.press() })

/**
 * 按压回弹：按下膨胀同 [pressScale]，松手用更弹一档的 spring
 * （0.45, stiffness 500）settle、轻微过冲。只加新修饰符的旧约定不变，
 * 本步起与 pressScale 共用同一套膨胀+高光实现、仅松手规格不同。
 */
@Composable
fun Modifier.pressRebound(interaction: MutableInteractionSource, pressedScale: Float = 0.89f): Modifier =
    pressGlass(interaction, pressedScale, releaseSpec = { TokiMotion.pressReboundRelease() })

@Composable
private fun Modifier.pressGlass(
    interaction: MutableInteractionSource,
    pressedScale: Float,
    releaseSpec: () -> FiniteAnimationSpec<Float>,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val expandScale = 1f + (1f - pressedScale) * 0.75f
    val scale by animateFloatAsState(
        targetValue = if (pressed) expandScale else 1f,
        animationSpec = if (pressed) TokiMotion.press() else releaseSpec(),
        label = "pressGlassScale",
    )
    val highlight by animateFloatAsState(
        targetValue = if (pressed) TokiMotion.PRESS_HIGHLIGHT_ALPHA else 0f,
        animationSpec = if (pressed) TokiMotion.highlightIn() else TokiMotion.highlightOut(),
        label = "pressGlassHighlight",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            clip = true
        }
        .drawWithContent {
            drawContent()
            if (highlight > 0.001f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = highlight), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.75f,
                    ),
                )
            }
        }
}

/**
 * 内容按压（Phase C 第 3 步，Cirro 分档 + DimIndication）：与玻璃件
 * [pressScale] 膨胀相反，内容卡片/行按下**缩小**并均匀压暗（无
 * ripple，调用方 clickable 须传 indication = null 并共用同一
 * [interaction]）。带最小保持时长的状态机：松开时若按下时长不足
 * minHold，先等满再回弹，快速点按也能看到完整下压-回弹；松开
 * bounce 大于按下（压下去稳、弹回来活）。取消与松开同路（Compose
 * interaction 不区分 cancel/up，minHold 一并适用，量级 ≤150ms）。
 */
@Composable
private fun Modifier.pressContent(
    interaction: MutableInteractionSource,
    pressedScale: Float,
    minHoldMs: Long,
    dimAlpha: Float,
    inSpec: () -> FiniteAnimationSpec<Float>,
    outSpec: () -> FiniteAnimationSpec<Float>,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    var held by remember { mutableStateOf(false) }
    var pressStartMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(pressed) {
        if (pressed) {
            pressStartMs = System.currentTimeMillis()
            held = true
        } else if (held) {
            val remain = minHoldMs - (System.currentTimeMillis() - pressStartMs)
            if (remain > 0) delay(remain)
            held = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (held) pressedScale else 1f,
        animationSpec = if (held) inSpec() else outSpec(),
        label = "pressContentScale",
    )
    val dim by animateFloatAsState(
        targetValue = if (pressed) dimAlpha else 0f,
        animationSpec = if (pressed) TokiMotion.dimIn() else TokiMotion.dimOut(),
        label = "pressContentDim",
    )
    val dimColor = LocalContentColor.current
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (dim > 0.001f) drawRect(dimColor.copy(alpha = dim))
        }
}

/**
 * 卡片档：scale 0.95，进 500/0.25、出 400/0.15、minHold 100ms、压暗
 * 0.05。透明底卡片（歌单卡）传 dimAlpha = 0，只缩放不压暗——压暗
 * 矩形会盖出方角盒子。
 */
@Composable
fun Modifier.pressCard(
    interaction: MutableInteractionSource,
    dimAlpha: Float = TokiMotion.DIM_ALPHA_CARD,
): Modifier = pressContent(
    interaction,
    pressedScale = TokiMotion.PRESS_CARD_SCALE,
    minHoldMs = TokiMotion.PRESS_CARD_MIN_HOLD_MS,
    dimAlpha = dimAlpha,
    inSpec = { TokiMotion.pressCardIn() },
    outSpec = { TokiMotion.pressCardOut() },
)

/** 通用档：scale 0.85，进 400/0.05、出 400/0.4、minHold 150ms、压暗 0.1（小控件/chip）。 */
@Composable
fun Modifier.pressGeneric(interaction: MutableInteractionSource): Modifier = pressContent(
    interaction,
    pressedScale = TokiMotion.PRESS_GENERIC_SCALE,
    minHoldMs = TokiMotion.PRESS_GENERIC_MIN_HOLD_MS,
    dimAlpha = TokiMotion.DIM_ALPHA_ROW,
    inSpec = { TokiMotion.pressGenericIn() },
    outSpec = { TokiMotion.pressGenericOut() },
)

/** 大按钮档：scale 0.968，进 450/0.2、出 400/0.15、minHold 80ms、压暗 0.05。 */
@Composable
fun Modifier.pressBigButton(interaction: MutableInteractionSource): Modifier = pressContent(
    interaction,
    pressedScale = TokiMotion.PRESS_BIG_BUTTON_SCALE,
    minHoldMs = TokiMotion.PRESS_BIG_BUTTON_MIN_HOLD_MS,
    dimAlpha = TokiMotion.DIM_ALPHA_CARD,
    inSpec = { TokiMotion.pressBigButtonIn() },
    outSpec = { TokiMotion.pressBigButtonOut() },
)

/**
 * 行档压暗（DimIndication 本体）：不缩放、只均匀压暗 alpha 0.1
 * （进 tween150 / 出 tween200），替代 ripple。歌曲行等整行宽表面
 * 缩放会露边，用这一档。
 */
@Composable
fun Modifier.pressDim(interaction: MutableInteractionSource): Modifier = pressContent(
    interaction,
    pressedScale = 1f,
    minHoldMs = 0L,
    dimAlpha = TokiMotion.DIM_ALPHA_ROW,
    inSpec = { TokiMotion.standard() },
    outSpec = { TokiMotion.standard() },
)
