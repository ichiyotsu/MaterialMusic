package com.tokimusic.app.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.player.PlayerState
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.theme.DETAIL_CHROME_SHADOW_AMBIENT
import com.tokimusic.app.ui.theme.DETAIL_CHROME_SHADOW_DP
import com.tokimusic.app.ui.theme.DETAIL_CHROME_SHADOW_SPOT
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.DetailCoverTheme
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.playerSheetScrubTarget
import com.tokimusic.app.ui.theme.coverTrajectoryRect
import com.tokimusic.app.ui.theme.easeOutCubic
import com.tokimusic.app.ui.theme.miniContentAlpha
import com.tokimusic.app.ui.theme.playerBackdropAlpha
import com.tokimusic.app.ui.theme.playerDragProgress
import com.tokimusic.app.ui.theme.expandedPlayerStaysOpen
import com.tokimusic.app.ui.theme.playerContentAlpha
import com.tokimusic.app.ui.theme.smoothstep
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 手势 settle 时待注入的初速度（普通 holder，写它不触发重组）。 */
private class PendingVelocity {
    var value: Float? = null
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Phase C 第 2 步：手机形态播放器三锚点 sheet 表面（机制借 MeiloX
 * 逆向报告第 2 节、时钟与窗口经 Cirro 校准，全部自研实现）。
 *
 * 架构：播放器不再是 AnimatedContent 的一页，而是根层覆盖层——
 * 底层页保持组合，sheet 容器 bounds 在 collapsed（MiniPlayer 矩形：
 * 左右 16dp、高 70dp、胶囊圆角）与 expanded（全屏、圆角 0）之间
 * 逐边 lerp；[progress] ∈ [0,1] 是唯一时钟，[expanded] 是目标态
 * （现有所有置位点语义不变），程序化开/关走 Cirro 双 spring
 * （playerOpen 325/-0.1 过阻尼、playerClose 350/0 临界），拖拽
 * scrub 直接写 progress、松手 cirroSnapTarget 吸附并注入手指速度。
 *
 * 单封面 overlay：全程一张封面（同一 picUrl），轨迹
 * coverTrajectoryRect 分量异曲线，逻辑尺寸固定展开态、graphicsLayer
 * scale+translation，圆角除以 visualScale 反变形，阴影随 p 长出。
 * 端点解析计算 + 量测缓存校正：mini 端点按 collapsed 矩形已知
 * inset（左 29dp = 16+9+4、上 9dp = Row 上 padding 6 + (56-50)/2
 * 居中、50dp）；player 端点按展开布局解析（大封面宽 = 屏宽-48、
 * 左 24、上 = 28+8+(封面区高-封面宽)/2，封面区高 = 屏高-28-8-
 * 控制簇高-导航 inset），控制簇高与大封面边长由 PlayerScreen
 * 量测回报缓存（首帧估算、组合后即校正）；歌词/队列态终点是控制
 * 簇标题行 48dp 迷你封面（左 24、圆角 12），沉浸歌词无封面、
 * overlay 末段淡出。真实大封面在 p<0.999 隐形、p=1 显示，overlay
 * 反之，同图同位切换。
 *
 * 内容双层：Mini 内容 alpha = miniContentAlpha（Cirro 0-0.3
 * smoothstep 快退，锚容器左上不拉伸）；Player 内容 alpha =
 * playerContentAlpha（MeiloX 0.3-0.9），按展开态全尺寸布局、
 * scale = 容器宽/屏宽、origin 顶部中心缩进容器。歌名不独立飞行。
 * PlayerScreen 只在 p>0 或展开目标态组合（collapsed 不常驻，视图
 * 状态靠 rememberSaveable 恢复）；p<0.9 时其指针输入被拦截层
 * 吞掉，collapsed 只接 MiniPlayer 手势。
 *
 * 背景交接：collapsed 玻璃层（根层算好的 miniPlayerGlass）alpha
 * 随 playerBgAlpha（Cirro 0-0.7）退、封面取色渐变层同窗口进；
 * sheet 在 hazeSource 子树外（根层、内容与 BottomChrome 之上、
 * MiniPlayerPro/设置覆盖之下），玻璃采样底层页合法，展开后渐变
 * 全不透明盖住玻璃不染色。底层页 scale 1-0.08p + scrim 0.6p 在
 * TokiMusicApp 侧同 progress 驱动。
 *
 * 手势：collapsed 上拉和 expanded 封面区下拉都直接拖同一时钟。
 * 使用每次事件的相对位移避免容器移动时回跳；最后一次拖动先落到
 * progress 再从该点吸附，取消恢复原锚点。减少动态效果时不接拖动。
 */
@Composable
fun PlayerSheet(
    vm: AppViewModel,
    playerState: PlayerState,
    coverColors: CoverColors,
    miniPlayerGlass: Modifier,
    miniTheme: DetailCoverTheme?,
    // 2026-12-13 批次 A 第 4 项：详情页内 collapsed MiniPlayer
    // 极淡阴影边缘（一点点）；展开过程随 progress 交接给原
    // 12dp sheet 阴影。
    detailShadow: Boolean = false,
    hazeState: HazeState,
    expanded: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    artworkOrigin: Rect? = null,
    navVisible: Boolean,
    navHeightDp: Float,
    onExpandedChange: (Boolean) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
    onShowMore: () -> Unit,
    openLyricsFromMore: Boolean = false,
    onLyricsFromMoreHandled: () -> Unit = {},
    queueStage: PlayerQueueStage = PlayerQueueStage.Closed,
    onQueueStageChange: (PlayerQueueStage) -> Unit = {},
    onProTrigger: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val reduceMotion by rememberUpdatedState(LocalReduceMotion.current)
    val density = LocalDensity.current
    val statusInsetPx = WindowInsets.statusBars.getTop(density)
    val statusInset = with(density) { statusInsetPx.toDp() }
    val lightMode = !LocalDarkTheme.current
    val pendingVelocity = remember { PendingVelocity() }
    val scrubSuppressUntilMs = remember { longArrayOf(0L) }
    // 锚点可保存：进程重建后 playerView（rememberSaveable）若是
    // 歌词态，首帧轨迹终点就该是迷你封面，不先飞大封面再改道。
    var coverAnchorName by rememberSaveable { mutableStateOf(PlayerCoverAnchor.Big.name) }
    val coverAnchor = PlayerCoverAnchor.valueOf(coverAnchorName)
    var clusterHeightPx by remember { mutableIntStateOf(0) }
    var bigCoverSizePx by remember { mutableIntStateOf(0) }
    val pressInteraction = remember { MutableInteractionSource() }
    val pressed by pressInteraction.collectIsPressedAsState()
    val pressScaleAnim by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 1.03f else 1f,
        animationSpec = if (pressed) TokiMotion.press() else TokiMotion.pressReboundRelease(),
        label = "sheetPressScale",
    )
    val highlightAnim by animateFloatAsState(
        targetValue = if (pressed) TokiMotion.PRESS_HIGHLIGHT_ALPHA else 0f,
        animationSpec = if (pressed) TokiMotion.highlightIn() else TokiMotion.highlightOut(),
        label = "sheetPressHighlight",
    )
    val pauseScaleAnim by animateFloatAsState(
        targetValue = if (playerState.isPlaying || reduceMotion) 1f else 0.95f,
        animationSpec = TokiMotion.coverPause(),
        label = "sheetCoverPauseScale",
    )
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)

    // 程序化开/关：expanded 是目标态，progress 以 Cirro 双 spring
    // 追赶；手势 release 已备好初速度时注入（中断保留速度）。
    LaunchedEffect(expanded, reduceMotion) {
        val target = if (expanded) 1f else 0f
        if (reduceMotion) {
            pendingVelocity.value = null
            progress.snapTo(target)
            return@LaunchedEffect
        }
        if (progress.value == target && !progress.isRunning) return@LaunchedEffect
        val spec = if (expanded) TokiMotion.playerOpen<Float>() else TokiMotion.playerClose<Float>()
        val velocity = pendingVelocity.value
        pendingVelocity.value = null
        if (velocity != null) {
            progress.animateTo(target, spec, initialVelocity = velocity)
        } else {
            progress.animateTo(target, spec)
        }
    }

    val song = playerState.current
    // 首首歌出现时 Mini 入场（上滑+淡入，与 BottomChrome 占位的
    // 滑入同行）；切歌不重播，展开态出现不播（直接全屏）。
    val hasSong = song != null
    val enterAnim = remember(hasSong) {
        Animatable(if (expanded || !hasSong) 1f else 0f)
    }
    LaunchedEffect(hasSong, reduceMotion) {
        if (hasSong && enterAnim.value < 1f) {
            if (reduceMotion) enterAnim.snapTo(1f)
            else enterAnim.animateTo(1f, TokiMotion.standard())
        }
    }
    if (song == null) {
        // 无当前歌曲时展开目标态仍给 PlayerScreen 的空态页（与旧
        // 页面形态一致）；collapsed 无 MiniPlayer、不画任何东西。
        if (expanded) {
            Box(Modifier.fillMaxSize().background(coverColors.toBrush())) {
                PlayerScreen(
                    vm,
                    onBack = { onExpandedChange(false) },
                    hazeState = hazeState,
                    coverColors = coverColors,
                    onOpenArtist = onOpenArtist,
                    onOpenQqArtist = onOpenQqArtist,
                    onShowMore = onShowMore,
                    openLyricsFromMore = openLyricsFromMore,
                    onLyricsFromMoreHandled = onLyricsFromMoreHandled,
                    queueStage = queueStage,
                    onQueueStageChange = onQueueStageChange,
                )
            }
        }
        return
    }

    val sheetActive by remember { derivedStateOf { progress.value > 0.001f } }
    val miniComposed by remember { derivedStateOf { progress.value < 0.5f } }
    val playerInteractive by remember { derivedStateOf { progress.value >= 0.9f } }
    val overlayActive by remember { derivedStateOf { progress.value < 0.999f } }
    val glassComposed by remember { derivedStateOf { progress.value < 0.99f } }

    val navInsetDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp().value }
    // collapsed 底边距：一级页在 nav 上方（导航 inset + 底 padding
    // 8 + nav 高 + 间隔 8），二级页贴底（导航 inset + 16，与右
    // 边距等距）。nav 显隐切换时 spring 过渡，与 BottomChrome 的
    // nav 收缩动画同行，Mini 平滑滑到新锚点。
    val collapsedBottomTargetDp =
        if (navVisible) navInsetDp + 8f + navHeightDp + 8f else navInsetDp + 16f
    val collapsedBottomDp by animateDpAsState(
        targetValue = collapsedBottomTargetDp.dp,
        animationSpec = TokiMotion.standard(),
        label = "sheetCollapsedBottom",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val dpPx = density.density
        val collapsedLeftPx = 16f * dpPx
        val collapsedRightPx = widthPx - 16f * dpPx
        val collapsedBottomPosPx = heightPx - collapsedBottomDp.value * dpPx
        val collapsedTopPx = collapsedBottomPosPx - 70f * dpPx
        val collapsedWidthPx = collapsedRightPx - collapsedLeftPx
        val travelPx = collapsedTopPx.coerceAtLeast(1f)

        // 转场期间的底层指针拦截：p>0 时盖满全屏吞掉底层页点按
        // （sheet 容器在其上、命中优先）；collapsed 不存在。
        if (sheetActive) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                },
            )
        }

        val gestureModifier = Modifier.pointerInput(expanded, widthPx, heightPx, collapsedBottomDp.value, coverAnchor, queueStage, reduceMotion) {
            if (reduceMotion) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val down = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.changedToDown() } ?: continue
                    val startP = progress.value.coerceIn(0f, 1f)
                    val fromExpanded = startP >= 0.999f
                    val canPull = !fromExpanded || (!queueStage.isOpen &&
                        coverAnchor == PlayerCoverAnchor.Big && down.position.y < heightPx * 0.4f)
                    var dx = 0f
                    var dy = 0f
                    var releaseP = startP
                    var tracking = false
                    var blocked = !canPull
                    var canceled = false
                    var scrubbing: Job? = null
                    val velocity = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            canceled = true
                            break
                        }
                        // Both positions are expressed in the same current coordinates.
                        // Absolute positions drift when the sheet itself is under the pointer.
                        dx += change.position.x - change.previousPosition.x
                        dy += change.position.y - change.previousPosition.y
                        velocity.addPosition(change.uptimeMillis, androidx.compose.ui.geometry.Offset(dx, dy) + down.position)
                        if (!change.pressed) {
                            canceled = !change.changedToUpIgnoreConsumed()
                            if (tracking) change.consume()
                            break
                        }
                        if (!tracking && !blocked) {
                            val slop = viewConfiguration.touchSlop
                            if (abs(dx) > slop && abs(dx) >= abs(dy)) blocked = true
                            else if (abs(dy) > slop && abs(dy) > abs(dx)) {
                                if ((!expanded && startP <= 0.001f && dy > 0f) || (fromExpanded && dy < 0f)) {
                                    blocked = true
                                } else {
                                    tracking = true
                                    scrubSuppressUntilMs[0] = System.currentTimeMillis() + 600L
                                }
                            }
                        }
                        if (tracking) {
                            change.consume()
                            releaseP = playerDragProgress(startP, dy, travelPx)
                            val sample = releaseP
                            scrubbing?.cancel()
                            scrubbing = scope.launch { progress.snapTo(sample) }
                        }
                    }
                    if (!tracking) continue
                    val v = if (canceled) 0f else (-velocity.calculateVelocity().y / travelPx).coerceIn(-4f, 4f)
                    val targetExpanded = if (fromExpanded && !canceled) {
                        // Top-of-player short pulls return; a deliberate pull or fling closes.
                        expandedPlayerStaysOpen(dy / dpPx, -v * travelPx / dpPx)
                    } else playerSheetScrubTarget(expanded, canceled, releaseP, v)
                    val pending = scrubbing
                    val releasePoint = releaseP
                    scope.launch {
                        pending?.cancelAndJoin()
                        // Commit the last sampled point before starting the settle.
                        progress.snapTo(releasePoint)
                        if (targetExpanded == expanded) {
                            progress.animateTo(
                                if (targetExpanded) 1f else 0f,
                                if (targetExpanded) TokiMotion.playerOpen() else TokiMotion.playerClose(),
                                initialVelocity = v,
                            )
                        } else {
                            pendingVelocity.value = v
                            currentOnExpandedChange(targetExpanded)
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .layout { measurable, _ ->
                    val p = progress.value.coerceIn(0f, 1f)
                    val left = lerpF(collapsedLeftPx, 0f, p)
                    val top = lerpF(collapsedTopPx, 0f, p)
                    val right = lerpF(collapsedRightPx, widthPx, p)
                    val bottom = lerpF(collapsedBottomPosPx, heightPx, p)
                    val w = (right - left).roundToInt().coerceAtLeast(0)
                    val h = (bottom - top).roundToInt().coerceAtLeast(0)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(left.roundToInt(), top.roundToInt()) }
                }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    translationY = (1f - enterAnim.value) * 70f * dpPx
                    alpha = enterAnim.value
                    // 按压膨胀冻结淡出：转场开始几何从被按形状接续。
                    val pressFactor = 1f + (pressScaleAnim - 1f) * (1f - p)
                    scaleX = pressFactor
                    scaleY = pressFactor
                    shape = RoundedCornerShape(lerpF(35f, 0f, p).dp)
                    clip = true
                    // Match the tablet/detail header halo while collapsed; preserve the
                    // existing stronger full-screen sheet shadow through the transition.
                    shadowElevation = maxOf(
                        (if (detailShadow) DETAIL_CHROME_SHADOW_DP else if (lightMode) 2f else 0f) *
                            dpPx * (1f - p),
                        12f * dpPx * p,
                    )
                    if (detailShadow) {
                        spotShadowColor = androidx.compose.ui.graphics.Color.Black.copy(
                            alpha = lerpF(DETAIL_CHROME_SHADOW_SPOT, 1f, p),
                        )
                        ambientShadowColor = androidx.compose.ui.graphics.Color.Black.copy(
                            alpha = lerpF(DETAIL_CHROME_SHADOW_AMBIENT, 1f, p),
                        )
                    }
                }
                .then(gestureModifier),
        ) {
            // collapsed 玻璃层（Haze 交接的下层）。
            if (glassComposed) {
                Box(
                    Modifier.matchParentSize()
                        .graphicsLayer { alpha = 1f - playerBackdropAlpha(progress.value) }
                        .then(miniPlayerGlass),
                )
            }
            // expanded 封面取色渐变层（0-0.7 窗口进，展开后全不透明）。
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer { alpha = playerBackdropAlpha(progress.value) }
                    .background(coverColors.toBrush()),
            )
            // Mini 内容层（锚容器左上，0-0.3 快退；p≥0.5 不组合）。
            if (miniComposed) {
                Box(
                    Modifier.matchParentSize()
                        .graphicsLayer { alpha = miniContentAlpha(progress.value) },
                ) {
                    MiniPlayer(
                        playerState, vm,
                        onOpen = {
                            if (System.currentTimeMillis() > scrubSuppressUntilMs[0]) {
                                onExpandedChange(true)
                            }
                        },
                        coverColors = coverColors,
                        onProTrigger = onProTrigger,
                        theme = miniTheme,
                        sheetContent = true,
                        // 2026-12-12 第 2a 项：收起静止态（p≈0）MiniPlayer
                        // 自绘封面（Pad 同款已证路径），转场开始后才交给
                        // overlay——封面不再单点依赖 overlay 在 70dp
                        // 裁剪容器里缩放绘制（真机仍无封面的根源）。
                        coverHidden = false,
                        coverAlpha = {
                            1f - smoothstep(progress.value.coerceIn(0f, 1f) / 0.08f)
                        },
                        pressInteraction = pressInteraction,
                    )
                }
            }
            // Player 内容层（展开态全尺寸布局，scale 缩进容器；
            // p<0.9 指针拦截，防转场中误触控制/歌词）。
            if (expanded || sheetActive) {
                Box(
                    Modifier
                        .offset {
                            val p = progress.value.coerceIn(0f, 1f)
                            val containerWidth = lerpF(collapsedWidthPx, widthPx, p)
                            IntOffset(((containerWidth - widthPx) / 2f).roundToInt(), 0)
                        }
                        .requiredSize(screenWidth, screenHeight)
                        .graphicsLayer {
                            val p = progress.value.coerceIn(0f, 1f)
                            val scale = lerpF(collapsedWidthPx, widthPx, p) / widthPx
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            alpha = playerContentAlpha(p)
                        }
                        .then(
                            if (playerInteractive) {
                                Modifier
                            } else {
                                Modifier.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Initial)
                                                .changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            },
                        ),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        PlayerScreen(
                            vm,
                            onBack = { onExpandedChange(false) },
                            hazeState = hazeState,
                            coverColors = coverColors,
                            onOpenArtist = onOpenArtist,
                            onOpenQqArtist = onOpenQqArtist,
                            onShowMore = onShowMore,
                            openLyricsFromMore = openLyricsFromMore,
                            onLyricsFromMoreHandled = onLyricsFromMoreHandled,
                            queueStage = queueStage,
                            onQueueStageChange = onQueueStageChange,
                            coverOverlayActive = overlayActive && !(vm.store.playerCoverLayout == 1 && coverAnchor == PlayerCoverAnchor.Big) && !(vm.store.playerLyricsLayout == 1 && coverAnchor == PlayerCoverAnchor.Hidden),
                            sheetMode = true,
                            statusBarTopInset = statusInset,
                            onCoverAnchor = { if (it != coverAnchor) coverAnchorName = it.name },
                            onControlClusterHeightPx = {
                                // 第 14 项：歌词页布局无控制簇，高度
                                // 回报在该态冻结（同沉浸口径），回封面
                                // 时 Big 终点不跳。
                                if (coverAnchor != PlayerCoverAnchor.Hidden &&
                                    coverAnchor != PlayerCoverAnchor.LyricsTop &&
                                    it > 0 && it != clusterHeightPx
                                ) {
                                    clusterHeightPx = it
                                }
                            },
                            onBigCoverSizePx = {
                                if (it > 0 && it != bigCoverSizePx) bigCoverSizePx = it
                            },
                        )
                    }
                }
            }
            // 按压高光（随 progress 淡出）。
            if (highlightAnim > 0.001f) {
                Box(
                    Modifier.matchParentSize()
                        .graphicsLayer {
                            alpha = highlightAnim *
                                (1f - easeOutCubic(progress.value.coerceIn(0f, 1f) / 0.99f))
                        }
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White, Color.Transparent),
                            ),
                        ),
                )
            }
        }
            // 单封面 overlay（最上层，不接指针——点按穿透到内容层）。
            val clusterPx = if (clusterHeightPx > 0) clusterHeightPx.toFloat() else 320f * dpPx
            val navInsetPx = navInsetDp * dpPx
            val targetRect: Rect
            val targetCornerDp: Float
            when (coverAnchor) {
                PlayerCoverAnchor.Big -> {
                    val size = if (bigCoverSizePx > 0) {
                        bigCoverSizePx.toFloat()
                    } else {
                        widthPx - 48f * dpPx
                    }
                    val coverAreaHeight = heightPx - statusInsetPx - 8f * dpPx - clusterPx - navInsetPx
                    val top = statusInsetPx + 8f * dpPx + (coverAreaHeight - size) / 2f
                    val left = (widthPx - size) / 2f
                    targetRect = Rect(left, top, left + size, top + size)
                    targetCornerDp = 20f
                }
                PlayerCoverAnchor.LyricsTop -> {
                    // 第 14 项歌词页顶部行小封面：56dp、左 24、
                    // 上 = sheet 顶部内边距 28 + 布局 top 8 +
                    // 顶部行 vertical padding 8 = 44dp。
                    val size = 56f * dpPx
                    val left = 24f * dpPx
                    val top = statusInsetPx + with(density) { playerPanelGap.toPx() }
                    targetRect = Rect(left, top, left + size, top + size)
                    targetCornerDp = 12f
                }
                PlayerCoverAnchor.Mini, PlayerCoverAnchor.Hidden -> {
                    val size = 48f * dpPx
                    val left = 24f * dpPx
                    val top = heightPx - navInsetPx - clusterPx + 8f * dpPx
                    targetRect = Rect(left, top, left + size, top + size)
                    targetCornerDp = 12f
                }
            }
            val miniRect = artworkOrigin ?: Rect(
                29f * dpPx,
                collapsedTopPx + 9f * dpPx,
                29f * dpPx + 50f * dpPx,
                collapsedTopPx + 59f * dpPx,
            )
            // The flight lives above the sheet: its image is measured once at a
            // stable size, then moved/scaled during placement. Keep constraint-
            // based cropping for the potentially rectangular Home origin.
            if (sheetActive && overlayActive && !(vm.store.playerCoverLayout == 1 && coverAnchor == PlayerCoverAnchor.Big) && !(vm.store.playerLyricsLayout == 1 && coverAnchor == PlayerCoverAnchor.Hidden)) Box(
                Modifier.fillMaxSize()
                    .layout { measurable, _ ->
                        val imageSize = maxOf(
                            miniRect.width, miniRect.height, targetRect.width, targetRect.height,
                        ).roundToInt().coerceAtLeast(1)
                        val stableImage = artworkOrigin == null
                        val homeRect = if (stableImage) null else
                            coverTrajectoryRect(miniRect, targetRect, progress.value)
                        val measuredWidth = homeRect?.width?.roundToInt()?.coerceAtLeast(1) ?: imageSize
                        val measuredHeight = homeRect?.height?.roundToInt()?.coerceAtLeast(1) ?: imageSize
                        val placeable = measurable.measure(Constraints.fixed(measuredWidth, measuredHeight))
                        layout(widthPx.roundToInt(), heightPx.roundToInt()) {
                            val p = progress.value.coerceIn(0f, 1f)
                            val rect = homeRect ?: coverTrajectoryRect(miniRect, targetRect, p)
                            val sx = if (stableImage) rect.width.coerceAtLeast(1f) / measuredWidth else 1f
                            val sy = if (stableImage) rect.height.coerceAtLeast(1f) / measuredHeight else 1f
                            val cornerScale = minOf(sx, sy)
                            placeable.placeWithLayer(rect.left.roundToInt(), rect.top.roundToInt()) {
                                val pauseFactor = lerpF(1f, pauseScaleAnim, p)
                                translationX = rect.width * (1f - pauseFactor) / 2f
                                translationY = rect.height * (1f - pauseFactor) / 2f
                                scaleX = sx * pauseFactor
                                scaleY = sy * pauseFactor
                                transformOrigin = TransformOrigin(0f, 0f)
                                shape = RoundedCornerShape(
                                    (lerpF(if (artworkOrigin == null) 14f else 26f, targetCornerDp, p) /
                                        cornerScale).dp,
                                )
                                clip = true
                                shadowElevation = 24f * dpPx * p / cornerScale
                                alpha = when {
                                    p >= 0.999f -> 0f
                                    coverAnchor == PlayerCoverAnchor.Hidden ->
                                        smoothstep(p / 0.08f) *
                                            (1f - smoothstep((p - 0.7f) / 0.3f))
                                    else -> smoothstep(p / 0.08f)
                                }
                            }
                        }
                    }
                    .background(Color.Black.copy(alpha = 0.3f)),
            ) {
                AsyncImage(
                    song.picUrl,
                    null,
                    Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            }
    }
}
