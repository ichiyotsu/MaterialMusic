package com.tokimusic.app.ui.theme

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

/**
 * Phase C 第 1 步 Motion 纯函数单测：轨迹分量异曲线、alpha 窗口、
 * Cirro scrub 吸附阈值、swipe-back 投影阈值、lens flex clamp、橡皮筋
 * 单调。数值口径见 Motion.kt 头注（Glasmio/MeiloX 机制借鉴）。
 */
class MotionTest {

    private val eps = 1e-4f

    @Test
    fun cirroStiffnessFollowsDurationFormula() {
        // stiffness = (2π/(durationMs/1000))²；主力 300ms ≈ 438.6。
        assertEquals(438.6f, TokiMotion.cirroStiffness(300), 0.5f)
        assertEquals(631.7f, TokiMotion.cirroStiffness(250), 0.5f)
        assertEquals(246.7f, TokiMotion.cirroStiffness(400), 0.5f)
        // duration 越小越硬（跟手 80ms 远硬于主力 300ms）。
        assertTrue(TokiMotion.cirroStiffness(80) > TokiMotion.cirroStiffness(300))
    }

    @Test
    fun cirroDampingFromBounce() {
        // bounce ≥ 0：damping = 1 − bounce（主力 0.1 → 0.9）。
        assertEquals(0.9f, TokiMotion.cirroDamping(0.1f), eps)
        assertEquals(0.85f, TokiMotion.cirroDamping(0.15f), eps)
        assertEquals(1f, TokiMotion.cirroDamping(0f), eps)
        // bounce < 0：damping = 1/(1+bounce)（-0.1 → 1.111 过阻尼）。
        assertEquals(1.111f, TokiMotion.cirroDamping(-0.1f), 0.001f)
        // clamp：bounce 上限 1、下限 -0.99999，不除零。
        assertEquals(0f, TokiMotion.cirroDamping(2f), eps)
        assertTrue(TokiMotion.cirroDamping(-5f) > 1000f)
    }

    @Test
    fun easingEndpointsAndClamp() {
        assertEquals(0f, easeOutCubic(0f), eps)
        assertEquals(1f, easeOutCubic(1f), eps)
        assertEquals(0f, easeInCubic(0f), eps)
        assertEquals(1f, easeInCubic(1f), eps)
        // 越界 clamp，不外推。
        assertEquals(0f, easeOutCubic(-0.5f), eps)
        assertEquals(1f, easeInCubic(1.5f), eps)
        // 中点：easeOut 先快（0.875），easeIn 先慢（0.125）。
        assertEquals(0.875f, easeOutCubic(0.5f), eps)
        assertEquals(0.125f, easeInCubic(0.5f), eps)
    }

    @Test
    fun coverTrajectoryEndpoints() {
        val source = Rect(10f, 800f, 60f, 850f)
        val target = Rect(26f, 120f, 386f, 480f)
        val at0 = coverTrajectoryRect(source, target, 0f)
        val at1 = coverTrajectoryRect(source, target, 1f)
        assertEquals(source.left, at0.left, eps)
        assertEquals(source.top, at0.top, eps)
        assertEquals(source.right, at0.right, eps)
        assertEquals(source.bottom, at0.bottom, eps)
        assertEquals(target.left, at1.left, eps)
        assertEquals(target.top, at1.top, eps)
        assertEquals(target.right, at1.right, eps)
        assertEquals(target.bottom, at1.bottom, eps)
    }

    @Test
    fun coverTrajectoryMidpointUsesDifferentCurvesPerComponent() {
        // source 中心 (0,0) 尺寸 100×100；target 中心 (200,200) 尺寸 300×300。
        val source = Rect(-50f, -50f, 50f, 50f)
        val target = Rect(50f, 50f, 350f, 350f)
        val mid = coverTrajectoryRect(source, target, 0.5f)
        // 中心 X：easeOutCubic(0.5)=0.875 → 175（横向先到位，过半程）。
        assertEquals(175f, mid.center.x, eps)
        // 中心 Y：mix(easeInCubic(0.5)=0.125, 0.5, 0.4)=0.275 → 55（纵向滞后）。
        assertEquals(55f, mid.center.y, eps)
        // 宽高线性：中点 200。
        assertEquals(200f, mid.width, eps)
        assertEquals(200f, mid.height, eps)
        // 异曲线本质：X 进度 > 线性 > Y 进度。
        assertTrue(mid.center.x / 200f > 0.5f)
        assertTrue(mid.center.y / 200f < 0.5f)
    }

