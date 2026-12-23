package com.tokimusic.app.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * Material 3 Expressive theme.
 *
 * Colors: TokiMusic 取色方案（见 [tokiMusicColorScheme]）——深色为
 * 默认；0.1.21 第 7 项起可在个性化切换浅色（[tokiMusicLightColorScheme]）。
 * Motion: expressive by default, standard when reduce-motion is on.
 * Shapes and the type scale sizes are Material defaults.
 * Latin is Inter, Chinese is Source Han Sans. All text is Bold
 * (user 2026-11-21: global Bold, intentionally deviates from the
 * TokiUI 0.2.0-b1 rule of titles Bold / body Regular).
 */

val LocalDarkTheme = staticCompositionLocalOf { false }
// Custom navigation and modal transitions do not read Material's MotionScheme.
internal val LocalReduceMotion = staticCompositionLocalOf { false }
internal val LocalCustomAccent = staticCompositionLocalOf { false }

data class ThemePreferences(
    val reduceMotion: Boolean = false,
    // 0.1.21 第 7 项：浅色模式（默认关 = 深色，外观与之前一字不变）。
    val lightMode: Boolean = false,
    val accentArgb: Int? = null,
    val dynamicColor: Boolean = false,
    val sharedPageMotion: Boolean = true,
    // 0.1.21 第 4 项：backdropBlur 字段已删——玻璃模糊开关与实色
    // 预设一并删除，外观固定玻璃，TokiMusicApp 统一传固定值 true。
)

private fun Typography.withTokiType(family: FontFamily): Typography {
    fun TextStyle.bold() = copy(fontFamily = family, fontWeight = FontWeight.Bold)
    return Typography(
        displayLarge = displayLarge.bold(), displayMedium = displayMedium.bold(), displaySmall = displaySmall.bold(),
        headlineLarge = headlineLarge.bold(), headlineMedium = headlineMedium.bold(), headlineSmall = headlineSmall.bold(),
        titleLarge = titleLarge.bold(), titleMedium = titleMedium.bold(), titleSmall = titleSmall.bold(),
        bodyLarge = bodyLarge.bold(), bodyMedium = bodyMedium.bold(), bodySmall = bodySmall.bold(),
        labelLarge = labelLarge.bold(), labelMedium = labelMedium.bold(), labelSmall = labelSmall.bold(),
        // TokiStudio 0.1.10: the 15 emphasized styles, all Bold like the base scale.
        displayLargeEmphasized = displayLargeEmphasized.bold(), displayMediumEmphasized = displayMediumEmphasized.bold(), displaySmallEmphasized = displaySmallEmphasized.bold(),
        headlineLargeEmphasized = headlineLargeEmphasized.bold(), headlineMediumEmphasized = headlineMediumEmphasized.bold(), headlineSmallEmphasized = headlineSmallEmphasized.bold(),
        titleLargeEmphasized = titleLargeEmphasized.bold(), titleMediumEmphasized = titleMediumEmphasized.bold(), titleSmallEmphasized = titleSmallEmphasized.bold(),
        bodyLargeEmphasized = bodyLargeEmphasized.bold(), bodyMediumEmphasized = bodyMediumEmphasized.bold(), bodySmallEmphasized = bodySmallEmphasized.bold(),
        labelLargeEmphasized = labelLargeEmphasized.bold(), labelMediumEmphasized = labelMediumEmphasized.bold(), labelSmallEmphasized = labelSmallEmphasized.bold(),
    )
}

/** Respect the animator-duration accessibility setting even if the app switch is off. */
@Composable
internal fun rememberSystemReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var reduced by remember(resolver) { mutableStateOf(!ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = !ValueAnimator.areAnimatorsEnabled()
            }
        }
        val registered = runCatching {
            resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        }.isSuccess
        reduced = !ValueAnimator.areAnimatorsEnabled()
        onDispose { if (registered) resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokiMusicTheme(
    reduceMotion: Boolean = false,
    lightMode: Boolean = false,
    accentArgb: Int? = null,
    dynamicColor: Boolean = false,
    expressivePalette: Boolean = false,
    content: @Composable () -> Unit,
) {
    // 深色默认；lightMode 时整套换浅色方案（LocalDarkTheme 供 Glass.kt
    // 的玻璃 helper 与 tokiPageColor / tokiPillColor 等成对取色用）。
    val dark = !lightMode
    // Touch the capability object before any Haze node is created.
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colorScheme = remember(dark, accentArgb, dynamicColor, expressivePalette, context, configuration) {
        val defaults = if (dark) darkColorScheme() else lightColorScheme()
        val resolved = when {
            dynamicColor -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            accentArgb != null -> defaults.withSeedAccent(accentArgb, dark)
            expressivePalette -> defaults.withSeedAccent(0xff77d5a0.toInt(), dark)
            else -> defaults
        }
        if (expressivePalette && dark) resolved.copy(
            background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xff111315), surfaceContainer = Color(0xff16181b),
            surfaceContainerHigh = Color(0xff1d2023), surfaceContainerHighest = Color(0xff272a2d),
            onBackground = Color(0xffe4e7e4), onSurface = Color(0xffe4e7e4), onSurfaceVariant = Color(0xffb9c1bd),
        ) else resolved
    }
    // MaterialExpressiveTheme does not provide LocalContentColor: bare Text()
    // would default to black and vanish on dark backgrounds. Provide the
    // theme's onBackground here, as TokiStudio 0.1.10-aligned apps do.
    CompositionLocalProvider(
        LocalDarkTheme provides dark,
        LocalReduceMotion provides reduceMotion,
        LocalCustomAccent provides (dynamicColor || accentArgb != null),
        LocalContentColor provides colorScheme.onBackground,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            shapes = Shapes(),
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            // 本轮（0133）第 2 条：主题字体族用 ChromeFamily（苹方
            // Bold 居族首）而非 InterFamily——经主题取字体的
            // Material3 内部文字（输入框等）汉字才不会落系统字体，
            // 机制见 AppTypeface 的 ChromeFamily 注释。App 代码的
            // 文字走 TokiText 路由，不经这里选字体。
            typography = Typography(),
            content = content,
        )
    }
}
