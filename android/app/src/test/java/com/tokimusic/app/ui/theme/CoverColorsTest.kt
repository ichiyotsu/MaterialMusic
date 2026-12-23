package com.tokimusic.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** coverGradientFromPixels 是纯函数：用合成像素数组覆盖暖色/白/黑/灰/空五种封面。 */
class CoverColorsTest {
    private fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a shl 24) or (r shl 16) or (g shl 8) or b

    private fun channel(pixel: Int, shift: Int): Int = (pixel shr shift) and 0xFF

    @Test
    fun warmCoverKeepsHueAndDarkensForWhiteText() {
        // 暖棕封面（近似截图 1 的主色）：平均色应保持 r>g>b，下端比上端暗一半左右。
        val pixels = IntArray(64) { argb(0xFF, 0x8A, 0x4A, 0x20) }
        val (top, bottom) = coverGradientFromPixels(pixels)
        assertTrue(channel(top, 16) > channel(top, 8))
        assertTrue(channel(top, 8) > channel(top, 0))
        // 最亮通道缩放到 0.58 左右（0.58*255≈148，2026-12-12
        // 第 7 项主题色加强），保证白字对比度。
        assertTrue(channel(top, 16) in 135..165)
        assertTrue(channel(bottom, 16) < channel(top, 16) * 3 / 5)
        assertEquals(0xFF, channel(top, 24))
    }

    @Test
    fun blackWhiteGreyAndGrayscaleArtworkFollowDisplayMode() {
        val samples = listOf(
            intArrayOf(0xFF000000.toInt()),
            intArrayOf(0xFFFFFFFF.toInt()),
            intArrayOf(0xFF808080.toInt()),
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()),
        )
        for (pixels in samples) {
            val artwork = coverColorsFromPixels(pixels)
            val dark = coverColorsForDisplay(artwork, lightMode = false)
            val light = coverColorsForDisplay(artwork, lightMode = true)
            assertEquals(Color(0xFF353535), dark.top)
            assertEquals(Color(0xFF242424), dark.bottom)
            assertEquals(Color(0xFFF0F0F0), light.top)
            assertEquals(Color(0xFFDDDDDD), light.bottom)
            assertTrue(detailCoverThemeFor(light, lightMode = true).title.relativeLuminance() < 0.05)
            assertTrue(detailCoverThemeFor(dark, lightMode = false).title.relativeLuminance() > 0.3)
        }
    }

    @Test
    fun modeMappingDoesNotChangeChromaticOrMissingArtwork() {
        val vivid = coverColorsFromPixels(intArrayOf(0xFFFF0000.toInt()))
        val missing = coverColorsFromPixels(IntArray(0))
        assertEquals(vivid, coverColorsForDisplay(vivid, lightMode = true))
        assertEquals(CoverColorsFallback, missing)
        assertEquals(missing, coverColorsForDisplay(missing, lightMode = true))
    }

    @Test
    fun emptyPixelsFallBack() {
        val (top, bottom) = coverGradientFromPixels(IntArray(0))
        assertEquals(argb(0xFF, 0x5A, 0x2A, 0x12), top)
        assertEquals(argb(0xFF, 0x2E, 0x1A, 0x0C), bottom)
    }

    @Test
    fun vividCoverIsClampedNotBlownOut() {
        // 纯红封面：最亮通道压到 0.58，不会满格刺眼。
        val pixels = IntArray(64) { argb(0xFF, 0xFF, 0x00, 0x00) }
        val (top, bottom) = coverGradientFromPixels(pixels)
        assertTrue(channel(top, 16) in 135..165)
        assertEquals(0, channel(top, 8))
        assertTrue(channel(bottom, 16) < channel(top, 16))
    }

    @Test
    fun luminanceOfBlackWhiteAndMidGrey() {
        // WCAG 相对亮度：黑 0、白 1、中灰约 0.21。
        assertEquals(0.0, androidx.compose.ui.graphics.Color.Black.relativeLuminance(), 0.001)
        assertEquals(1.0, androidx.compose.ui.graphics.Color.White.relativeLuminance(), 0.001)
        val grey = androidx.compose.ui.graphics.Color(0xFF808080)
        assertTrue(grey.relativeLuminance() in 0.18..0.24)
    }

    @Test
    fun onCoverTextIsWhiteOnDarkAndDarkOnLight() {
        val dark = CoverColors(androidx.compose.ui.graphics.Color(0xFF5A2A12), androidx.compose.ui.graphics.Color(0xFF2E1A0C))
        assertEquals(androidx.compose.ui.graphics.Color.White, dark.onCoverText())
        val light = CoverColors(androidx.compose.ui.graphics.Color(0xFFE8E0D0), androidx.compose.ui.graphics.Color(0xFF8A7A60))
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1C1C1E), light.onCoverText())
    }

    @Test
    fun colorAtInterpolatesBetweenTopAndBottom() {
        // 淡出端色回归：歌词区底部约 60% 高处，端色应是 lerp(top, bottom, 0.6)，
        // 不能直接用 bottom（比真实背景深一截，就是 0.1.7 的黑条）。
        val colors = CoverColors(
            androidx.compose.ui.graphics.Color(0xFF5A2A12),
            androidx.compose.ui.graphics.Color(0xFF2E1A0C),
        )
        assertEquals(colors.top, colors.colorAt(0f))
        assertEquals(colors.bottom, colors.colorAt(1f))
        val mid = colors.colorAt(0.6f)
        assertTrue(mid.red > colors.bottom.red)
        assertTrue(mid.red < colors.top.red)
        assertTrue(mid.green > colors.bottom.green)
        assertTrue(mid.green < colors.top.green)
        // 越界按 0/1 夹取。
        assertEquals(colors.top, colors.colorAt(-0.5f))
        assertEquals(colors.bottom, colors.colorAt(1.5f))
    }

    @Test
    fun onCoverTextAtSamplesPositionNotTop() {
        // 第六轮第 3/5 项：顶部亮、越往下越暗的渐变——按顶部算是深色字，
        // 按标题实际位置（约 0.4–0.5 高度）算应是白字；旧的 onCoverText()
        // 在这种封面上会把深色字落在偏暗的中段背景上。
        val colors = CoverColors(
            androidx.compose.ui.graphics.Color(0xFFE8E0D0),
            androidx.compose.ui.graphics.Color(0xFF2E1A0C),
        )
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1C1C1E), colors.onCoverTextAt(0f))
        assertEquals(androidx.compose.ui.graphics.Color.White, colors.onCoverTextAt(0.5f))
        assertEquals(androidx.compose.ui.graphics.Color.White, colors.onCoverTextAt(0.43f))
        assertEquals(colors.onCoverTextAt(0.43f).copy(alpha = 0.7f), colors.onCoverTextDimAt(0.43f))
    }

    @Test
    fun playButtonBgKeepsCoverHue() {
        // 第六轮第 5 项：按钮不再是纯白/纯深灰二值——暗封面用浅色相底 +
        // 黑图标，亮封面用深色相底 + 白图标；两种底色都保留封面的暖色相。
        val dark = CoverColors(androidx.compose.ui.graphics.Color(0xFF5A2A12), androidx.compose.ui.graphics.Color(0xFF2E1A0C))
        val darkBg = dark.playButtonBg()
        assertTrue(darkBg.red > 0.7f) // 浅色相底
        assertTrue(darkBg.red > darkBg.green)
        assertTrue(darkBg.green > darkBg.blue)
        assertEquals(androidx.compose.ui.graphics.Color.Black, dark.playButtonIcon())
        val light = CoverColors(androidx.compose.ui.graphics.Color(0xFFE8E0D0), androidx.compose.ui.graphics.Color(0xFF8A7A60))
        val lightBg = light.playButtonBg()
        assertTrue(lightBg.red < 0.45f) // 深色相底
        assertTrue(lightBg.red > lightBg.green)
        assertTrue(lightBg.green > lightBg.blue)
        assertEquals(androidx.compose.ui.graphics.Color.White, light.playButtonIcon())
    }

    @Test
    fun miniPlayerVeilLightensOnBlackAndDeepensOnWhite() {
        // 0.1.19 第 5 项：MiniPlayer 动态底的两个极端——
        // 近黑封面（L≈0）→ 白色 α0.25（黑底上看得见）；
        // 近白封面（L≈1）→ 深灰 #2C2C2E α0.35（与白色分得开）。
        val onBlack = miniPlayerGlassVeil(
            androidx.compose.ui.graphics.Color.Black,
            androidx.compose.ui.graphics.Color.Black,
        )
        assertEquals(0.25f, onBlack.alpha, 0.001f)
        assertEquals(1f, onBlack.red, 0.001f)
        assertEquals(1f, onBlack.green, 0.001f)
        assertEquals(1f, onBlack.blue, 0.001f)
        val onWhite = miniPlayerGlassVeil(
            androidx.compose.ui.graphics.Color.White,
            androidx.compose.ui.graphics.Color.White,
        )
        assertEquals(0.35f, onWhite.alpha, 0.001f)
        assertEquals(0x2C / 255f, onWhite.red, 0.001f)
        assertEquals(0x2E / 255f, onWhite.blue, 0.001f)
        // 中间调（暖棕回退封面，L 低）→ 偏亮的一端：alpha 接近 0.25、
        // 颜色明显比深灰亮。
        val warm = miniPlayerGlassVeil(
            androidx.compose.ui.graphics.Color(0xFF5A2A12),
            androidx.compose.ui.graphics.Color(0xFF2E1A0C),
        )
        assertTrue(warm.alpha in 0.25f..0.28f)
        assertTrue(warm.red > 0.8f)
    }

    @Test
    fun detailGradientColorAtMatchesThreeStopGradient() {
        // 本轮第 10 条：三段渐变（0 top / 0.5 bottom / 1 gradientBottom）
        // 在各高度的真实色——封面下缘淡出终点取它，消除硬分割线。
        val top = androidx.compose.ui.graphics.Color(0xFF804020)
        val bottom = androidx.compose.ui.graphics.Color(0xFF202040)
        val end = androidx.compose.ui.graphics.Color.Black
        assertEquals(top, detailGradientColorAt(top, bottom, end, 0f))
        assertEquals(bottom, detailGradientColorAt(top, bottom, end, 0.5f))
        assertEquals(end, detailGradientColorAt(top, bottom, end, 1f))
        assertEquals(androidx.compose.ui.graphics.lerp(top, bottom, 2f / 3f), detailGradientColorAt(top, bottom, end, 1f / 3f))
        assertEquals(androidx.compose.ui.graphics.lerp(bottom, end, 0.5f), detailGradientColorAt(top, bottom, end, 0.75f))
    }

    @Test
    fun moreSheetVeilComesFromCoverColorsAndFollowsMode() {
        // 本轮第 9 条：更多面板底色取播放器主题色（封面渐变中点），
        // 深色模式压深、浅色模式提亮，alpha 同为全局 veil 强度 0.45。
        val top = androidx.compose.ui.graphics.Color(0xFF8A4A22)
        val bottom = androidx.compose.ui.graphics.Color(0xFF3A2010)
        val dark = moreSheetGlassVeil(top, bottom, lightMode = false)
        val light = moreSheetGlassVeil(top, bottom, lightMode = true)
        assertEquals(0.45f, dark.alpha, 0.001f)
        assertEquals(0.45f, light.alpha, 0.001f)
        // 深色版整体比渐变中点暗、浅色版整体比中点亮。
        val mid = androidx.compose.ui.graphics.lerp(top, bottom, 0.5f)
        assertTrue(dark.red < mid.red && dark.green < mid.green)
        assertTrue(light.red > mid.red && light.green > mid.green)
        // 色相仍来自封面（暖棕：red > green > blue 两版都成立）。
        assertTrue(dark.red > dark.green && dark.green > dark.blue)
        assertTrue(light.red > light.green && light.green > light.blue)
    }

    @Test
    fun settingsSheetVeilIsNullWithoutCoverColors() {
        // 本轮第 1 条：没有主题色（无当前歌曲）时返回 null，调用方
        // 回退「我的」页原底色。浅色模式与更多面板同配方；深色模式
        // 自 0124 第 2 项起走单独配方（向深灰混色，与纯黑页底拉开）。
        assertEquals(null, settingsSheetGlassVeil(null, lightMode = false))
        assertEquals(null, settingsSheetGlassVeil(null, lightMode = true))
        val colors = CoverColors(
            androidx.compose.ui.graphics.Color(0xFF8A4A22),
            androidx.compose.ui.graphics.Color(0xFF3A2010),
        )
        assertEquals(
            moreSheetGlassVeil(colors.top, colors.bottom, lightMode = true),
            settingsSheetGlassVeil(colors, lightMode = true),
        )
        val settingsDark = settingsSheetGlassVeil(colors, lightMode = false)!!
        val moreDark = moreSheetGlassVeil(colors.top, colors.bottom, lightMode = false)
        assertEquals(0.45f, settingsDark.alpha, 0.001f)
        // 深灰配方比更多面板的纯黑压法明显更亮（与页底分隔），但仍是深色。
        assertTrue(settingsDark.red > moreDark.red + 0.03f)
        assertTrue(settingsDark.green > moreDark.green + 0.03f)
        assertTrue(settingsDark.red < 0.35f && settingsDark.green < 0.35f && settingsDark.blue < 0.35f)
        // 封面色相仍在（暖棕：red > green）。
        assertTrue(settingsDark.red > settingsDark.green)
    }

    @Test
    fun totalDurationKeepsMinutesPastOneHour() {
        // 第二轮第 8 项：满 1 小时仍写“x 分 y 秒”，不用“x 小时 y 分”。
        assertEquals("72分20秒", com.tokimusic.app.ui.components.formatTotalDurationMs(4_340_000L))
        assertEquals("3分05秒", com.tokimusic.app.ui.components.formatTotalDurationMs(185_000L))
        assertEquals("0分00秒", com.tokimusic.app.ui.components.formatTotalDurationMs(0L))
    }

    @Test
    fun coverBottomFadeDarkensInDarkAndLightensInLight() {
        // 本轮（0124）第 24 项：主页块封面下半淡出色——深色压深、
        // 浅色提亮、alpha 恒 0.85，色相仍来自封面自身。
        val top = Color(0.85f, 0.45f, 0.35f)
        val bottom = Color(0.55f, 0.30f, 0.55f)
        val mid = 0.5f
        val dark = coverBottomFadeColor(top, bottom, lightMode = false)
        val light = coverBottomFadeColor(top, bottom, lightMode = true)
        assertEquals(0.85f, dark.alpha, 0.001f)
        assertEquals(0.85f, light.alpha, 0.001f)
        val midRed = (top.red + bottom.red) * mid
        assertTrue(dark.red < midRed)
        assertTrue(light.red > midRed)
        assertTrue(dark.red > dark.green) // 仍带封面色相，不是纯黑
    }

    @Test
    fun glassFallbackCompositesVeilOverBase() {
        // 本轮（0136）第 3 条：动画期间实色回退 = veil 按自身 alpha
        // 合成到底色上，结果不透明；veil 全透明 → 底色，全不透明
        // → veil 本色。
        val veil = Color(0.2f, 0.4f, 0.6f, 0.78f)
        val base = Color(0.9f, 0.8f, 0.7f, 1f)
        val out = glassFallbackColor(veil, base)
        // Compose Color 在 sRGB 下按 8-bit/通道量化（步长 1/255 ≈
        // 0.0039），断言精度放宽到 0.005。
        assertEquals(1f, out.alpha, 0.001f)
        assertEquals(0.2f * 0.78f + 0.9f * 0.22f, out.red, 0.005f)
        assertEquals(0.4f * 0.78f + 0.8f * 0.22f, out.green, 0.005f)
        assertEquals(0.6f * 0.78f + 0.7f * 0.22f, out.blue, 0.005f)
        assertEquals(base, glassFallbackColor(Color.Transparent, base))
        val opaqueVeil = Color(0.1f, 0.2f, 0.3f, 1f)
        assertEquals(opaqueVeil, glassFallbackColor(opaqueVeil, base))
        // moreSheetGlassFallback 与 moreSheetGlassVeil 的关系：等于
        // veil 合成到渐变中点色，且深色版比中点色暗、浅色版更亮。
        val top = Color(0.85f, 0.45f, 0.35f)
        val bottom = Color(0.55f, 0.30f, 0.55f)
        val mid = Color(0.70f, 0.375f, 0.45f, 1f)
        val darkFb = moreSheetGlassFallback(top, bottom, lightMode = false)
        val lightFb = moreSheetGlassFallback(top, bottom, lightMode = true)
        assertEquals(1f, darkFb.alpha, 0.001f)
        assertEquals(1f, lightFb.alpha, 0.001f)
        assertTrue(darkFb.red < mid.red)
        assertTrue(lightFb.red > mid.red)
    }

    @Test
    fun detailCoverThemeLightIsPaleDarkIsDarkAndReadable() {
        // 2026-12-11 第 1 项：封面主题色板——浅色淡系、深色暗系，
        // 容器与 on 色明暗拉开（可读），且保留封面色相（红封面 r 最大）。
        val top = Color(0.45f, 0.10f, 0.08f)
        val bottom = Color(0.20f, 0.05f, 0.04f)
        val light = detailCoverTheme(top, bottom, lightMode = true)
        val dark = detailCoverTheme(top, bottom, lightMode = false)
        assertTrue(light.container.relativeLuminance() > 0.55)
        assertTrue(light.onContainer.relativeLuminance() < 0.08)
        assertTrue(dark.container.relativeLuminance() < 0.09) // 莫奈 tone30
        assertTrue(dark.onContainer.relativeLuminance() > 0.55)
        // 强档比容器更饱和一档（浅色更深、深色更亮），层级不糊。
        assertTrue(light.containerStrong.relativeLuminance() < light.container.relativeLuminance())
        assertTrue(dark.containerStrong.relativeLuminance() > dark.container.relativeLuminance())
        // 标题压在偏暗的封面渐变上：两模式都取浅色相字，浅色更淡。
        assertTrue(light.title.relativeLuminance() > dark.title.relativeLuminance())
        assertTrue(dark.title.relativeLuminance() > 0.3)
        // 色相保留：红封面的容器仍 r>g、r>b（中和不抹色相）。
        assertTrue(light.container.red > light.container.green)
        assertTrue(dark.container.red > dark.container.blue)
    }

    @Test
    fun monetTonalPaletteKeepsHueAcrossTones() {
        // 莫奈取色：同一种子不同 tone 色相一致（蓝种子各档 b 最大），
        // tone 越高越亮（L* 单调）。
        val blue = Color(0.10f, 0.20f, 0.45f)
        val (hue, chroma) = seedHueChroma(blue)
        assertTrue(chroma > 20f)
        val t30 = lchToColor(30f, 36f, hue)
        val t90 = lchToColor(90f, 36f, hue)
        assertTrue(t30.blue > t30.red)
        assertTrue(t90.blue >= t90.red)
        assertTrue(t90.relativeLuminance() > t30.relativeLuminance())
        // 灰度种子色度归零 → 中性灰。
        val grey = detailCoverTheme(Color(0.4f, 0.4f, 0.4f), Color(0.2f, 0.2f, 0.2f), lightMode = false)
        assertTrue(kotlin.math.abs(grey.container.red - grey.container.blue) < 0.02f)
    }

    @Test
    fun detailCoverThemeForAlwaysThemesFromPageColors() {
        // 2026-12-13 批次 A 第 3 项：详情页恒有主题色——无封面 /
        // 取色回退暖棕时按页面渐变同源的暖棕生成色板，不再返回
        // null 让整页退回中性色；明度档严格按模式分系。
        val colors = CoverColors(Color(0.45f, 0.1f, 0.08f), Color(0.2f, 0.05f, 0.04f))
        val light = detailCoverThemeFor(colors, lightMode = true)
        val dark = detailCoverThemeFor(colors, lightMode = false)
        assertTrue(light.container.relativeLuminance() > dark.container.relativeLuminance())
        val fallbackLight = detailCoverThemeFor(CoverColorsFallback, lightMode = true)
        val fallbackDark = detailCoverThemeFor(CoverColorsFallback, lightMode = false)
        assertTrue(fallbackLight.container.relativeLuminance() > 0.55)
        assertTrue(fallbackDark.container.relativeLuminance() < 0.09)
        // 暖棕回退色板保留暖色相（r 最大），与页面暖棕渐变同源。
        assertTrue(fallbackDark.container.red > fallbackDark.container.blue)
    }
}
