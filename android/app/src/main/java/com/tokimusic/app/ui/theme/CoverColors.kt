package com.tokimusic.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import java.util.WeakHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 播放器背景：封面取色的暖渐变（上浅下深）。 */
data class CoverColors(val top: Color, val bottom: Color) {
    fun toBrush(): Brush = Brush.verticalGradient(listOf(top, bottom))

    /**
     * 渐变在某一高度比例处的实际颜色（纯函数，可单测）：0 → top，1 → bottom。
     * 歌词区底部淡出层的不透明端必须取这个值——淡出层只到页面约 60% 高处，
     * 直接用 bottom 会比身后的背景深一截，露出一道黑条（0.1.7 真机反馈）。
     */
    fun colorAt(fraction: Float): Color = lerp(top, bottom, fraction.coerceIn(0f, 1f))

    /**
     * 封面自适应文字色（第二轮第 7/10/12 项共用）：按渐变上端色亮度决定
     * 用白字还是深字。取色已把最亮通道压到 0.45 左右，白字在绝大多数
     * 封面上可读；只有亮度仍偏高的浅色封面改用深字。
     */
    fun isLight(): Boolean = top.relativeLuminance() > 0.35
    fun onCoverText(): Color = if (isLight()) Color(0xFF1C1C1E) else Color.White
    fun onCoverTextDim(): Color = onCoverText().copy(alpha = 0.7f)
    /**
     * 按元素实际所在位置取色（第六轮第 3/5 项）：onCoverText() 按渐变顶部
     * 亮度定黑/白，但标题块坐在封面下方约 40% 高度处——该处比顶部暗得多，
     * 边界亮度封面会算出深色字落在偏暗背景上。改为按该高度处的渐变色
     * （colorAt）亮度定色；fraction 取元素中心高度占比（纯函数，可单测）。
     */
    fun onCoverTextAt(fraction: Float): Color =
        if (colorAt(fraction).relativeLuminance() > 0.35) Color(0xFF1C1C1E) else Color.White
    fun onCoverTextDimAt(fraction: Float): Color = onCoverTextAt(fraction).copy(alpha = 0.7f)
    /**
     * 播放胶囊的封面色相底色（第六轮第 5 项）：不再用纯白/纯深灰二值，改
     * 取 top 的色相、向白/黑方向归一化亮度——亮封面用深色相底 + 白图标，
     * 暗封面用浅色相底 + 黑图标。标题字体仍用 onCoverTextAt 的二值
     * （文字可读性优先，不跟色相）。
     */
    fun playButtonBg(): Color =
        if (isLight()) lerp(top, Color.Black, 0.65f) else lerp(top, Color.White, 0.75f)
    fun playButtonIcon(): Color = if (isLight()) Color.White else Color.Black
    /** 封面自适应按钮底色：亮封面用深色半透明，暗封面用白色半透明。 */
    fun onCoverButtonBg(): Color =
        if (isLight()) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.14f)
}

