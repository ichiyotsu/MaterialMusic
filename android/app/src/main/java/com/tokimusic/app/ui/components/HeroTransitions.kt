@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.tokimusic.app.ui.components

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.tokimusic.app.ui.theme.TokiMotion

/**
 * 本轮（0144）：网易云录屏三段核心转场的实测动画规格（单一出处）。
 *
 * 参数全部来自对用户录屏（56.4s / 1080×2340）的逐帧包围盒测量
 * （亮度阈值 + 连通域量 MOM 封面 bbox，30fps 密集抽帧 + 贝塞尔拟合，
 * 帧时间点与拟合残差见 ~/workspace/work/tokimusic-0144/NOTES.md）：
 *
 * - T1 打开（MiniPlayer → 播放器）：封面宽 50→316px 的进度曲线拟合
 *   CubicBezier(0.22, 1, 0.36, 1)、时长 560ms（RMSE 0.004）→ 取
 *   [PLAYER_ENTER_MS] = 550。
 * - T1 关闭（播放器 → MiniPlayer）：同一封面反向，拟合
 *   CubicBezier(0.25, 0.1, 0.25, 1)、310ms（RMSE 0.010）→ 取
 *   [PLAYER_EXIT_MS] = 300。打开/关闭时长不对称是实测如此，不是笔误。
 * - T2 变形（播放器大封面 ↔ 标题行迷你封面）：拟合同为 CSS ease
 *   贝塞尔、340ms（RMSE 0.008）→ 取 [COVER_MORPH_MS] = 350。
 * - T3 打开（首页歌单卡 → 详情页）：整页卡片式扩张，英雄封面宽
 *   136→360px，运动区间约 2.21→2.65s → 取 [PLAYLIST_ENTER_MS] = 450，
 *   曲线族与 T1 打开同族（easeOutQuint 形）；关闭约 54.55→54.85s →
 *   [PLAYLIST_EXIT_MS] = 300、曲线与其它关闭同族。
 *
 * 打开/关闭用不同的时长与曲线：共享元素的 [BoundsTransform] 按
 * 目标比起点大/小分流（[openingSpec]），两侧共用一个 transform 实例。
 */
object HeroMotion {
    // Phase C 第 2 步：T1（MiniPlayer ↔ 播放器）共享元素已退役——
    // 播放器改三锚点 sheet + 单封面 overlay（PlayerSheet），
    // NOW_PLAYING_COVER_KEY 与 PlayerCoverBounds 删除；下方
    // PLAYER_ENTER/EXIT_MS 与开/关曲线保留作 0144 实测记录。

    /** 首页歌单卡 ↔ 歌单详情页的共享边界键（按歌单 id 一张卡一个键）。 */
    fun playlistCoverKey(playlistId: Long): String = "playlistCover:$playlistId"

    /** 打开族曲线（T1/T3 打开）：easeOutQuint 形，冲得快、尾段缓落。 */
    val EnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 关闭/变形族曲线（T1 关闭、T2 变形、T3 关闭）：CSS ease 形，近对称。 */
    val DismissEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

    const val PLAYER_ENTER_MS = 550
    const val PLAYER_EXIT_MS = 300
    const val COVER_MORPH_MS = 350
    const val PLAYLIST_ENTER_MS = 450
    const val PLAYLIST_EXIT_MS = 300

    /** 目标比起点大 = 打开方向（BoundsTransform 分流判据，纯函数）。 */
    fun isOpening(initial: Rect, target: Rect): Boolean = target.width > initial.width

    /**
     * 按方向选规格（纯函数，单测锁定）：打开用 [enterMs] + [EnterEasing]，
     * 关闭用 [exitMs] + [DismissEasing]。
     */
    fun openingSpec(initial: Rect, target: Rect, enterMs: Int, exitMs: Int) =
        if (isOpening(initial, target)) {
            tween<Rect>(enterMs, easing = EnterEasing)
        } else {
            tween<Rect>(exitMs, easing = DismissEasing)
        }

    /**
     * T3：首页歌单卡 ↔ 歌单详情页整页边界。Phase C 第 3 步按 Cirro
     * caller 校准：矩形通道 push 350/0、pop 350/0.1（按目标比起点
     * 大/小分流），主通道 375/0 与 350/0.1 由页面层 fade/scale
     * 承担（见 TokiMusicApp hero 分支：父页缩 0.92 + fade 到 0.4
     * alpha 近似 0.6 遮罩，snapshot 交叉淡化以 fade 近似——
     * AnimatedContent 无真 scrim/snapshot 通道，不换导航框架）。
     * PLAYLIST_ENTER/EXIT_MS 常量保留作 0144 实测记录，不再驱动
     * 动画。T1 已在第 2 步 sheet 化时退役（见上）。
     */
    val PlaylistBounds = BoundsTransform { initial, target ->
        if (isOpening(initial, target)) TokiMotion.heroPush() else TokiMotion.heroPop()
    }
}

/** 矩形线性插值（T2 自研飞行覆盖层用，纯函数，单测锁定）。 */
fun lerpRect(a: Rect, b: Rect, fraction: Float): Rect = Rect(
    left = a.left + (b.left - a.left) * fraction,
    top = a.top + (b.top - a.top) * fraction,
    right = a.right + (b.right - a.right) * fraction,
    bottom = a.bottom + (b.bottom - a.bottom) * fraction,
)

/** 把以窗口/根坐标量到的矩形平移到以 [origin] 为原点的局部坐标（纯函数）。 */
fun Rect.relativeTo(origin: Offset): Rect =
    Rect(left - origin.x, top - origin.y, right - origin.x, bottom - origin.y)