    @Test
    fun contentAlphaWindows() {
        // mini 内容（Cirro 校准）：0–0.3 smoothstep 快退，中点 p=0.15 为 0.5。
        assertEquals(1f, miniContentAlpha(0f), eps)
        assertEquals(0.5f, miniContentAlpha(0.15f), eps)
        assertEquals(0f, miniContentAlpha(0.3f), eps)
        assertEquals(0f, miniContentAlpha(1f), eps)
        // player 内容（MeiloX 窗口保留）：0.3 前恒 0，0.9 到齐。
        assertEquals(0f, playerContentAlpha(0f), eps)
        assertEquals(0f, playerContentAlpha(0.3f), eps)
        assertEquals(1f, playerContentAlpha(0.9f), eps)
        assertEquals(1f, playerContentAlpha(1f), eps)
        // 中点 p=0.6：easeInCubic(0.5) = 0.125。
        assertEquals(0.125f, playerContentAlpha(0.6f), eps)
        // 背景（Cirro 校准）：0–0.7 smoothstep，中点 p=0.35 为 0.5、0.7 到齐。
        assertEquals(0f, playerBgAlpha(0f), eps)
        assertEquals(0.5f, playerBgAlpha(0.35f), eps)
        assertEquals(1f, playerBgAlpha(0.7f), eps)
        assertEquals(1f, playerBgAlpha(1f), eps)
        // 并集衔接：p=0.3 时 mini 已退完、player 刚起步，封面 overlay 衔接。
        assertEquals(0f, miniContentAlpha(0.3f), eps)
        assertEquals(0f, playerContentAlpha(0.3f), eps)
    }

    @Test
    fun smoothstepShape() {
        assertEquals(0f, smoothstep(0f), eps)
        assertEquals(0.5f, smoothstep(0.5f), eps)
        assertEquals(1f, smoothstep(1f), eps)
        // 越界 clamp；两端斜率 0（比线性在端点更平）。
        assertEquals(0f, smoothstep(-1f), eps)
        assertEquals(1f, smoothstep(2f), eps)
        assertTrue(smoothstep(0.1f) < 0.1f)
        assertTrue(smoothstep(0.9f) > 0.9f)
    }

    @Test
    fun cirroSnapFlingVelocityWins() {
        // fling ≥1.5 进度/秒展开、≤−1.5 收起，压过位置。
        assertTrue(cirroSnapTarget(0.1f, 1.5f))
        assertTrue(cirroSnapTarget(0.1f, 3f))
        assertFalse(cirroSnapTarget(0.9f, -1.5f))
        assertFalse(cirroSnapTarget(0.9f, -3f))
    }

    @Test
    fun interruptedPlayerScrubRestoresOriginalDetent() {
        assertFalse(playerSheetScrubTarget(expanded = false, canceled = true, progress = 0.9f, velocityProgress = 3f))
        assertTrue(playerSheetScrubTarget(expanded = true, canceled = true, progress = 0.1f, velocityProgress = -3f))
        assertTrue(playerSheetScrubTarget(expanded = false, canceled = false, progress = 0.9f, velocityProgress = 0f))
    }

    @Test
    fun playerDragStaysContinuousAndClamps() {
        assertEquals(.76f, playerDragProgress(1f, 120f, 500f), eps)
        assertEquals(.36f, playerDragProgress(.3f, -30f, 500f), eps)
        assertEquals(0f, playerDragProgress(1f, 1000f, 500f), eps)
    }

    @Test
    fun playerBackdropWaitsForArtworkAndDoesNotOvershoot() {
        assertEquals(0f, playerBackdropAlpha(.1f), eps)
        assertEquals(.5f, playerBackdropAlpha(.5f), eps)
        assertEquals(1f, playerBackdropAlpha(1.2f), eps)
    }

    @Test
    fun shortPlayerPullReboundsAndOpenCanReverse() {
        assertTrue(expandedPlayerStaysOpen(70f, 85f))
        assertTrue(expandedPlayerStaysOpen(140f, -420f))
        assertFalse(expandedPlayerStaysOpen(140f, 60f))
        assertFalse(expandedPlayerStaysOpen(30f, 345f))
    }

