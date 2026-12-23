package com.tokimusic.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Capsule and title chrome follow TokiStudio 0.1.10.
 * [HazeInput.Backdrop] samples pixels already drawn in the window.
 * Light frost is a 16% warm dark wash then 46% white. Dark frost is 20% white.
 * Sampling unavailable: opaque surfaceContainer. No second opaque fill on
 * a frosted title. (0.1.21 第 4 项：玻璃关的实色预设——原 TokiUI 的
 * 莫奈悬浮底栏那套，含 3dp primary 描边——已整套删除，全应用只剩
 * 玻璃一条外观路径；这里的 opaque 分支只是采样不可用时的兜底。)
 *
 * 0.1.10 rewrote the scroll-title chip: the frost is ALWAYS on (the old
 * scroll-overlap reporting, which kept losing the blur on 0.1.7/0.1.8/0.1.9,
 * is deleted). Size-changing surfaces (nav capsule, title chips) sample from
 * the content source ([tokiContentGlass]) so the blur never black-edges
 * during a size animation; fixed-size surfaces keep [tokiGlass].
 */
@OptIn(ExperimentalHazeApi::class)
object TokiBlurCapability {
    init {
        HazeFeatureFlags.isPlatformBackdropEnabled = false
    }

    val canSampleInWindow: Boolean
        get() = false
}

// 大排查 D2/D3：tokiChrome / tokiContentChrome / tokiChromeStrong /
// tokiGlassStrong 无任何调用者，已删（导航胶囊在用下面的
// tokiContentChromeStrong；固定尺寸面走 tokiGlass）。
// 0.1.21 第 4 项：chromeBlurActive 已删——玻璃模糊开关删除后不再有
// 「设置 && 能力」的组合判断，各处直接看 TokiBlurCapability。
/** 全局 chrome 玻璃：32dp 模糊 + 45% veil，即先前底栏配方，全 App 同步。
 * 0.1.18 第 22 项：回 0.1.15 的样子——0.1.17 第 4 项换的主题紫
 * TokiNavBar（#5C4861）撤掉。0.1.21 第 4 项：玻璃关的实色分支删除，
 * 本函数只剩玻璃配方；采样不可用时 Haze 样式自带 fallback 上色兜底。 */
@Composable
fun tokiContentChromeStrong(state: HazeState): Modifier {
    return Modifier.tokiChromeGlass(state)
}

object TokiGlassParams {
    /**
     * 全局唯一玻璃配方（2026-12-11 用户定调：以先前底栏效果为准，
     * 全 App 同步这一套）：32dp 模糊 + surfaceContainer veil 45% +
     * tint（深色白 30%；浅色暖深 #2A2622 16% → 白 46%）+ 噪点
     * 0.02。底栏胶囊、MiniPlayer、悬浮标题栏、详情 chip、面板、
     * 搜索栏等所有玻璃表面共用，不再有 24dp 普通档 / 85dp 强档
     * 之分；主题色玻璃只换 veil 色相，强度仍为 [veilAlpha]。
     */
    val blurRadius: Dp = 32.dp
    const val veilAlpha: Float = 1f
    const val noise: Float = 0f
    const val darkTintAlpha: Float = 0.30f

    // The panel still uses the 32dp chrome blur. Its content has a distinct
    // focal plane, with a tighter blur and more color without becoming opaque.
    val sheetCardBlurRadius: Dp = 18.dp
    const val sheetCardVeilLightAlpha: Float = 0.73f
    const val sheetCardVeilDarkAlpha: Float = 0.80f

    // 兼容旧命名：强档即全局档，数值与上面完全一致。
    val strongBlurRadius: Dp = blurRadius
    const val strongVeilAlpha: Float = veilAlpha
    const val strongDarkTintAlpha: Float = darkTintAlpha
    val miniPlayerBlurRadius: Dp = blurRadius

    fun tints(dark: Boolean): List<HazeColorEffect> = if (dark) {
        listOf(HazeColorEffect.tint(Color.White.copy(alpha = darkTintAlpha)))
    } else {
        listOf(
            HazeColorEffect.tint(Color(0xFF2A2622).copy(alpha = 0.16f)),
            HazeColorEffect.tint(Color.White.copy(alpha = 0.46f)),
        )
    }

    fun strongTints(dark: Boolean): List<HazeColorEffect> = tints(dark)

