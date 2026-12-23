package com.tokimusic.app.player

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableString
import android.text.TextUtils
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.tokimusic.app.R
import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.ui.theme.TextFontKind
import com.tokimusic.app.ui.theme.segmentTextRuns
import com.tokimusic.app.ui.theme.textFontKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 悬浮歌词字号范围与默认（sp，0.1.21 追加）：设置滑杆与悬浮窗共用同一口径。 */
const val FLOATING_LYRICS_MIN_TEXT_SP = 12f
const val FLOATING_LYRICS_MAX_TEXT_SP = 28f
const val FLOATING_LYRICS_DEFAULT_TEXT_SP = 16f

/** 悬浮歌词顶部位置上限（占屏幕高度的比例）：0 = 贴顶，上限保证整行留在屏内。 */
const val FLOATING_LYRICS_MAX_TOP_FRACTION = 0.85f

/** 悬浮歌词水平偏移范围（本轮追加）：-1 = 最左、0 = 居中、1 = 最右（偏移量 = 比例 × 屏宽 / 2）。 */
const val FLOATING_LYRICS_MAX_HORIZONTAL_FRACTION = 1f

/** 字号钳制（纯函数，JVM 单测覆盖）：越界值收进 [FLOATING_LYRICS_MIN_TEXT_SP, FLOATING_LYRICS_MAX_TEXT_SP]。 */
fun clampFloatingTextSizeSp(v: Float): Float =
    v.coerceIn(FLOATING_LYRICS_MIN_TEXT_SP, FLOATING_LYRICS_MAX_TEXT_SP)

const val FLOATING_LYRICS_MIN_OPACITY = 0.1f

fun clampFloatingOpacity(value: Float): Float =
    if (value.isFinite()) value.coerceIn(FLOATING_LYRICS_MIN_OPACITY, 1f) else 1f

fun floatingLyricsWindowAlpha(opacity: Float, touchLimit: Float): Float =
    clampFloatingOpacity(opacity) * touchLimit.coerceIn(0f, 1f)

/** 顶部位置钳制（纯函数，JVM 单测覆盖）：0..[FLOATING_LYRICS_MAX_TOP_FRACTION]。 */
fun clampFloatingTopFraction(v: Float): Float = v.coerceIn(0f, FLOATING_LYRICS_MAX_TOP_FRACTION)

/** 颜色映射（纯函数，JVM 单测覆盖）：只有黑/白两档，返回 ARGB。 */
fun floatingLyricsTextArgb(black: Boolean): Int = if (black) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()

/** 位置比例 → 窗口 y 偏移像素（纯函数，JVM 单测覆盖）：先钳制再按屏高换算。 */
fun floatingLyricsTopPx(fraction: Float, screenHeightPx: Int): Int =
    (clampFloatingTopFraction(fraction) * screenHeightPx.coerceAtLeast(0)).toInt()

/** 水平偏移钳制（纯函数，JVM 单测覆盖）：-[FLOATING_LYRICS_MAX_HORIZONTAL_FRACTION]..上限。 */
fun clampFloatingHorizontalFraction(v: Float): Float =
    v.coerceIn(-FLOATING_LYRICS_MAX_HORIZONTAL_FRACTION, FLOATING_LYRICS_MAX_HORIZONTAL_FRACTION)

/**
 * 悬浮窗的宽度模式（本轮 0127 第 13 条，JVM 单测覆盖）：必须
 * WRAP_CONTENT。根因：之前窗口宽 MATCH_PARENT——窗口被拉满整个
 * 屏宽，WindowManager 对满宽窗口忽略 LayoutParams.x，文字又在
 * TextView 里居中，所以水平比例怎么改都纹丝不动（竖向 y 不受影响，
 * 因为高度是 WRAP_CONTENT）。改成 WRAP_CONTENT 后窗口只包住文字，
 * 以 CENTER_HORIZONTAL 为原点、x 偏移才真正生效，与设置预览的
 * 几何（中心为原点、比例 × 屏宽 / 2）一致；文字最大宽由
 * TextView.maxWidth 钳在屏宽，长句仍省略号截断、不撑出屏幕。
 */
