package com.tokimusic.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

/**
 * 全局 Motion 令牌（Phase C 第 3 步，2026-12-11：Cirro 校准第 1 步）。
 *
 * 令牌语言统一为 Cirro 的 spring(durationMs, bounce) 命名法（机制与
 * 数值借 Cirro 逆向报告第 2/9 节，自研实现）：bounce ≥ 0 时
 * dampingRatio = 1 − bounce（欠阻尼带弹），bounce < 0 时
 * dampingRatio = 1 / (1 + bounce)（过阻尼）；stiffness =
 * (2π / (durationMs/1000))²。第 1 步的 Glasmio (damping, response)
 * 令牌已全部按等值换算并入本表（response 秒数即 durationMs/1000、
 * bounce = 1 − damping），语义名保留、数值口径只剩这一套。
 *
 * 全局节奏（Cirro）：位移用弹簧、透明度用 tween；进场带一点回弹、
 * 退场 150ms FastOutLinearIn 快速收走；颜色 tween 400（大色面
 * 500）、遮罩 tween 200。全局主力 300/0.1（damping 0.9、
 * stiffness≈438.6）、小控件 250/0.1、大表面进场 400/0.15。
 * PixelMusic 的大回弹只留播放器主控件（playKey / pressRebound），
 * 全局默认走 Cirro 克制档。Glasmio 的质感层（底栏 lift/flex、玻璃
 * 按压膨胀+高光、thumb 1.5×）保留，参数同样以 duration/bounce 写。
 *
 * 命名规格都是泛型函数：同一规格要喂 Float / IntOffset / Rect 等
 * 不同通道，写成 val 只能绑一种类型。调用形如
 * TokiMotion.standard<Float>()，多数调用点可由上下文推断类型。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object TokiMotion {
    // Compatibility names preserve existing call sites while actual UI motion uses AndroidX.
    private val nativeMotion = MotionScheme.expressive()


    /** bounce → dampingRatio（先 clamp 到 [-0.99999, 1]，Cirro 口径）。 */
    fun cirroDamping(bounce: Float): Float {
        val b = bounce.coerceIn(-0.99999f, 1f)
        return if (b >= 0f) 1f - b else 1f / (1f + b)
    }

    /** durationMs → stiffness：(2π / (durationMs/1000))²。 */
    fun cirroStiffness(durationMs: Int): Float {
        val omega = (2.0 * PI / (durationMs / 1000.0)).toFloat()
        return omega * omega
    }

    /** Cirro spring(durationMs, bounce)：全表统一入口。 */
    fun <T> cirroSpring(durationMs: Int, bounce: Float): FiniteAnimationSpec<T> =
        if (durationMs <= 260) nativeMotion.fastSpatialSpec() else if (durationMs >= 400) nativeMotion.slowSpatialSpec() else nativeMotion.defaultSpatialSpec()

    // ---- 全局主力档 ----

    /** 全局主力（300/0.1）：一般位移、bounds 形变、展开收起。 */
    fun <T> standard(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 小控件（250/0.1）：segmented 指示器、chip 落位等。 */
    fun <T> smallControl(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** segmented 指示器（250/0.1），[smallControl] 的语义别名。 */
    fun <T> segmented(): FiniteAnimationSpec<T> = smallControl()

    /** 跟手平滑（80/0.15）：swipe-back / scrub 的贴合通道（Glasmio 0.85/0.08 等值换算）。 */
    fun <T> follow(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    // ---- 进弹簧、出 tween（面板 / 菜单 / 全屏层） ----

    /** 大表面进场（400/0.15）：sheet / 全屏层 / 停靠面板欠阻尼弹簧进。 */
    fun <T> surfaceEnter(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** 菜单进场（300/0.15）：菜单量级比大表面快一档。 */
    fun <T> menuEnter(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 菜单退场（250/0）：菜单是少数退场也用弹簧的组件，但 bounce 归零。 */
    fun <T> menuExit(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** 小弹窗进/退（250/-0.1）：过阻尼 1.111、无回弹，比 sheet 更快更稳。 */
    fun <T> dialog(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** 附属层退场 tween 150ms FastOutLinearIn(0.4,0,1,1)：进弹簧、出 tween。 */
    fun <T> exitTween(): FiniteAnimationSpec<T> = nativeMotion.fastEffectsSpec()

    /** 遮罩 tween 200ms FastOutSlowIn（scrim alpha 目标 0.4 全弹窗统一）。 */
    fun <T> scrimTween(): FiniteAnimationSpec<T> = fade(200)

    /** scrim 目标 alpha（Cirro 全弹窗统一 0.4）。 */
    const val SCRIM_ALPHA = 0.4f

    /** 颜色 tween 400ms：主题色 / 容器色过渡不用弹簧。 */
    fun <T> colorTween(): FiniteAnimationSpec<T> = fade(400)

    /** 大色面颜色 tween 500ms：整页背景 / 艺人页主题色。 */
    fun <T> colorTweenLarge(): FiniteAnimationSpec<T> = fade(500)

    /** 淡入淡出 tween（透明度通道专用）：默认 200ms FastOutSlowIn。 */
    fun <T> fade(durationMs: Int = FADE_MS): FiniteAnimationSpec<T> = when {
        durationMs <= 150 -> nativeMotion.fastEffectsSpec()
        durationMs >= 300 -> nativeMotion.slowEffectsSpec()
        else -> nativeMotion.defaultEffectsSpec()
    }

    const val FADE_MS = 200
    const val FADE_FAST_MS = 120
    const val FADE_SLOW_MS = 320

    // ---- 播放器 sheet（第 2 步校准，保留） ----

    /** 播放器展开（325/-0.1）：过阻尼 1.111、stiffness≈374。 */
    fun <T> playerOpen(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 播放器收起（350/0）：临界阻尼、stiffness≈322。 */
    fun <T> playerClose(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 暂停封面缩（260/0）：PixelMusic 暂停缩 0.95 的 260ms 等值弹簧（第 2 步已落地）。 */
    fun <T> coverPause(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /**
     * 播放键圆角变形 + 三键权重挤压（PixelMusic 大回弹保留区）：
     * 原 (0.8, stiffness 400) 等值换算 bounce 0.2、duration≈314ms。
     */
    fun <T> playKey(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    // ---- 页面转场 ----

    /**
     * 详情 push 主通道（375/0）：Cirro caller 主 spring，略慢于普通页
     * 350/0；歌手/专辑等无 caller 的详情 push 同体系（第 1 步
     * Glasmio (1.0, response 0.3) 即 300/0，本步对齐到 375/0 量级，
     * 与歌单 caller 飞行同钟，父页 -30% 视差 + 压黑保留 Glasmio 几何）。
     */
    fun <T> push(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 详情 pop 主通道（350/0.1）：Cirro caller pop，轻微回弹落位。 */
    fun <T> pop(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** Caller 矩形通道 push（350/0）：sharedBounds 边界扩张。 */
    fun <T> heroPush(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** Caller 矩形通道 pop（350/0.1）：sharedBounds 边界收回。 */
    fun <T> heroPop(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** Caller 父页缩放目标（1 − 0.08 = 0.92）与遮罩 alpha（0.6）。 */
    const val CALLER_PARENT_SCALE = 0.92f
    const val CALLER_SCRIM_ALPHA = 0.6f

    /**
     * 五区 tab 切换（380/0.15）：PixelMusic 380ms 方向横滑的 spring
     * 等价（damping 0.85），方向感保留、时钟走本表。
     */
    fun <T> tabSwitch(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    // ---- 底栏指示器：Cirro 双边缘果冻骨架 + Glasmio lift/flex 质感 ----

    /** 领先边（300/0.15）：运动方向一侧的边缘先到位，指示器被拉长。 */
    fun <T> lensLeadingEdge(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** trailing 边（400/0.15）：拖尾边缘慢一档跟上，果冻回缩。 */
    fun <T> lensTrailingEdge(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** 拖拽跟随边（200/0）：按住拖动时非领先边跟随手指（Cirro 拖动态）。 */
    fun <T> lensDragFollow(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** lens lift（250/0）：按下浮起 / 松手落下（Glasmio 1.0/0.25 等值换算）。 */
    fun <T> lensLift(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** lift 最短保持 0.22s：快点按也完整浮起一次，不闪。 */
    const val LENS_LIFT_MIN_HOLD_MS = 220L

    /** lift 时 lens 下内容（图标）的放大倍率（Glasmio 1.16）。 */
    const val LENS_LIFT_CONTENT_SCALE = 1.16f

    // ---- 玻璃件按压（Glasmio 膨胀 + 高光，保留） ----

    /**
     * 玻璃件按压（363/0.5）：原 (0.5, stiffness 300) 等值换算——
     * 按下膨胀而非 Material 式缩小，松手带回弹 settle。
     */
    fun <T> press(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** pressRebound 松手回弹（281/0.55）：原 (0.45, stiffness 500) 等值换算。 */
    fun <T> pressReboundRelease(): FiniteAnimationSpec<T> = nativeMotion.defaultSpatialSpec()

    /** 按压膨胀目标 scale 基线（pressedScale=0.92 的旧调用方映射到它）。 */
    const val PRESS_EXPAND_SCALE = 1.06f

    /** 按压高光峰值 alpha。 */
    const val PRESS_HIGHLIGHT_ALPHA = 0.12f

    /** 高光快入（100/0）。 */
    fun <T> highlightIn(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** 高光慢出（500/0）：消散比出现慢五倍，玻璃余光感。 */
    fun <T> highlightOut(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    // ---- 内容按压分档（Cirro 缩放 + DimIndication 压暗） ----

    /** 卡片档按下 scale 0.95：进 500/0.25、出 400/0.15、最短保持 100ms。 */
    const val PRESS_CARD_SCALE = 0.95f
    const val PRESS_CARD_MIN_HOLD_MS = 100L
    fun <T> pressCardIn(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()
    fun <T> pressCardOut(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** 通用档按下 scale 0.85：进 400/0.05、出 400/0.4、最短保持 150ms（松开更弹）。 */
    const val PRESS_GENERIC_SCALE = 0.85f
    const val PRESS_GENERIC_MIN_HOLD_MS = 150L
    fun <T> pressGenericIn(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()
    fun <T> pressGenericOut(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** 大按钮档按下 scale 0.968：进 450/0.2、出 400/0.15、最短保持 80ms。 */
    const val PRESS_BIG_BUTTON_SCALE = 0.968f
    const val PRESS_BIG_BUTTON_MIN_HOLD_MS = 80L
    fun <T> pressBigButtonIn(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()
    fun <T> pressBigButtonOut(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** DimIndication 压暗 alpha：行 0.1 / 卡 0.05（无 ripple，均匀压暗）。 */
    const val DIM_ALPHA_ROW = 0.1f
    const val DIM_ALPHA_CARD = 0.05f

    /** DimIndication 按下 tween 150ms FastOutSlowIn。 */
    fun <T> dimIn(): FiniteAnimationSpec<T> = fade(150)

    /** DimIndication 松开 tween 200ms 淡出（取消同参）。 */
    fun <T> dimOut(): FiniteAnimationSpec<T> = fade(200)

    // ---- Switch / Slider thumb（Glasmio 1.5× + lift + 速度形变） ----

    /** thumb 按下放大倍率 1.5×，lift 最短保持 220ms。 */
    const val THUMB_PRESS_SCALE = 1.5f
    const val THUMB_LIFT_MIN_HOLD_MS = 220L

    /** thumb 浮起/落下（250/0，与 lens lift 同钟）。 */
    fun <T> thumbLift(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    // ---- 歌词（Cirro 焦点双档 + 四通道同 spring，只借三点） ----

    /**
     * 焦点行进入（1147/0.18）：Cirro 解析弹簧 k=30、c=9 的等值换算
     * （stiffness 30 → duration≈1147ms，dampingRatio 0.82 → bounce
     * 0.18），慢而柔地长大。
     */
    fun <T> lyricFocusIn(): FiniteAnimationSpec<T> = nativeMotion.slowSpatialSpec()

    /** 焦点行离开（200/0）：k=987、c=62.8 等值换算，快速退场。 */
    fun <T> lyricFocusOut(): FiniteAnimationSpec<T> = nativeMotion.fastSpatialSpec()

    /** 歌词行四通道（位移/透明度/缩放/模糊）同 spring（300/0.1 主力档）。 */
    fun <T> lyricChannel(): FiniteAnimationSpec<T> = standard()

    /** 歌词行 stagger：距焦点每远一行延迟 0.05s。 */
    const val LYRIC_STAGGER_MS = 50L
}

// ---------------------------------------------------------------------
// 纯函数（单测锁定，见 MotionTest）：轨迹分量异曲线、内容 alpha 窗口、
// sheet 吸附判定、swipe-back 投影、lens 双边缘/flex、橡皮筋、大标题
// 迟滞、搜索错峰窗口、thumb 速度形变。机制与数值借 Glasmio / MeiloX /
// Cirro 逆向报告，实现自研。
// ---------------------------------------------------------------------

/** easeOutCubic：横向先到位。入参 clamp 到 [0,1]。 */
fun easeOutCubic(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

/** easeInCubic：先慢后快。入参 clamp 到 [0,1]。 */
fun easeInCubic(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    return t * t * t
}

private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * 封面轨迹分量异曲线（MeiloX playerArtworkRect 的机制）：中心 X 走
 * easeOutCubic（横向利落先到位），中心 Y 走 mix(easeInCubic(p), p, 0.4)
 * （纵向先慢后匀、带重量感），宽高对 p 线性（匀速生长）。整矩形同曲线
 * lerp 给不出这种复合轨迹。第 2 步播放器 sheet 的封面 overlay 用它。
 */
fun coverTrajectoryRect(source: Rect, target: Rect, p: Float): Rect {
    val t = p.coerceIn(0f, 1f)
    val cx = mix(source.center.x, target.center.x, easeOutCubic(t))
    val cy = mix(source.center.y, target.center.y, mix(easeInCubic(t), t, 0.4f))
    val w = mix(source.width, target.width, t)
    val h = mix(source.height, target.height, t)
    return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
}

/** smoothstep：3t²−2t³，入参 clamp 到 [0,1]（Cirro 内容窗口曲线）。 */
fun smoothstep(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 窗口 alpha（Glasmio 错峰窗口机制）：进度 p 在 [start, end] 内
 * smoothstep 0→1，窗口外钳制。搜索展开内容 0.25–0.7、取消/筛选
 * 0.35–0.8 两档错峰用它。
 */
fun windowAlpha(p: Float, start: Float, end: Float): Float {
    if (end <= start) return if (p >= end) 1f else 0f
    return smoothstep((p - start) / (end - start))
}

/**
 * MiniPlayer 内容 alpha 窗口（Cirro 校准）：0–0.3 smoothstep 快退完，
 * 比 MeiloX 的 0.8 窗口早——并集取法是 mini 退场用 Cirro 快退、
 * player 内容入场保留 MeiloX 0.3–0.9，中间靠封面 overlay 衔接。
 */
fun miniContentAlpha(p: Float): Float =
    (1f - smoothstep(p / 0.3f)).coerceIn(0f, 1f)

/** 播放器内容 alpha 窗口：easeInCubic((p−0.3)/0.6)，0.3 才开始、0.9 到齐。 */
fun playerContentAlpha(p: Float): Float =
    easeInCubic((p - 0.3f) / 0.6f).coerceIn(0f, 1f)

/** 播放器背景 alpha（Cirro 校准）：0–0.7 smoothstep 窗口到齐。 */
fun playerBgAlpha(p: Float): Float =
    smoothstep(p / 0.7f).coerceIn(0f, 1f)

/**
 * Sheet scrub 松手吸附判定（Cirro 校准，替代第 1 步的 MeiloX 三级
 * 判定 sheetSnapTarget，已删）：fling 速度 ≥ +1.5 进度/秒吸附展开、
 * ≤ −1.5 吸附收起，否则看位置 p > 0.5。返回 true = 吸附到展开；
 * settle 时把手指速度作为初速度注入 spring。
 */
fun cirroSnapTarget(progress: Float, velocityProgress: Float): Boolean = when {
    velocityProgress >= 1.5f -> true
    velocityProgress <= -1.5f -> false
    else -> progress > 0.5f
}

/** An interrupted drag restores the prior detent regardless of velocity or position. */
internal fun playerSheetScrubTarget(
    expanded: Boolean,
    canceled: Boolean,
    progress: Float,
    velocityProgress: Float,
): Boolean = if (canceled) expanded else cirroSnapTarget(progress, velocityProgress)

/** Scene color waits for the art to start moving, then reaches full opacity before the end. */
internal fun playerBackdropAlpha(progress: Float): Float = windowAlpha(progress, .12f, .88f)

/** [dragY] is the accumulated physical delta, not a coordinate in the moving sheet. */
internal fun playerDragProgress(start: Float, dragY: Float, travel: Float): Float =
    (start - dragY / travel.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Keeps a short pull open unless it is a real downward fling; an upward reversal wins. */
internal fun expandedPlayerStaysOpen(distanceDp: Float, velocityDp: Float): Boolean =
    !(velocityDp > -300f && (velocityDp > 300f || distanceDp > 120f))

/** Swipe-back 判定阈值（屏宽分数）：min(187.5 / 屏宽dp, 0.5)。 */
fun swipeBackThreshold(screenWidthDp: Float): Float =
    if (screenWidthDp <= 0f) 0.5f else min(187.5f / screenWidthDp, 0.5f)

/**
 * Swipe-back 松手投影判定：投影终点 = 当前拖动分数 + 速度分数 × 0.099
 * （iOS 投影系数），越过 [swipeBackThreshold] 即 pop。[fraction] 为已拖
 * 距离占屏宽比例（右拖为正），[velocityDpPerSec] 右拖为正。
 */
fun swipeBackShouldPop(
    fraction: Float,
    velocityDpPerSec: Float,
    screenWidthDp: Float,
): Boolean {
    if (screenWidthDp <= 0f) return false
    val projected = fraction + (velocityDpPerSec / screenWidthDp) * 0.099f
    return projected > swipeBackThreshold(screenWidthDp)
}

/**
 * Lens 双边缘目标（Cirro 果冻骨架）：选中项 [index] 的左右边缘 px
 * （项宽 [itemWidthPx] 等分）。两条 Animatable 分别驱动左右边缘，
 * 方向感知分配领先/trailing spring（见 [lensLeadingIsRight]）。
 */
fun lensEdgeTargets(index: Int, itemWidthPx: Float): Pair<Float, Float> =
    (index * itemWidthPx) to ((index + 1) * itemWidthPx)

/**
 * 领先边判定：目标在当前右侧（或同项但拖拽速度向右）时右边缘是
 * 领先边（300/0.15 快），左边缘 trailing（400/0.15 慢）；反之互换。
 * [dragVelocityPxPerSec] 只在 from == to（同项回落）时定向。
 */
fun lensLeadingIsRight(fromIndex: Int, toIndex: Int, dragVelocityPxPerSec: Float = 0f): Boolean =
    if (toIndex != fromIndex) toIndex > fromIndex else dragVelocityPxPerSec >= 0f

/**
 * Lens flex 形变（Glasmio 质感）：由 lens 中心加速度驱动的 scaleX。
 * 匀速不形变，加速横拉、减速横压，clamp 0.75–1.15。[acceleration]
 * 以「lens 宽/秒²」归一（调用方把 px/s² 除以 lens 宽 px），系数
 * 0.01 使典型落位加速（约 15 宽/秒²）刚好摸到 1.15 上限。
 */
fun lensFlex(acceleration: Float): Float =
    (1f + 0.01f * acceleration).coerceIn(0.75f, 1.15f)

/**
 * iOS 橡皮筋：f(x) = (x·d·c) / (d + c·|x|)，c 默认 0.55。单调递增、
 * 渐近于 [dimension]，符号保持。[dimension] 为可拖维度尺寸（同单位）。
 */
fun rubberBand(offset: Float, dimension: Float, coeff: Float = 0.55f): Float {
    if (dimension <= 0f) return 0f
    return (offset * dimension * coeff) / (dimension + coeff * abs(offset))
}

/**
 * 大标题折叠双断点迟滞（Glasmio 状态机）：滚动距离 ≥56dp 触发折叠，
 * 回到 <24dp 才展开，中间带保持原状态——临界点来回滚不抖。
 * [scrollDp] 为大标题相对静止位的上移距离。
 */
fun titleCollapsedHysteresis(collapsed: Boolean, scrollDp: Float): Boolean = when {
    !collapsed && scrollDp >= 56f -> true
    collapsed && scrollDp < 24f -> false
    else -> collapsed
}

/**
 * Thumb 速度形变（Glasmio switch/slider）：横向速度拉长、纵向压扁，
 * ±20% 封顶。[velocityFraction] 为归一速度（1 = 满速量级，调用方
 * 按控件行程归一），返回 (scaleX, scaleY) 的形变系数（不含 1.5×
 * 按下放大，调用方相乘）。
 */
fun thumbVelocityDeform(velocityFraction: Float): Pair<Float, Float> {
    val f = (0.2f * velocityFraction).coerceIn(-0.2f, 0.2f)
    return (1f + f) to (1f - f)
}

/** 当前播放行判定（状态即形状）：同源同 id 才算当前行（QQ 合成 id 与网易云 id 空间不混）。 */
fun isCurrentSongId(songId: Long, songSource: String, currentId: Long?, currentSource: String?): Boolean =
    currentId != null && songId == currentId && songSource == currentSource