    // 采样不可用时的兜底上色（与底栏原配方一致）。
    fun fallback(dark: Boolean): Color =
        if (dark) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.72f)
}

internal fun tokiBlurStyle(dark: Boolean, fade: HazeProgressive? = null, strong: Boolean = false): HazeBlurStyle = HazeBlurStyle {
    // strong 参数保留兼容旧调用方：全局只有一套配方，强弱无别。
    blurEnabled(false)
    blurRadius(TokiGlassParams.blurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(TokiGlassParams.tints(dark))
    fallbackColorEffect(HazeColorEffect.tint(TokiGlassParams.fallback(dark)))
    if (fade != null) progressive(fade)
}

@Composable
fun Modifier.tokiGlass(state: HazeState): Modifier {
    return background(MaterialTheme.colorScheme.surfaceContainer)
}

/**
 * Content-source glass: same parameters as [tokiGlass] (radius/tint/fallback/
 * noise unchanged), only the input changes — [HazeInput.Sources] consumes the
 * `hazeSource` content root directly. For surfaces whose size animates (nav
 * capsule, title chips): platform window-background sampling black-edges or
 * drops out during the size animation; content-source sampling redraws through
 * Haze and stays complete. (The TokiUI blur ban covers the content-input
 * mode for navigation; `Sources` is the sanctioned 0.1.10 replacement.)
 */
@Composable
fun Modifier.tokiContentGlass(state: HazeState): Modifier {
    return background(MaterialTheme.colorScheme.surfaceContainer)
}

/** 加强档内容源玻璃（底栏/悬浮标题，见 [TokiGlassParams]）。 */
@Composable
fun Modifier.tokiContentGlassStrong(state: HazeState): Modifier {
    return background(MaterialTheme.colorScheme.surfaceContainerHigh)
}

/**
 * MiniPlayer 专用玻璃（0.1.18 第 25 项）：85dp 强模糊；Haze 样式
 * 本身仍不上色（colorEffects 为空、fallback 全透明）。0.1.19 第 5 项：
 * 纯模糊在完全黑色的背景上糊出来也是黑、MiniPlayer 看不见——在
 * 模糊之上叠一层动态底 [veil]（background 形式，与
 * tokiContentChromeStrong 的 veil 同款叠法）：基准 25% 深灰，按
 * 当前歌曲封面亮度动态提亮/加深（见 miniPlayerGlassVeil）。噪点与
 * 全应用玻璃同值 0.02（磨砂质感，不是上色）。0.1.21 第 4 项：玻璃
 * 关的实色回退已删，MiniPlayer 恒套这个 modifier。
 */
@Composable
fun Modifier.tokiContentGlassMiniPlayer(
    state: HazeState,
    veil: Color,
    detailChrome: Boolean = false,
): Modifier {
    return background(MaterialTheme.colorScheme.surfaceContainerHigh)
}

/**
 * 全局玻璃 chrome（底栏同款）：统一模糊 + veil。veilColor 为空走
 * surfaceContainer，主题色玻璃传主题色（只换色相、强度恒 45%）。
 * 调用方必须位于 hazeSource 子树之外（兄弟浮层），否则 hazeBlur
 * 被抑制只剩 veil 平涂。
 */
@Composable
fun Modifier.tokiChromeGlass(
    state: HazeState,
    veilColor: Color? = null,
    // 2026-12-13 第 2 项：个别表面需要更透的磨砂（详情页歌曲
    // 列表底）时下调 veil 浓度；默认仍是全局 45% 口径。
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier {
    return background(veilColor ?: MaterialTheme.colorScheme.surfaceContainer)
}

object TokiGlassFade {
    val topFadeExtra: Dp = 56.dp
}

@Composable
fun Modifier.tokiGlassFade(state: HazeState, fadeFromTop: Boolean): Modifier {
    return background(MaterialTheme.colorScheme.surfaceContainer)
}

/**
 * Scroll title / back chip. TokiStudio 0.1.10: the frost is ALWAYS on — no
 * scroll reporting, no cover animation. Frosted: content-source glass + a
 * 24% surfaceContainer veil + a 1dp outlineVariant stroke so the chip reads
 * on any background. Sampling unavailable (or no haze state): opaque
 * surfaceContainer at the veil alpha. 0.1.21 第 4 项：原「未磨砂 =
 * 实色 + 3dp primary 描边」的实色预设分支已删（描边常量随之删除）。
 *
 * [strong]（第二轮第 1/3 项）：悬浮标题与底栏同配方——32dp 模糊 + 45% veil。
 */
@Composable
fun TokiScrollChipBackdrop(
    shape: Shape,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    strong: Boolean = false,
    // 详情页封面主题色：非空时 veil 换主题色相（强度仍全局 45%，
    // 模糊照常真采样，不再是实色块）。
    overrideColor: Color? = null,
    detailEdgeColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val frosted = TokiBlurCapability.canSampleInWindow
    val veilColor = overrideColor ?: scheme.surfaceContainer
    val edgeWidth = if (detailEdgeColor != null) 0.75.dp else 1.dp
    val edgeColor = if (detailEdgeColor != null && LocalDarkTheme.current) {
        lerp(detailEdgeColor, Color.White, 0.18f)
    } else detailEdgeColor ?: scheme.outlineVariant.copy(alpha = 0.45f)
    Box(
        modifier
            .clip(shape)
            .then(
                if (frosted && hazeState != null) {
                    Modifier.tokiChromeGlass(hazeState, veilColor)
                } else {
                    Modifier.background(veilColor.copy(alpha = TokiGlassParams.veilAlpha))
                },
            )
            .border(edgeWidth, edgeColor, shape),
    )
}

internal const val DETAIL_CHROME_SHADOW_DP = 6f
internal const val DETAIL_CHROME_SHADOW_AMBIENT = 0.24f
internal const val DETAIL_CHROME_SHADOW_SPOT = 0.38f

/** Apply before the clipping modifier so the soft edge can extend beyond the shape. */
fun Modifier.tokiFaintShadow(alpha: Float, shape: Shape, detailChrome: Boolean = false): Modifier {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.001f) return this
    return shadow(
        elevation = ((if (detailChrome) DETAIL_CHROME_SHADOW_DP else 3f) * a).dp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = (if (detailChrome) DETAIL_CHROME_SHADOW_AMBIENT else 0.10f) * a),
        spotColor = Color.Black.copy(alpha = (if (detailChrome) DETAIL_CHROME_SHADOW_SPOT else 0.16f) * a),
    )
}