/** WCAG 相对亮度（0 黑 → 1 白），纯函数，可单测。 */
fun Color.relativeLuminance(): Double {
    fun lin(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * lin(red) + 0.7152 * lin(green) + 0.0722 * lin(blue)
}

/**
 * MiniPlayer 专用玻璃的动态底色（0.1.19 第 5 项，纯函数，可单测）。
 *
 * 0.1.18 第 25 项的纯模糊（无 tint、无 veil）在完全黑色的背景上糊
 * 出来也是黑，MiniPlayer 整个看不见。加一层底：基准是 25% 透明度
 * 的深灰（#2C2C2E，与玻璃关时的实色回退 TokiMiniPlayer 同色），再
 * 按当前歌曲封面渐变的平均相对亮度 L（top/bottom 两端均值）动态调：
 * - L ≤ 0.04（近黑）：底提亮为白色、alpha 0.25——黑底上是一块
 *   可见的浅灰面；
 * - L ≥ 0.65（近白）：底为深灰 #2C2C2E、alpha 加深到 0.35——与
 *   白色背景分得开；
 * - 两锚点之间线性插值（颜色 White → #2C2C2E，alpha 0.25 → 0.35）。
 *
 * 信号与局限：MiniPlayer 的真实底景是它下面的页面内容，应用不做
 * 逐像素采样；这里用已算好、且本来就传给 MiniPlayer 的当前歌曲
 * 封面取色（CoverColors）作明暗代理——在封面渐变即页面背景的场合
 * 与底景一致，在固定深色的 tab 页上则跟着歌曲封面色调走、与身后
 * 列表内容只是近似（详见 0.1.19 NOTES.md 第 5 项）。
 */
fun miniPlayerGlassVeil(top: Color, bottom: Color, lightMode: Boolean = false): Color {
    var l = (top.relativeLuminance() + bottom.relativeLuminance()) / 2.0
    // 0.1.21 第 7 项：浅色模式下 MiniPlayer 身后是白色页面——封面再暗，
    // 底景也是亮的。把有效亮度抬到 ≥0.85，veil 落到深灰 #2C2C2E /
    // alpha≈0.35 一端：白色玻璃上压一层灰，栏体与白页分得开，栏上
    // 的深色文字（浅色 onSurface）也压得住。若不抬，深封面会算出
    // 白色 α0.25 的 veil，白上加白只剩描边、栏体几乎消失。深色模式
    // （lightMode=false）公式与之前一字不变。
    if (lightMode) l = maxOf(l, 0.85)
    val f = ((l - 0.04) / (0.65 - 0.04)).coerceIn(0.0, 1.0).toFloat()
    val base = lerp(Color.White, Color(0xFF2C2C2E), f)
    return base.copy(alpha = 0.25f + (0.35f - 0.25f) * f)
}

/**
 * 详情页整页渐变在高度比例 [fraction] 处的实际颜色（本轮第 10 条，
 * 纯函数，可单测）。详情页（歌单/歌手共用 DetailScaffold、专辑页
 * 自有头部）的整页背景都是三段竖直渐变：0 → [top]、0.5 → [bottom]、
 * 1 → [gradientBottom]（Brush 默认等距 stops）。封面下缘的淡出终点
 * 必须取这个值、与底边处的页面色严丝合缝——此前歌单页传
 * colorAt(1/3)、歌手页与专辑页传 top，都不是底边处的真实页面色，
 * 封面图与下方内容之间留下一条硬分割线（用户截图反馈）。
 */
fun detailGradientColorAt(top: Color, bottom: Color, gradientBottom: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return if (f <= 0.5f) {
        lerp(top, bottom, f / 0.5f)
    } else {
        lerp(bottom, gradientBottom, (f - 0.5f) / 0.5f)
    }
}

/**
 * 播放页「更多」面板的玻璃底色（本轮第 9 条，纯函数，可单测）。
 *
 * 口径（用户定稿）：模糊本体与底栏同款（32dp 全局配方，见
 * tokiContentGlassMiniPlayer）；底色不用 MiniPlayer 的亮度动态底，
 * 改为**取色自播放器主题色**——即播放页按封面取的那套 CoverColors
 * 渐变（top/bottom 中点色），再按深/浅模式分深浅：深色模式向黑
 * 压深、浅色模式向白提亮，alpha 同取全局 veil 强度 0.45（与底栏同口径，
 * 模糊透出，保毛玻璃质感）。面板内文字仍走应用主题色：深色模式
 * 浅字落在压深的封面底上、浅色模式深字落在提亮的封面底上，都
 * 可读。
 */
fun moreSheetGlassVeil(top: Color, bottom: Color, lightMode: Boolean): Color {
    val base = lerp(top, bottom, 0.5f)
    return if (lightMode) {
        lerp(base, Color.White, 0.62f).copy(alpha = TokiGlassParams.veilAlpha)
    } else {
        lerp(base, Color.Black, 0.45f).copy(alpha = TokiGlassParams.veilAlpha)
    }
}

/**
 * 半透明 veil 压在底色之上的合成色（纯函数，可单测）：标准 alpha
 * 合成（veil.rgb × veil.a + base.rgb × (1 − veil.a)），结果不透明。
 */
fun glassFallbackColor(veil: Color, base: Color): Color {
    val a = veil.alpha
    return Color(
        red = veil.red * a + base.red * (1f - a),
        green = veil.green * a + base.green * (1f - a),
        blue = veil.blue * a + base.blue * (1f - a),
        alpha = 1f,
    )
}

/**
 * 「更多」面板动画期间的实色回退（本轮 0136 第 3 条，纯函数，可
 * 单测）：面板入场/退场动画期间若挂实时模糊，面板节点每帧
 * 位移、Haze 要对整块面板面积逐帧重采样重模糊（背板又是随歌词
 * 进度常变的 haze 源），是弹出卡顿的主因。动画期间改用这块实色：
 * settled 玻璃的观感 ≈ veil（α0.45）压在被糊化的封面色背板上，
 * 背板的主导色就是渐变中点色，故回退色 = veil 合成到中点色上，
 * 与落位后的玻璃在色相/明度上几乎无差，切换不跳色。落位后换回
 * 实时玻璃（见 PlayerScreen 两处形态的 blurLive 门控）。
 */
fun moreSheetGlassFallback(top: Color, bottom: Color, lightMode: Boolean): Color =
    glassFallbackColor(moreSheetGlassVeil(top, bottom, lightMode), lerp(top, bottom, 0.5f))

/**
 * 主页推荐块封面下半的主题色淡出色（本轮 0124 第 24 项，纯函数，
 * JVM 单测覆盖）：取封面渐变中点色，深色模式压深、浅色模式提亮
 * （与 moreSheetGlassVeil 同方向），alpha 0.85——渐变在卡片下半
 * 由透明渐入到此色，压住封面下缘让底部文字（标题/副标题）读得清。
 * 每张卡用自己的封面色；无封面色时调用方回退原中性黑 scrim。
 */
fun coverBottomFadeColor(top: Color, bottom: Color, lightMode: Boolean): Color {
    val base = lerp(top, bottom, 0.5f)
    return if (lightMode) {
        lerp(base, Color.White, 0.35f).copy(alpha = 0.85f)
    } else {
        lerp(base, Color.Black, 0.45f).copy(alpha = 0.85f)
    }
}

/**
 * 「我的」页（原账户与设置弹窗）的玻璃底色（本轮第 1 条，纯函数，
 * 可单测）：与播放页「更多」面板同一套配方（[moreSheetGlassVeil]），
 * 让两页同属一个视觉家族。没有主题色时（无当前歌曲、取不到封面
 * 取色）返回 null，调用方回退到该页原底色（不透明
 * surfaceContainerLow），不硬套一个无关颜色。
 */
fun settingsSheetGlassVeil(coverColors: CoverColors?, lightMode: Boolean): Color? {
    val c = coverColors ?: return null
    if (lightMode) return moreSheetGlassVeil(c.top, c.bottom, lightMode = true)
    // 本轮（0124）第 2 项：深色模式下旧配方（中点色压向纯黑 0.45）出的底色与
    // 页面底（TokiBlack 纯黑）太接近，玻璃面与背景糊成一片。改法：先轻压
    // （0.2 向黑）保留封面色相，再向深灰 #2C2C2E 混 0.5——结果是带封面色调
    // 的深灰，与纯黑底拉开一档明度差，分隔清楚但仍克制（不发亮、不发灰白）。
    val mid = lerp(c.top, c.bottom, 0.5f)
    val darkened = lerp(mid, Color.Black, 0.2f)
    return lerp(darkened, Color(0xFF2C2C2E), 0.5f).copy(alpha = TokiGlassParams.veilAlpha)
}

val CoverColorsFallback: CoverColors = CoverColors(TokiWarmTop, TokiWarmBottom)
private val darkMonochrome = CoverColors(Color(0xFF353535), Color(0xFF242424))
private val lightMonochrome = CoverColors(Color(0xFFF0F0F0), Color(0xFFDDDDDD))

/**
 * 详情页封面主题色板（2026-12-11 用户要求，纯函数，可单测）：歌单 /
 * 歌手 / 专辑详情页的返回、关注/收藏、播放行按钮、标题文本与
 * MiniPlayer 底色统一取当前页封面主题色。颜色先「中和」：封面渐变
 * 中点色向同亮度灰混 35% 降饱和，再按模式分系——
 * - 浅色模式走淡色系：容器向白混 78%（强档 58%），容器上文字/图标
 *   向黑混 72%（带封面色相的深字，压在淡底上对比充足）；
 * - 深色模式走暗色系：容器向黑混 52%（强档 30%，更饱和一档），
 *   容器上文字/图标向白混 82%（带色相的浅字）。
 * [title] 是压在封面渐变背景上的页标题色：渐变上端最亮通道已被取色
 * 压到 0.45、整体偏暗，故两模式标题都取浅色相字，浅色模式更淡
 * （向白 86%）、深色模式更沉（向白 64%），保证可读且与模式呼应。
 * [accent]/[accentOn] 是主播放钮：比容器强一档（浅色向白 42%、
 * 深色向黑 12% 的饱和中调），图标与之反色。
 */
data class DetailCoverTheme(
    val container: Color,
    val containerStrong: Color,
    val onContainer: Color,
    val title: Color,
    val titleDim: Color,
    val accent: Color,
    val accentOn: Color,
    // Selected tracks are still on the page surface, not on a stronger control tile.
    val selectedRowContainer: Color = containerStrong,
    val selectedRowSubtitle: Color = onContainer.copy(alpha = 0.66f),
)

fun detailCoverTheme(top: Color, bottom: Color, lightMode: Boolean): DetailCoverTheme {
    // 莫奈取色（2026-12-11 第 11 项）：封面种子色 → CIELCh 色相/
    // 色度 → 按 Material 色调体系在固定明度档（tone = L*）生成
    // 角色色，色度按角色封顶（容器克制、accent 放开），与 HCT
    // tonal palette 同口径（LCh 近似 HCT，纯函数可单测）。
    val seed = lerp(top, bottom, 0.5f)
    val (hue, chroma) = seedHueChroma(seed)
    fun tone(t: Float, chromaCap: Float): Color =
        lchToColor(t, minOf(chroma, chromaCap), hue)
    // 2026-12-12 第 7 项：主题色加强——各角色色度上限整体
    // 上调（容器 36→54、强档 40/42→62、accent 72/64→90、
    // 标题 24/28→44），容器明度档向中间收（浅 90→86/80→74、
    // 深 30→34/38→44），色相存在感明显提升；on 色保持高对比。
    return if (lightMode) {
        DetailCoverTheme(
            container = tone(86f, 54f),
            containerStrong = tone(74f, 62f),
            onContainer = tone(12f, 48f),
            title = tone(94f, 44f),
            titleDim = tone(94f, 44f).copy(alpha = 0.78f),
            accent = tone(40f, 90f),
            accentOn = tone(100f, 8f),
            // A lighter cover-colored tint separates the selected song without a dark grey block.
            selectedRowContainer = lchToColor(82f, minOf(chroma * 1.20f, 48f), hue),
            selectedRowSubtitle = tone(32f, 28f),
        )
    } else {
        DetailCoverTheme(
            container = tone(34f, 54f),
            containerStrong = tone(44f, 62f),
            onContainer = tone(92f, 44f),
            title = tone(90f, 44f),
            titleDim = tone(90f, 44f).copy(alpha = 0.78f),
            accent = tone(80f, 90f),
            accentOn = tone(18f, 56f),
        )
    }
}

/** sRGB → CIELCh 色相（度）与色度（D65）。 */
internal fun seedHueChroma(color: Color): Pair<Float, Float> {
    fun lin(v: Float): Float = if (v <= 0.04045f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val r = lin(color.red); val g = lin(color.green); val b = lin(color.blue)
    val x = (0.4124f * r + 0.3576f * g + 0.1805f * b) / 0.95047f
    val y = 0.2126f * r + 0.7152f * g + 0.0722f * b
    val z = (0.0193f * r + 0.1192f * g + 0.9505f * b) / 1.08883f
    fun f(t: Float): Float = if (t > 0.008856f) Math.cbrt(t.toDouble()).toFloat() else 7.787f * t + 16f / 116f
    val fx = f(x); val fy = f(y); val fz = f(z)
    val l = 116f * fy - 16f
    val a = 500f * (fx - fy)
    val bb = 200f * (fy - fz)
    val chroma = kotlin.math.sqrt(a * a + bb * bb)
    var hue = Math.toDegrees(kotlin.math.atan2(bb.toDouble(), a.toDouble())).toFloat()
    if (hue < 0f) hue += 360f
    // 灰度种子色度近 0：色相无意义，色度直接归零走中性色调。
    return hue to if (l < 2f || l > 98f) 0f else chroma
}

/** CIELCh（tone=L*、色度、色相）→ sRGB，越界通道钳制。 */
internal fun lchToColor(tone: Float, chroma: Float, hueDeg: Float): Color {
    val hRad = Math.toRadians(hueDeg.toDouble())
    val a = (chroma * kotlin.math.cos(hRad)).toFloat()
    val b = (chroma * kotlin.math.sin(hRad)).toFloat()
    val fy = (tone + 16f) / 116f
    val fx = fy + a / 500f
    val fz = fy - b / 200f
    fun inv(f: Float): Float {
        val cube = f * f * f
        return if (cube > 0.008856f) cube else (f - 16f / 116f) / 7.787f
    }
    val x = inv(fx) * 0.95047f
    val y = if (tone > 903.3f * 0.008856f) Math.pow((tone + 16.0) / 116.0, 3.0).toFloat() else tone / 903.3f
    val z = inv(fz) * 1.08883f
    val rLin = 3.2406f * x - 1.5372f * y - 0.4986f * z
    val gLin = -0.9689f * x + 1.8758f * y + 0.0415f * z
    val bLin = 0.0557f * x - 0.2040f * y + 1.0570f * z
    fun enc(v: Float): Float {
        val c = v.coerceIn(0f, 1f)
        return if (c <= 0.0031308f) 12.92f * c else 1.055f * Math.pow(c.toDouble(), 1.0 / 2.4).toFloat() - 0.055f
    }
    return Color(enc(rLin), enc(gLin), enc(bLin))
}

/**
 * 详情页主题色（纯函数，2026-12-13 批次 A 第 3 项）：恒有主题色，
 * 不再有「无主题色」页面。旧口径 detailCoverThemeOrNull 在无封面 /
 * 取色回退暖棕（无封面）时返回 null，整页
 * 按钮/行/顶栏/MiniPlayer 全部退回中性色——用户反馈「部分页面
 * 没有主题色」正是这一档。页面渐变背景在这些情况下本就是回退
 * 暖棕（或灰度种子），按同一份 coverColors 生成色板与背景同源：
 * 灰度种子色度归零走中性灰阶、暖棕走暖色板，都不算硬套无关色；
 * 取色到达后渐变与色板同帧切换。明度档严格按模式（浅色淡系 /
 * 深色暗系，见 [detailCoverTheme]），不按封面亮度串档。
 */
fun detailCoverThemeFor(coverColors: CoverColors, lightMode: Boolean): DetailCoverTheme {
    val theme = detailCoverTheme(coverColors.top, coverColors.bottom, lightMode)
    // Chromatic artwork gradients stay dark even in light mode; only the
    // light neutral gradient needs a different foreground on the player.
    return if (coverColors == lightMonochrome) theme.copy(
        title = theme.onContainer,
        titleDim = theme.onContainer.copy(alpha = 0.78f),
    ) else theme
}

/** Flat, cover-tinted detail canvas and the controls/foreground paired with it. */
data class DetailPagePalette(val background: Color, val controls: DetailCoverTheme)

fun detailPagePalette(coverColors: CoverColors, lightMode: Boolean): DetailPagePalette {
    val seed = lerp(coverColors.top, coverColors.bottom, 0.5f)
    val (hue, chroma) = seedHueChroma(seed)
    val background = lchToColor(if (lightMode) 94f else 17f, minOf(chroma, 28f), hue)
    val controls = detailCoverThemeFor(coverColors, lightMode)
    return DetailPagePalette(
        background = background,
        controls = controls.copy(
            title = controls.onContainer,
            titleDim = controls.onContainer.copy(alpha = 0.78f),
        ),
    )
}

/**
 * 两档面板按钮主题（2026-12-13 批次 B 第 7/8 项，纯函数）：面板
 * 恒黑底，按钮恒取封面色深色系（lightMode=false 的色板），与
 * 应用深浅模式无关——浅色系容器压黑底再配白字即用户明令禁止的
 * 浅底浅字。无封面语境（「我的」无当前歌曲）时给全局中性深色
 * （#2C2C2E/#3D3D4E + 播放键米色 accent），不硬套无关色相；
 * 头像无现成取色管线，不为此新增采样。
 */
fun sheetButtonTheme(coverColors: CoverColors?): DetailCoverTheme =
    if (coverColors != null) {
        detailCoverTheme(coverColors.top, coverColors.bottom, lightMode = false)
    } else {
        DetailCoverTheme(
            container = Color(0xFF2C2C2E),
            containerStrong = Color(0xFF3D3D4E),
            onContainer = Color.White,
            title = Color.White,
            titleDim = Color.White.copy(alpha = 0.78f),
            accent = TokiPlayKey,
            accentOn = TokiPlayKeyIcon,
        )
    }

/**
 * 从封面像素算渐变（纯函数，可单测，不依赖 Android Bitmap）。
 *
 * 做法：取不透明像素的平均色；灰度/白/黑封面（饱和度过低或过暗）选用中性灰；
 * 其余先饱和外推 1.35 倍、最亮通道缩放到 0.58 左右（保证白字对比度），下端再压暗 48%（2026-12-12 第 7 项加强）。
 * 返回 packed ARGB（top, bottom）。
 */
fun coverGradientFromPixels(pixels: IntArray): Pair<Int, Int> {
    if (pixels.isEmpty()) return fallbackPair()
    var rSum = 0L; var gSum = 0L; var bSum = 0L; var n = 0L
    for (p in pixels) {
        if ((p ushr 24) < 0x10) continue
        rSum += (p shr 16) and 0xFF; gSum += (p shr 8) and 0xFF; bSum += p and 0xFF; n++
    }
    if (n == 0L) return fallbackPair()
    val r = rSum.toDouble() / n / 255.0
    val g = gSum.toDouble() / n / 255.0
    val b = bSum.toDouble() / n / 255.0
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    // Near-grey / near-white / near-black: use the neutral palette, not missing art.
    if (max - min < 0.05 || max < 0.03) {
        return darkMonochrome.top.toArgbInt() to darkMonochrome.bottom.toArgbInt()
    }
    // 2026-12-12 第 7 项：播放器主题色加强——平均色先做饱和
    // 提升（各通道绕均值外推 1.35 倍，钳制 0..1），最亮通道
    // 目标从 0.45 提到 0.58，下端压暗系数 0.45→0.52：背景
    // 渐变色相更浓、更亮一档，但仍保证白字可读、不刺眼。
    val mean = (r + g + b) / 3.0
    fun sat(v: Double): Double = (mean + (v - mean) * 1.35).coerceIn(0.0, 1.0)
    val rs = sat(r); val gs = sat(g); val bs = sat(b)
    val maxS = maxOf(rs, gs, bs)
    val scale = (0.58 / maxS).coerceIn(0.5, 3.0)
    fun pack(rv: Double, gv: Double, bv: Double): Int {
        val ri = (rv * 255.0).toInt().coerceIn(0, 255)
        val gi = (gv * 255.0).toInt().coerceIn(0, 255)
        val bi = (bv * 255.0).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }
    val top = pack(rs * scale, gs * scale, bs * scale)
    val bottom = pack(rs * scale * 0.52, gs * scale * 0.52, bs * scale * 0.52)
    return top to bottom
}

private fun fallbackPair(): Pair<Int, Int> =
    (TokiWarmTop.toArgbInt() to TokiWarmBottom.toArgbInt())

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f).toInt().coerceIn(0, 255)
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

fun coverColorsFromPixels(pixels: IntArray): CoverColors {
    val (top, bottom) = coverGradientFromPixels(pixels)
    return CoverColors(Color(top), Color(bottom))
}

private val artworkCaches = WeakHashMap<ImageLoader, ArtworkValueCache<String, CoverColors>>()

private fun artworkCache(imageLoader: ImageLoader): ArtworkValueCache<String, CoverColors> =
    synchronized(artworkCaches) { artworkCaches.getOrPut(imageLoader) { ArtworkValueCache(96) } }

/** Only stable remote artwork enters the shared cache; local files may change in place. */
private fun isCacheableArtwork(url: String): Boolean =
    url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

private data class PlaylistArtworkHint(val id: Long, val url: String)
private val lastOpenedPlaylistArtwork = WeakHashMap<ImageLoader, PlaylistArtworkHint>()

/** Route metadata from the actual tapped card, available before the playlist API returns. */
internal fun hintOpenedPlaylistArtwork(imageLoader: ImageLoader, playlistId: Long, url: String) {
    synchronized(lastOpenedPlaylistArtwork) {
        if (isCacheableArtwork(url)) {
            lastOpenedPlaylistArtwork[imageLoader] = PlaylistArtworkHint(playlistId, url)
        } else {
            lastOpenedPlaylistArtwork.remove(imageLoader)
        }
    }
}

@Composable
internal fun rememberOpenedPlaylistArtwork(playlistId: Long): String {
    val loader = LocalContext.current.imageLoader
    return remember(loader, playlistId) {
        synchronized(lastOpenedPlaylistArtwork) {
            lastOpenedPlaylistArtwork[loader]?.takeIf { it.id == playlistId }?.url.orEmpty()
        }
    }
}

/** Sample an image Coil has already decoded for an on-screen card; no second request. */
internal suspend fun warmPlaylistArtworkColors(imageLoader: ImageLoader, url: String, result: SuccessResult) {
    if (isCacheableArtwork(url)) loadedArtworkColors(imageLoader, url, result)
}

/** Keep mutable local artwork out of the URL cache, but allow a card to theme itself from it. */
internal suspend fun loadedArtworkColors(imageLoader: ImageLoader, url: String, result: SuccessResult): CoverColors? {
    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return null
    suspend fun sample(): CoverColors? =
        withContext(Dispatchers.Default) {
            runCatching {
                val software = if (bitmap.config == Bitmap.Config.HARDWARE) {
                    bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
                } else {
                    bitmap
                }
                val factor = minOf(1f, 48f / maxOf(software.width, software.height))
                val sample = Bitmap.createScaledBitmap(
                    software,
                    (software.width * factor).toInt().coerceAtLeast(1),
                    (software.height * factor).toInt().coerceAtLeast(1),
                    true,
                )
                paletteFromBitmap(sample)
            }.getOrElse { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                null
            }
        }
    return if (isCacheableArtwork(url)) artworkCache(imageLoader).getOrLoad(url) { sample() } else sample()
}

private fun paletteFromBitmap(bitmap: Bitmap): CoverColors? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val colors = coverColorsFromPixels(pixels)
    return if (colors == CoverColorsFallback) darkMonochrome else colors
}