    @Test
    fun cirroSnapPositionOtherwise() {
        // 速度未达 fling 阈值看位置：p>0.5 展开，否则收起（含恰 0.5）。
        assertTrue(cirroSnapTarget(0.51f, 0f))
        assertTrue(cirroSnapTarget(0.9f, 1.49f))
        assertFalse(cirroSnapTarget(0.5f, 0f))
        assertFalse(cirroSnapTarget(0.49f, -1.49f))
        assertFalse(cirroSnapTarget(0f, 0f))
        assertTrue(cirroSnapTarget(1f, 0f))
    }

    @Test
    fun cirroSpringMapping() {
        // bounce −0.1 → damping 1/0.9≈1.111（过阻尼）；bounce 0.15 → 0.85。
        // SpringSpec 无公开读数口径，用 cirroStiffness 锁
        // duration→stiffness 一侧（325ms≈374，350ms≈322）。
        assertEquals(374f, TokiMotion.cirroStiffness(325), 1f)
        assertEquals(322f, TokiMotion.cirroStiffness(350), 1f)
        assertTrue(TokiMotion.playerOpen<Float>().toString().isNotEmpty())
        assertTrue(TokiMotion.playerClose<Float>().toString().isNotEmpty())
        assertTrue(TokiMotion.cirroSpring<Float>(400, 0.15f).toString().isNotEmpty())
    }

    @Test
    fun swipeBackThresholdCapsAtHalf() {
        // 187.5/375 = 0.5（恰达上限）；更宽屏阈值更小；窄屏封顶 0.5。
        assertEquals(0.5f, swipeBackThreshold(375f), eps)
        assertEquals(0.46875f, swipeBackThreshold(400f), eps)
        assertEquals(0.5f, swipeBackThreshold(300f), eps)
        assertEquals(0.5f, swipeBackThreshold(0f), eps)
    }

    @Test
    fun swipeBackProjection() {
        // 屏宽 400dp，阈值 0.46875。静止拖过阈值 → pop；没过 → 不 pop。
        assertTrue(swipeBackShouldPop(0.47f, 0f, 400f))
        assertFalse(swipeBackShouldPop(0.46f, 0f, 400f))
        // 投影系数 0.099：fraction 0.4 + (400/400)×0.099 = 0.499 > 阈值 → pop。
        assertTrue(swipeBackShouldPop(0.4f, 400f, 400f))
        // 反向速度把投影拉回阈值下：0.47 − 0.099 = 0.371 → 不 pop。
        assertFalse(swipeBackShouldPop(0.47f, -400f, 400f))
        // 恰在阈值上不算越过（严格大于）。
        assertFalse(swipeBackShouldPop(0.46875f, 0f, 400f))
    }

    @Test
    fun lensFlexClamps() {
        assertEquals(1f, lensFlex(0f), eps)
        // 加速横拉、减速横压，单调。
        assertTrue(lensFlex(5f) > 1f)
        assertTrue(lensFlex(-5f) < 1f)
        assertTrue(lensFlex(10f) > lensFlex(5f))
        // clamp 0.75–1.15。
        assertEquals(1.15f, lensFlex(1000f), eps)
        assertEquals(0.75f, lensFlex(-1000f), eps)
        assertEquals(1.15f, lensFlex(15f), eps)
    }

    @Test
    fun rubberBandMonotonicAndAsymptotic() {
        val d = 400f
        assertEquals(0f, rubberBand(0f, d), eps)
        // 单调递增且等距边际递减（橡皮筋越拉越硬）。
        val a = rubberBand(50f, d)
        val b = rubberBand(100f, d)
        val c = rubberBand(150f, d)
        assertTrue(a > 0f && b > a && c > b)
        assertTrue(b - a < a)
        assertTrue(c - b < b - a)
        // 渐近于 dimension，永不超过。
        assertTrue(rubberBand(100_000f, d) < d)
        assertTrue(rubberBand(100_000f, d) > 0.99f * d)
        // 符号保持、奇函数。
        assertEquals(-b, rubberBand(-100f, d), eps)
        // iOS 公式 spot check：(100×400×0.55)/(400+0.55×100) = 22000/455。
        assertEquals(22000f / 455f, b, 1e-3f)
        // dimension 非正返回 0，不除零。
        assertEquals(0f, rubberBand(100f, 0f), eps)
    }