/** [tokiFaintShadow] 的函数式入口（条件拼 modifier 时用）。 */
fun tokiFaintShadowModifier(alpha: Float, shape: Shape, detailChrome: Boolean = false): Modifier =
    Modifier.tokiFaintShadow(alpha, shape, detailChrome)

/**
 * 详情页模板的页内 HazeState（2026-12-11 第 11 项）：详情页渐变
 * 背景在 DetailScaffold 内注册为 source，播放行/行内展开色块等
 * 内容玻璃经此采样背景真模糊（veil = 莫奈主题色 α0.45）。
 * null = 不在详情模板内，调用方回退同色半透明 veil。
 */
val LocalDetailHazeState = androidx.compose.runtime.compositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }

/** [tokiChromeGlass] 的函数式入口（条件拼 modifier 时用）。 */
@Composable
fun tokiChromeGlassModifier(
    state: dev.chrisbanes.haze.HazeState,
    veilColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier = Modifier.tokiChromeGlass(state, veilColor, veilAlpha)

/** Floating sheets use the bottom bar's content-source frost, not a second blur recipe. */
@Composable
fun tokiSheetGlassModifier(state: HazeState, pageTint: Color? = null): Modifier =
    Modifier.tokiChromeGlass(state, veilColor = pageTint)

/** Only quick sheet entrances postpone their secondary blur passes. */
internal val LocalSheetCardBlurEnabled = compositionLocalOf { true }

/** A separately frosted card: real source blur, theme glaze, and a fine rounded edge. */
@Composable
fun Modifier.tokiSheetButtonGlass(
    state: HazeState,
    veilColor: Color,
    shape: Shape,
): Modifier {
    return clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
}

/** Theme roles used by content cards and their interactive accents. */
data class TokiSheetGlassStyle(
    val hazeState: HazeState,
    val veilColor: Color,
    val accentColor: Color,
    val accentOnColor: Color,
    val contentColor: Color,
)

/** 当前面板的按钮主题；null = 不在两档面板内，组件走原口径。 */
val LocalTokiSheetGlass = compositionLocalOf<TokiSheetGlassStyle?> { null }