const val FLOATING_LYRICS_WINDOW_WIDTH: Int = WindowManager.LayoutParams.WRAP_CONTENT

/** 水平比例 → 窗口 x 偏移像素（纯函数，JVM 单测覆盖）：窗口以居中为原点，偏移 = 钳制后的比例 × 屏宽 / 2。 */
fun floatingLyricsXOffsetPx(fraction: Float, screenWidthPx: Int): Int =
    (clampFloatingHorizontalFraction(fraction) * screenWidthPx.coerceAtLeast(0) / 2f).toInt()

/**
 * 悬浮歌词控制器（0.1.21 追加，用户拍板形态）：一个无背景、无边框的
 * WindowManager 悬浮窗，只显示当前歌词行文本本身，锚在屏幕顶部区域。
 *
 * - 窗口带 FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE：点击全穿透，不可
 *   选中、不可拖动，绝不拦截底下应用的操作（用户叮嘱的「占用控制」）。
 * - 内容来源与实时歌词通知共用播放服务发布的 [LiveLyricLine]。
 *   用服务的歌曲键对齐当前歌曲，切歌/无歌词/队列清空不会显示旧行。
 * - 开关关、权限被撤、无当前歌曲、无当前行，任一成立即 removeView，
 *   不留后台残留。颜色/大小/位置只从 SettingsStore 读，只能在
 *   设置 > 歌词里调，本体没有任何交互入口。
 * - 本轮（0127）第 13 条：水平位置此前完全无效——窗口宽
 *   MATCH_PARENT 时 LayoutParams.x 被忽略（见
 *   FLOATING_LYRICS_WINDOW_WIDTH）；改 WRAP_CONTENT 后水平与
 *   竖向走同一套机制（设置预览拖动 → 比例落盘 → 窗口参数生效）。
 * - 承载：Application 级（TokiMusicApplication 创建并 start），不依赖
 *   Activity 存活；随播放服务与当前歌曲的歌词更新。
 */
