package com.tokimusic.app.ui.player
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.scrollToIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.app.data.lyric.LyricLine
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.data.lyric.YrcParser
import com.tokimusic.app.data.lyric.hasTimedWords
import com.tokimusic.app.ui.components.TokiLongPressLabel
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.InterFamily
import com.tokimusic.app.ui.theme.TokiBlurCapability
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.components.fadingEdges
import com.tokimusic.app.ui.theme.withInterRuns
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.tokimusic.app.ui.components.TokiText

/**
 * Immersive lyrics — LEFT-ALIGNED on purpose (TokiMusic spec, unlike centred
 * karaoke apps). Drawn over the player's cover-color gradient, so every line
 * is white with distance-based alpha: the active line sits anchored about
 * 28% down the viewport, lines further away fade out. Word-by-word: sung
 * characters are solid white, unsung are dimmed. Without YRC the whole line
 * highlights at once. TokiMusic: active line 28sp Bold, translation 16sp below it.
 *
 * 第二轮：
 * - 第 15 项：逐字高亮固定开启（无开关）；动画优化——位置轮询 200ms → 50ms，
 *   且只有当前行订阅位置（derivedStateOf 算当前行 + 行级 remember），
 *   不再每 tick 重组整个列表（思路参考 Local Player / Prism 等开源歌词
 *   项目的逐行刷新做法，未直接复制 GPL 代码）。
 * - 第 16 项：歌词与翻译全部 Bold（Inter + 思源黑体）。
 * - 第 17 项：顶部底部淡入淡出 32dp → 64dp，并加 Apple 歌词式模糊——
 *   列表上下各一段与底栏同配方的渐进磨砂 + 非当前行按距离轻微模糊
 *   （RenderEffect，当前行始终清晰）。
 * - 第 12 项：文字色跟随封面取色（亮封面深字、暗封面白字）。
 */