/** Coil decodes a 48px sample; unavailable images are never cached as grey. */
private suspend fun extractCoverColors(
    picUrl: String,
    context: Context,
    imageLoader: ImageLoader,
): CoverColors? = withContext(Dispatchers.IO) {
    runCatching {
        val request = ImageRequest.Builder(context).data(picUrl).size(48)
            .allowHardware(false).build()
        val result = imageLoader.execute(request)
        if (result !is SuccessResult) return@runCatching null
        val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap
            ?: result.drawable.toBitmap()
        paletteFromBitmap(bitmap)
    }.getOrElse { error ->
        if (error is kotlinx.coroutines.CancellationException) throw error
        null
    }
}

internal fun coverColorsForDisplay(colors: CoverColors, lightMode: Boolean): CoverColors =
    if (lightMode && colors == darkMonochrome) lightMonochrome else colors

/** A mode switch only remaps neutral covers; returning to artwork uses its existing palette. */
@Composable
fun rememberCoverColors(songId: Long, picUrl: String, placeholderUrl: String = ""): CoverColors {
    val lightMode = !LocalDarkTheme.current
    val context = LocalContext.current
    val imageLoader = context.imageLoader
    val cache = remember(imageLoader, picUrl) {
        if (isCacheableArtwork(picUrl)) artworkCache(imageLoader) else null
    }
    // Remote artwork is keyed by URL, including across different songs on an album.
    // Local artwork still follows its item identity since a content path may be mutable.
    val localItemKey = if (cache == null) songId else null
    var colors by remember(imageLoader, localItemKey, picUrl, placeholderUrl) {
        // A different-size URL from details should not flash neutral while refreshing.
        val hinted = if (isCacheableArtwork(placeholderUrl)) artworkCache(imageLoader).peek(placeholderUrl) else null
        mutableStateOf(if (picUrl.isBlank()) CoverColorsFallback else cache?.peek(picUrl) ?: hinted ?: darkMonochrome)
    }
    LaunchedEffect(imageLoader, localItemKey, picUrl, placeholderUrl) {
        if (picUrl.isBlank()) return@LaunchedEffect
        val actual = if (cache != null) {
            cache.getOrLoad(picUrl) { extractCoverColors(picUrl, context, imageLoader) }
        } else {
            extractCoverColors(picUrl, context, imageLoader)
        }
        if (actual != null) colors = actual
    }
    return coverColorsForDisplay(colors, lightMode)
}