    @Test
    fun titleHysteresisTwoBreakpoints() {
        // 未折叠：<56 不折（含中间带），≥56 折叠。
        assertFalse(titleCollapsedHysteresis(false, 0f))
        assertFalse(titleCollapsedHysteresis(false, 55.9f))
        assertTrue(titleCollapsedHysteresis(false, 56f))
        assertTrue(titleCollapsedHysteresis(false, 200f))
        // 已折叠：中间带 24–56 保持折叠，<24 才展开。
        assertTrue(titleCollapsedHysteresis(true, 55f))
        assertTrue(titleCollapsedHysteresis(true, 24f))
        assertFalse(titleCollapsedHysteresis(true, 23.9f))
        assertFalse(titleCollapsedHysteresis(true, 0f))
        // 临界来回滚不抖：折叠后退到 40 仍折叠，再进到 50 不翻转。
        var collapsed = titleCollapsedHysteresis(false, 60f)
        collapsed = titleCollapsedHysteresis(collapsed, 40f)
        assertTrue(collapsed)
        collapsed = titleCollapsedHysteresis(collapsed, 50f)
        assertTrue(collapsed)
    }

    @Test
    fun lensEdgeTargetsAndLeadingDirection() {
        // 双边缘目标：项宽 64，index 2 → 左 128、右 192。
        assertEquals(128f to 192f, lensEdgeTargets(2, 64f))
        assertEquals(0f to 64f, lensEdgeTargets(0, 64f))
        // 向右切换右边缘领先，向左左边缘领先。
        assertTrue(lensLeadingIsRight(0, 3))
        assertFalse(lensLeadingIsRight(3, 0))
        // 同项回落按拖拽速度定向（右拖右领先、左拖左领先）。
        assertTrue(lensLeadingIsRight(2, 2, dragVelocityPxPerSec = 100f))
        assertFalse(lensLeadingIsRight(2, 2, dragVelocityPxPerSec = -100f))
    }

    @Test
    fun windowAlphaStaggerWindows() {
        // 搜索内容窗 0.25–0.7：窗前 0、窗后 1、中点 0.5。
        assertEquals(0f, windowAlpha(0f, 0.25f, 0.7f), eps)
        assertEquals(0f, windowAlpha(0.25f, 0.25f, 0.7f), eps)
        assertEquals(0.5f, windowAlpha(0.475f, 0.25f, 0.7f), eps)
        assertEquals(1f, windowAlpha(0.7f, 0.25f, 0.7f), eps)
        assertEquals(1f, windowAlpha(1f, 0.25f, 0.7f), eps)
        // chips 窗 0.35–0.8 整体晚于内容窗（错峰）。
        assertTrue(windowAlpha(0.5f, 0.35f, 0.8f) < windowAlpha(0.5f, 0.25f, 0.7f))
        // 退化窗口不除零。
        assertEquals(1f, windowAlpha(0.5f, 0.5f, 0.5f), eps)
        assertEquals(0f, windowAlpha(0.4f, 0.5f, 0.5f), eps)
    }

    @Test
    fun thumbVelocityDeformClamps() {
        assertEquals(1f to 1f, thumbVelocityDeform(0f))
        // 横拉纵压、±20% 封顶。
        val (sx, sy) = thumbVelocityDeform(0.5f)
        assertEquals(1.1f, sx, eps)
        assertEquals(0.9f, sy, eps)
        assertEquals(1.2f to 0.8f, thumbVelocityDeform(10f))
        assertEquals(0.8f to 1.2f, thumbVelocityDeform(-10f))
    }

    @Test
    fun currentSongIdNeedsSameSource() {
        assertTrue(isCurrentSongId(42L, "NETEASE", 42L, "NETEASE"))
        // 同 id 不同源不算（QQ 合成 id 与网易云 id 空间不混）。
        assertFalse(isCurrentSongId(42L, "QQ", 42L, "NETEASE"))
        assertFalse(isCurrentSongId(42L, "NETEASE", 43L, "NETEASE"))
        assertFalse(isCurrentSongId(42L, "NETEASE", null, null))
    }
}