@Composable fun LyricsView(
    lines: List<LyricLine>,
    positionProvider: () -> Long,
    modifier: Modifier = Modifier,
    showTranslation: Boolean = true,
    // 第五轮第 26 项：罗马音显示（默认关；有 romalrc 的行才显示罗马音行，
    // 无数据不显示；罗马音行不参与逐字高亮，只跟当前行的亮暗走）。
    showRomaji: Boolean = false,
    // 本轮（0124）第 17 项：歌词距离模糊开关（「更多」面板歌词设定组）。
    // 关闭时用已播放 50% / 待播放 75% 的透明度区分歌词。
    distanceBlurEnabled: Boolean = true,
    coverColors: CoverColors? = null,
    // 2026-12-13 第 14 项：歌词面板底色按深浅模式分系后，浅色
    // 系面板需深字——调用方传 override 覆盖色板 title 浅字；
    // null = 原口径（压封面渐变的浅字）。
    textColorOverride: Color? = null,
    dimColorOverride: Color? = null,
    hazeState: HazeState? = null,
    // 第三轮第 8 项：切页时首屏行 stagger 入场（只触发一次）。
    animateEntrance: Boolean = false,
    // 第三轮第 16 项：歌词字体预设（默认 InterFamily，与主题一致）。
    fontFamily: FontFamily = InterFamily,
    /**
     * 底部淡出层的不透明端色。默认取 coverColors.bottom；调用方应传入歌词区
     * 底部位置的真实背景色（coverColors.colorAt(f)），否则淡出端比身后背景
     * 深，会露出一道黑条（0.1.7 真机反馈）。
     */
    bottomFadeColor: Color? = null,
    // 第五轮第 6 项：点歌词行跳到该行开头（行级跳转）。
    onSeek: (Long) -> Unit = {},
    // 0.1.13 第 3 项（发热）：暂停时逐字轮询降频用。
    isPlaying: Boolean = true,
    // 0.1.15 第 6 项：逐字时序偏移（毫秒）——逐字高亮与播放之间的时间
    // 偏移，正值延后、负值提前，0 = 跟随原时间轴。作用在行进度与当前
    // 行判定共用的位置上（activeLineIndex + lineProgress 同源）。
    timingOffsetMs: Int = 0,
    // The main lyric sheet places follow in its footer; MiniPlayer Pro keeps its
    // standalone lower-right control.
    footer: (@Composable (resumeFollow: (() -> Unit)?) -> Unit)? = null,
    sideActions: (@Composable (resumeFollow: (() -> Unit)?) -> Unit)? = null,
    // Keep the follow mode through lyric metadata updates, but reset it for a new track.
    songKey: Any? = null,
    karaokeHighlight: Boolean = true,
    contentGestureModifier: Modifier = Modifier,
) {
    // 批次 B 第 5 项：歌词文字走封面主题色板 title（带色相浅字），
    // 明度档按应用模式分系，不再按封面亮度二值黑/白。
    val lyricTheme = coverColors?.let { detailCoverThemeFor(it, lightMode = !LocalDarkTheme.current) }
    val textColor = textColorOverride ?: lyricTheme?.title ?: Color.White
    val dimColor = dimColorOverride ?: lyricTheme?.titleDim ?: Color.White.copy(alpha = 0.7f)
    // Reserve a separate lane so neither long lyrics nor their tap targets overlap the
    // landscape actions. MiniPlayer Pro and the phone keep their exact text width.
    val lyricContentModifier = if (sideActions != null) Modifier.padding(end = 56.dp) else Modifier
    // 0.1.18 第 6 项：本页动画统一走 MD3E motionScheme（空间类 spatial、
    // 颜色/透明度类 effects）。
    if (lines.isEmpty()) {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().then(contentGestureModifier))
            TokiText(
                stringResource(R.string.lyrics_empty),
                modifier = Modifier.align(Alignment.Center).then(lyricContentModifier),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = fontFamily, color = dimColor,
            )
            if (sideActions != null) {
                Box(Modifier.align(Alignment.TopEnd)) { sideActions(null) }
            } else if (footer != null) {
                Box(Modifier.align(Alignment.BottomCenter)) { footer(null) }
            }
        }
        return
    }
    val sessionKey = songKey ?: lines
    val reduceMotion = LocalReduceMotion.current
    val currentPosition by rememberUpdatedState(positionProvider)
    // Pause polling when possible; line taps also refresh this state immediately.
    val posState = remember(sessionKey) { mutableLongStateOf(currentPosition()) }
    LaunchedEffect(sessionKey, isPlaying) {
        while (true) {
            posState.longValue = currentPosition()
            delay(if (isPlaying) 50 else 1000)
        }
    }
    val seekLine: (Long) -> Unit = { ms ->
        onSeek(ms)
        posState.longValue = ms
    }
    val enter = animateEntrance && !reduceMotion
    var entranceWindow by remember(sessionKey, enter) { mutableStateOf(enter) }
    LaunchedEffect(sessionKey, enter) {
        if (enter) {
            delay(400)
            entranceWindow = false
        }
    }
    val effPosState = remember(posState, timingOffsetMs) {
        derivedStateOf { posState.longValue + timingOffsetMs }
    }
    val active by remember(lines, effPosState) {
        derivedStateOf { YrcParser.activeLineIndex(lines, effPosState.value) }
    }
    val followIndex = active.coerceAtLeast(0)
    val listState = key(sessionKey) { rememberLazyListState() }
    var viewportH by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val anchorMinPx = with(density) { 64.dp.toPx() }.toInt()
    val anchorPx = lyricAnchorPx(viewportH, anchorMinPx)
    val fadeEdge = with(density) { lyricFadeEdgePx(viewportH, 36.dp.toPx()).toDp() }

    var userBrowsing by remember(sessionKey) { mutableStateOf(false) }
    val scope = key(sessionKey) { rememberCoroutineScope() }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged, sessionKey) {
        if (isDragged) userBrowsing = true
    }
    val browseScroll = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f && source == NestedScrollSource.UserInput) userBrowsing = true
                // Observe touch/wheel input; leave actual scrolling and overscroll native.
                return Offset.Zero
            }
        }
    }
    val secondaryReflow = remember(listState) { LyricSecondaryLayout(showTranslation, showRomaji) }
    SideEffect {
        // Capture the previous measured offsets before requesting the remeasure, not an
        // estimate based on vanished translation heights. Keep the visible original line.
        if (!isDragged && secondaryReflow.update(showTranslation, showRomaji)) {
            val layout = listState.layoutInfo
            pinnedLyricAfterReflow(
                offsets = layout.visibleItemsInfo.map { LyricRowOffset(it.index, it.offset) },
                active = followIndex,
                anchorOffset = lyricItemOffsetAtAnchor(anchorPx, layout.viewportStartOffset),
                visualStartOffset = layout.viewportStartOffset,
                browsing = userBrowsing,
            )?.let { listState.requestScrollToItem(it.index, -it.offsetPx) }
        }
    }
    LaunchedEffect(sessionKey, followIndex, viewportH, anchorPx, userBrowsing, reduceMotion) {
        if (viewportH > 0 && !userBrowsing) {
            val layout = listState.layoutInfo
            val targetOffset = lyricItemOffsetAtAnchor(anchorPx, layout.viewportStartOffset)
            val visible = layout.visibleItemsInfo.firstOrNull { it.index == followIndex }
            if (reduceMotion || visible == null) {
                listState.scrollToItem(followIndex, scrollOffset = -targetOffset)
            } else {
                val delta = (visible.offset - targetOffset).toFloat()
                if (delta != 0f) listState.animateScrollBy(delta, TokiMotion.cirroSpring(380, 0f))
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        // 本轮（0124）第 1 项：自研回弹已移除，列表回到平台默认 overscroll。
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .then(lyricContentModifier)
                .then(contentGestureModifier)
                .nestedScroll(browseScroll)
                .semantics {
                    // Accessibility scrolls run as animations internally; explicitly mark them
                    // as browsing rather than mistaking them for playback-follow animations.
                    scrollBy { _, y ->
                        if (y == 0f) false else {
                            userBrowsing = true
                            scope.launch { listState.scrollBy(y) }
                            true
                        }
                    }
                    scrollToIndex { index ->
                        if (index !in lines.indices) false else {
                            userBrowsing = true
                            scope.launch { listState.scrollToItem(index) }
                            true
                        }
                    }
                }
                .fadingEdges(vertical = true, edge = fadeEdge)
                .onSizeChanged { viewportH = it.height },
            contentPadding = PaddingValues(
                top = if (viewportH > 0) with(density) { anchorPx.toDp() } else 120.dp,
                bottom = if (viewportH > 0) with(density) { (viewportH - anchorPx).coerceAtLeast(0).toDp() } else 240.dp,
            ),
        ) {
            itemsIndexed(lines, key = { index, line -> "${line.startMs}:${index}" }) { i, line ->
                val isActive = i == active
                // 本轮修复：距离以焦点行为准（active<0 时焦点是第 0 行，
                // 见 lyricFocusIndex），首行不再被算成距离 1 糊掉。
                val distance = lyricLineDistance(i, active, lines.size)
                key(sessionKey) {
                    LyricLineRow(
                        line, isActive, distance, effPosState, showTranslation, showRomaji, textColor, dimColor,
                        // 0.1.21：原词行逐行按语言选字体——含假名的行整行走内置 Noto Sans JP Bold。
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(line.text, fontFamily) ?: fontFamily,
                        // 0.1.15 第 1 项：已播放过的行（当前行之前）透明度 75%，
                        // 未播放的行保持 0.85，当前行 1.0。
                        isPlayed = active >= 0 && i < active,
                        entranceWindow = entranceWindow,
                        // 以当前行为中心向外辐射，每行间隔 0.05s（Cirro stagger，最多 6 行）。
                        entranceDelayMs = minOf(distance, 6) * TokiMotion.LYRIC_STAGGER_MS,
                        // 手动翻看期间距离模糊整体关（恢复跟随后才回来）；
                        // 临时手动翻看只停用模糊；主动关设置才切换文字透明度。
                        suppressDistanceBlur = userBrowsing || !distanceBlurEnabled,
                        distanceBlurEnabled = distanceBlurEnabled,
                        reduceMotion = reduceMotion,
                        karaokeHighlight = karaokeHighlight,
                        onSeek = seekLine,
                    )
                }
            }
        }
        // 第 16 项：上下边缘淡出走 alpha 遮罩（fadingEdges 挂在
        // LazyColumn 上，始终存在）；旧实色渐变带/磨砂带删除——
        // 它们与 sheet 渐变底色对不上，形成顶部暗色矩形块。
        // 第五轮第 7 项：手动翻看后暂停跟随，右下角出“回到当前行”按钮；
        // 点它恢复跟随（userBrowsing=false 后上面的 LaunchedEffect 自会滚回去）。
        // MiniPlayer Pro keeps the follow button in the bottom-right corner.
        val resumeFollow: (() -> Unit)? = if (userBrowsing) {
            { userBrowsing = false }
        } else null
        if (sideActions != null) {
            Box(Modifier.align(Alignment.TopEnd)) { sideActions(resumeFollow) }
        } else if (footer != null) {
            Box(Modifier.align(Alignment.BottomCenter)) { footer(resumeFollow) }
        } else if (resumeFollow != null) {
            val arrowUp by remember(listState, followIndex, anchorPx) {
                derivedStateOf {
                    val layout = listState.layoutInfo
                    val info = layout.visibleItemsInfo
                    val item = info.firstOrNull { it.index == followIndex }
                    if (item != null) {
                        item.offset < lyricItemOffsetAtAnchor(anchorPx, layout.viewportStartOffset)
                    } else {
                        followIndex < (info.firstOrNull()?.index ?: followIndex + 1)
                    }
                }
            }
            // 0.1.15 第 9 项：对齐必须落在普通 Box 上——TokiLongPressLabel
            // （TooltipBox）会把调用方的 BoxScope.align 吃掉（外层锚 Box
            // 是 TopStart），按钮实际落在左上角；现在 align + padding
            // 放在作为歌词区直接子元素的普通 Box 上，TooltipBox 只包按钮本身。
            Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 0.dp, bottom = 4.dp),
            ) {
                TokiLongPressLabel(stringResource(R.string.lyrics_back_to_current)) {
                    Box(
                        Modifier.size(48.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(textColor.copy(alpha = 0.14f))
                            .clickable(onClick = resumeFollow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (arrowUp) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.lyrics_back_to_current),
                            tint = textColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }

}

/** 点歌词跳转的目标时间：行首（行级跳转，第五轮第 6 项）。纯函数，JVM 单测覆盖。 */
fun lyricSeekTargetMs(line: LyricLine): Long = line.startMs

/**
 * 歌词距离模糊（0.1.21，纯函数，单测覆盖）：以当前行为焦点，非当前
 * 行按行距分级模糊——每远一行 +3.5px、封顶 14px；当前行恒 0（清晰，
 * 逐字扫动不受影响）。这就是 Apple Music 式「未播放区域看不到模糊」
 * 的修复：旧实现只有上下边缘的位置淡化带，中间区域无论离当前行
 * 多远都强制清晰。
 */
internal fun lyricDistanceBlurPx(distance: Int): Float =
    if (distance <= 0) 0f else minOf(distance * 3.5f, 14f)

/**
 * 歌词焦点行（纯函数，单测覆盖）：active 是 YrcParser.activeLineIndex
 * 的结果，-1 表示还没唱到第一行（或空列表）。旧调用点在 active<0 时
 * 把每行距离算成 i+1——第 0 行被算成距离 1、糊上 3.5px，用户报
 * 「第一句歌词会被模糊看不清」。焦点在 active<0 时落到第 0 行：
 * 首行距离 0、恒清晰，当前行恒清晰的老规矩不变。
 */
internal fun lyricFocusIndex(activeIndex: Int, lineCount: Int): Int =
    if (lineCount <= 0) 0 else activeIndex.coerceIn(0, lineCount - 1)

/** 第 [index] 行与焦点行的距离（纯函数，单测覆盖）。 */
internal fun lyricLineDistance(index: Int, activeIndex: Int, lineCount: Int): Int =
    abs(index - lyricFocusIndex(activeIndex, lineCount))

/**
 * 歌词锚点（本轮 0128 第 7 条，纯函数，单测覆盖）：常规取视口高
 * 的 20%，但不得低于 [minAnchorPx]——短视口（如 MiniPlayer Pro
 * 面板）里 20% 会把当前行/首行顶进顶部淡化带，行一进带就
 * 吃位置模糊与玻璃带，看起来像「第一句在模糊区里」。下限由调用
 * 方按「带宽 36dp + 半行高约 28dp」给（64dp 换算的像素值），
 * 保证静止时当前行中心在带外。
 */
internal fun lyricAnchorPx(viewportHeightPx: Int, minAnchorPx: Int): Int =
    maxOf((viewportHeightPx * 0.20f).toInt(), minAnchorPx)

/** Lazy list item offsets are relative to the content origin, not the visible edge. */
internal fun lyricItemOffsetAtAnchor(anchorPx: Int, viewportStartOffsetPx: Int): Int =
    anchorPx + viewportStartOffsetPx

/** Same narrow fade at either edge; on short panes keep most of the text clear. */
internal fun lyricFadeEdgePx(viewportHeightPx: Int, maxEdgePx: Float): Float =
    if (viewportHeightPx > 0) minOf(maxEdgePx, viewportHeightPx * 0.09f) else maxEdgePx

/** With blur off, past and upcoming rows share the same resting opacity. */
internal fun lyricUnfocusedOpacity(distanceBlurEnabled: Boolean): Float = if (distanceBlurEnabled) .85f else .50f

/** 单行歌词：只有当前行订阅位置状态（50ms tick 只重组这一行）。 */
@Composable
private fun LyricLineRow(
    line: LyricLine,
    isActive: Boolean,
    distance: Int,
    posState: State<Long>,
    showTranslation: Boolean,
    showRomaji: Boolean,
    textColor: Color,
    dimColor: Color,
    fontFamily: FontFamily = InterFamily,
    // 0.1.15 第 1 项：是否已播放过的行（当前行之前）——非当前行时
    // 透明度 0.75（未播放的行 0.85）；当前行不受影响。
    isPlayed: Boolean = false,
    entranceWindow: Boolean = false,
    entranceDelayMs: Long = 0L,
    reduceMotion: Boolean = false,
    // 本轮：用户手动翻看歌词时为 true——距离模糊目标恒 0（滑动是为了
    // 看词，糊住就没有意义）；恢复跟随（点「回到当前行」）后才恢复。
    suppressDistanceBlur: Boolean = false,
    distanceBlurEnabled: Boolean = true,
    karaokeHighlight: Boolean = true,
    onSeek: (Long) -> Unit = {},
) {
    val romaji = line.romaji?.takeIf { showRomaji && it.isNotBlank() }
    // Only the original has source-provided per-word timings.
    val timedColor = if (romaji == null) textColor else dimColor
    val showTimedWords = isActive && karaokeHighlight && remember(line) { line.hasTimedWords() }
    val lyricText = if (showTimedWords) {
        val position = posState.value
        remember(line, position, timedColor, reduceMotion) {
            val unsung = timedColor.copy(alpha = timedColor.alpha * 0.58f)
            buildAnnotatedString {
                line.words.forEachIndexed { index, word ->
                    val progress = if (reduceMotion) {
                        if (position >= word.startMs) 1f else 0f
                    } else {
                        YrcParser.wordProgress(word, position, YrcParser.effectiveWordDurationMs(line, index))
                    }
                    withStyle(SpanStyle(color = lerp(unsung, timedColor, progress))) { append(word.text) }
                }
            }
        }
    } else remember(line) { androidx.compose.ui.text.AnnotatedString(line.text) }
    val density = LocalDensity.current
    // 0.1.18 第 6 项：本行动画统一走 MD3E motionScheme。
    // 第六轮第 27 项：文本实宽（onTextLayout 量），可点区 = 实宽 + 8dp、
    // 贴向文本一侧；右侧空白不接点击，透传给父级手势（单击回封面、双击沉浸）。
    var textWidthPx by remember { mutableIntStateOf(0) }
    // Distance blur is independent from the viewport's symmetric alpha mask.
    // 两者取大：边缘带内的行走位置模糊，中间区域的行按与当前行的
    // 距离模糊。距离模糊随焦点移动用 300ms tween 平滑过渡（不跳
    // 变），且只在组合层算（视口附近的行才进组合）；施加时用
    // TileMode.Clamp 避免 Decal 在行边缘切字。
    val distanceBlur by animateFloatAsState(
        targetValue = if (suppressDistanceBlur) 0f else lyricDistanceBlurPx(distance),
        animationSpec = if (reduceMotion) snap() else TokiMotion.lyricChannel(),
        label = "lyricDistanceBlur",
    )
    val blurPx = distanceBlur
    // Keep lyric typography and wrapping independent of focus. The focus effect
    // changes alpha/blur, not measured line height or baseline spacing.
    val focusProgress by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = when {
            reduceMotion -> snap()
            isActive -> TokiMotion.lyricFocusIn()
            else -> TokiMotion.lyricFocusOut()
        },
        label = "lyricFocus",
    )
    val unfocusedOpacity = lyricUnfocusedOpacity(distanceBlurEnabled)
    val focusAlpha = unfocusedOpacity + (1f - unfocusedOpacity) * focusProgress
    // Lyric entrance is opacity only; line positions stay still until scrolling.
    val enterAlpha = remember { Animatable(if (entranceWindow) 0f else 1f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            enterAlpha.snapTo(1f)
        } else if (enterAlpha.value < 1f) {
            delay(entranceDelayMs.coerceAtMost(160L))
            enterAlpha.animateTo(1f, tween(durationMillis = 180))
        }
    }
    Box(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                alpha = enterAlpha.value * focusAlpha
                renderEffect = if (blurPx > 0f) BlurEffect(blurPx, blurPx, TileMode.Clamp) else null
            },
    ) {
        val translationShown = showTranslation && !line.translation.isNullOrBlank()
        // Blur-off opacity is applied once to the whole row by graphicsLayer.
        // Keep the original/translation hierarchy without dimming the main line twice.
        val mainColor = if (isActive || !distanceBlurEnabled) textColor
            else textColor.copy(alpha = if (isPlayed) 0.75f else 0.85f)
        val smallColor = if (isActive || !distanceBlurEnabled) dimColor
            else textColor.copy(alpha = if (isPlayed) 0.3f else 0.4f)
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val primaryStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp)
            val secondaryStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)
            val measurePrimary: (androidx.compose.ui.text.TextLayoutResult) -> Unit = { result ->
                textWidthPx = (0 until result.lineCount).maxOfOrNull { result.getLineRight(it) }?.toInt() ?: 0
            }
            TokiText(
                lyricText,
                textAlign = TextAlign.Start,
                style = if (romaji == null) primaryStyle else secondaryStyle,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                color = if (romaji == null) mainColor else smallColor,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
                onTextLayout = if (romaji == null) measurePrimary else null,
            )
            if (romaji != null) TokiText(
                romaji,
                textAlign = TextAlign.Start,
                style = primaryStyle,
                fontWeight = FontWeight.Bold,
                fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(romaji, InterFamily),
                color = mainColor,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
                onTextLayout = measurePrimary,
            )
            if (translationShown) TokiText(
                line.translation!!,
                textAlign = TextAlign.Start,
                style = secondaryStyle,
                fontWeight = FontWeight.Bold,
                fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(line.translation!!, InterFamily),
                color = smallColor,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // 第六轮第 27 项：点歌词行跳到行首（行级跳转，第五轮第 6 项）——
        // 但只有文本区可点（实宽 + 8dp 容差）；右侧空白留给父级手势，
        // 不再整行接点击。无水波纹，避免破坏歌词排版。
        if (textWidthPx > 0) {
            // Measure after the text. A normal sibling with the previous row height would
            // keep the Box at that height forever when translation or romaji is switched off.
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.align(Alignment.TopStart)
                        .width(with(density) { (textWidthPx + 8.dp.toPx()).toDp() })
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSeek(lyricSeekTargetMs(line)) },
                )
            }
        }
    }
}