class FloatingLyricsController(
    context: Context,
    private val store: SettingsStore,
    private val player: PlayerController,
) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyguard = appContext.getSystemService(android.app.KeyguardManager::class.java)
    private val power = appContext.getSystemService(android.os.PowerManager::class.java)
    private val touchOpacityLimit = appContext.getSystemService(android.hardware.input.InputManager::class.java)
        ?.maximumObscuringOpacityForTouch ?: 0.8f
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var textView: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var shownText: String? = null
    private var appliedBlack: Boolean? = null
    private var appliedSizeSp: Float? = null
    private var appliedTopPx: Int? = null
    private var appliedXPx: Int? = null
    private var appliedMaxWidthPx: Int? = null

    fun start() {
        scope.launch {
            while (isActive) {
                runCatching { tick() }
                delay(300)
            }
        }
    }

    private fun tick() {
        val line = LiveLyricLine.forSong(player.state.value.current?.let(::lyricDocumentKey))
        if (!store.floatingLyricsEnabled || line == null ||
            power?.isInteractive != true || keyguard?.isKeyguardLocked != false ||
            !Settings.canDrawOverlays(appContext)
        ) {
            hide()
            return
        }
        show(line)
    }

    private fun show(line: String) {
        val black = store.floatingLyricsBlack
        val sizeSp = clampFloatingTextSizeSp(store.floatingLyricsTextSizeSp)
        val topPx = floatingLyricsTopPx(
            store.floatingLyricsTopFraction,
            appContext.resources.displayMetrics.heightPixels,
        )
        val xPx = floatingLyricsXOffsetPx(
            store.floatingLyricsHorizontalFraction,
            appContext.resources.displayMetrics.widthPixels,
        )
        val tv = textView ?: createView().also { textView = it }
        // 本轮（0127）第 13 条：WRAP_CONTENT 窗口下文字最大宽钳在
        // 当前屏宽（旋转后跟着更新），长句在屏内截断。
        val screenWidthPx = appContext.resources.displayMetrics.widthPixels
        if (appliedMaxWidthPx != screenWidthPx) {
            tv.maxWidth = screenWidthPx
            appliedMaxWidthPx = screenWidthPx
        }
        if (shownText != line) {
            // 本轮（0133）第 2 条：此前这个 TextView 从没设过 typeface，
            // 全文走系统默认字体——是 TokiText 够不到的原生 View 漏点。
            // 改为与 Compose 侧同口径：整行按 textFontKind 选包内字体
            // （汉字苹方 Bold / 假名 JP Bold / 谚文 KR Bold / 其余
            // Inter），数字与标点段再叠 Inter 的 TypefaceSpan（0132
            // 第 11 条口径，原生侧用 segmentTextRuns 同一分段表）。
            tv.typeface = baseTypefaceFor(line)
            tv.text = styledLine(line)
            shownText = line
        }
        if (appliedBlack != black) {
            tv.setTextColor(floatingLyricsTextArgb(black))
            val density = appContext.resources.displayMetrics.density
            tv.setShadowLayer(2f * density, 0f, density,
                if (black) 0x99FFFFFF.toInt() else 0xAA000000.toInt())
            appliedBlack = black
        }
        if (appliedSizeSp != sizeSp) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            appliedSizeSp = sizeSp
        }
        val p = params ?: return
        val alpha = floatingLyricsWindowAlpha(store.floatingLyricsOpacity, touchOpacityLimit)
        var layoutDirty = p.alpha != alpha
        if (layoutDirty) p.alpha = alpha
        if (appliedTopPx != topPx) {
            p.y = topPx
            appliedTopPx = topPx
            layoutDirty = true
        }
        if (appliedXPx != xPx) {
            p.x = xPx
            appliedXPx = xPx
            layoutDirty = true
        }
        if (tv.parent == null) {
            // 权限在 canDrawOverlays 检查后被撤等竞态下 addView 会抛异常：
            // 吞掉并丢弃视图引用，下一 tick 重建重试，不崩溃。
            runCatching { windowManager.addView(tv, p) }.onFailure {
                textView = null
                params = null
                shownText = null
                appliedBlack = null
                appliedSizeSp = null
                appliedTopPx = null
                appliedXPx = null
                appliedMaxWidthPx = null
            }
        } else if (layoutDirty) {
            runCatching { windowManager.updateViewLayout(tv, p) }
        }
    }

    private fun hide() {
        val tv = textView ?: return
        if (tv.parent != null) runCatching { windowManager.removeView(tv) }
        textView = null
        params = null
        shownText = null
        appliedBlack = null
        appliedSizeSp = null
        appliedTopPx = null
        appliedXPx = null
        appliedMaxWidthPx = null
    }

    // 2026-12-11 第 7 项：悬浮歌词用系统当前字体粗体。
    private fun baseTypefaceFor(line: String): Typeface = Typeface.DEFAULT_BOLD

    private fun styledLine(line: String): CharSequence = line

    private fun createView(): TextView {
        val tv = TextView(appContext).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            isClickable = false
            isFocusable = false
            setTextIsSelectable(false)
            // 一行、无底板，保留状态栏歌词的轻量感。这里是独立悬浮窗，
            // 不覆盖或替换 Android 自己的状态栏。
            setBackgroundColor(0)
        }
        params = WindowManager.LayoutParams(
            // 本轮（0127）第 13 条：宽 WRAP_CONTENT（见
            // FLOATING_LYRICS_WINDOW_WIDTH 的根因注释）——MATCH_PARENT
            // 时 x 偏移被忽略，水平位置永远居中。
            FLOATING_LYRICS_WINDOW_WIDTH,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0
            // Android 12+ treats high-opacity overlays as obscuring touches,
            // even when marked not touchable. Respect the platform threshold.
            alpha = floatingLyricsWindowAlpha(store.floatingLyricsOpacity, touchOpacityLimit)
            setFitInsetsTypes(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout())
            setFitInsetsIgnoringVisibility(true)
        }
        return tv
    }
}
