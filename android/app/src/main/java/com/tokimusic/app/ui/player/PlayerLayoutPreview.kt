package com.tokimusic.app.ui.player

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import com.tokimusic.app.ui.components.TokiScrollBackChip
import com.tokimusic.app.ui.components.TokiGlassIconButton
import dev.chrisbanes.haze.HazeState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.components.TokiText
import kotlin.math.abs
import com.tokimusic.app.ui.AppViewModel

internal enum class PlayerLayoutSection(@StringRes val title: Int, @StringRes val alternative: Int) {
    Cover(R.string.player_layout_cover, R.string.player_layout_ins),
    Controls(R.string.player_layout_controls, R.string.player_layout_ins),
    Lyrics(R.string.player_layout_lyrics, R.string.player_layout_ins);

    fun current(store: SettingsStore): Int = when (this) {
        Cover -> store.playerCoverLayout
        Controls -> store.playerControlsLayout
        Lyrics -> store.playerLyricsLayout
    }

    fun apply(store: SettingsStore, page: Int) {
        if (page == current(store)) return
        when (this) {
            Cover -> store.playerCoverLayout = page
            Controls -> store.playerControlsLayout = page
            Lyrics -> store.playerLyricsLayout = page
        }
    }
}

/** The active layout is never written until Apply; swipes and section changes edit only a draft. */
internal data class PlayerLayoutDraft(val cover: Int, val controls: Int, val lyrics: Int) {
    fun preset(section: PlayerLayoutSection): Int = when (section) {
        PlayerLayoutSection.Cover -> cover
        PlayerLayoutSection.Controls -> controls
        PlayerLayoutSection.Lyrics -> lyrics
    }

    fun withPreset(section: PlayerLayoutSection, preset: Int): PlayerLayoutDraft = when (section) {
        PlayerLayoutSection.Cover -> copy(cover = preset)
        PlayerLayoutSection.Controls -> copy(controls = preset)
        PlayerLayoutSection.Lyrics -> copy(lyrics = preset)
    }
}

internal enum class PlayerLayoutEditorPage(@StringRes val title: Int, val sections: List<PlayerLayoutSection>) {
    Overview(R.string.player_layout_page_title, emptyList()),
    PlayerHome(R.string.player_layout_player_home, listOf(PlayerLayoutSection.Cover, PlayerLayoutSection.Controls)),
    Lyrics(R.string.player_layout_lyrics_page, listOf(PlayerLayoutSection.Lyrics));

    fun withAppliedDraft(installed: PlayerLayoutDraft, edited: PlayerLayoutDraft): PlayerLayoutDraft =
        sections.fold(installed) { result, section -> result.withPreset(section, edited.preset(section)) }
}

@Composable
internal fun PlayerLayoutEditorDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(PlayerLayoutEditorPage.Overview) }
    fun back() {
        if (page == PlayerLayoutEditorPage.Overview) onDismiss() else page = PlayerLayoutEditorPage.Overview
    }
    Dialog(
        onDismissRequest = { back() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                PlayerLayoutEditorPanel(vm, page, { page = it }, onDismiss)
            }
        }
    }
}

@Composable
internal fun PlayerLayoutEditorPanel(
    vm: AppViewModel,
    page: PlayerLayoutEditorPage,
    onPageChange: (PlayerLayoutEditorPage) -> Unit,
    onCloseOverview: () -> Unit,
    popup: Boolean = false,
) {
    var overviewIndex by rememberSaveable { mutableIntStateOf(0) }
    var section by rememberSaveable { mutableStateOf(PlayerLayoutSection.Cover) }
    var cover by rememberSaveable { mutableIntStateOf(vm.store.playerCoverLayout) }
    var controls by rememberSaveable { mutableIntStateOf(vm.store.playerControlsLayout) }
    var lyrics by rememberSaveable { mutableIntStateOf(vm.store.playerLyricsLayout) }
    val draft = PlayerLayoutDraft(cover, controls, lyrics)
    val installed = PlayerLayoutDraft(vm.store.playerCoverLayout, vm.store.playerControlsLayout, vm.store.playerLyricsLayout)
    val nowPlaying by vm.player.state.collectAsState()
    val lyricLines by vm.lyrics.collectAsState()
    val preview = PlayerLayoutPreviewContent(
        song = nowPlaying.current,
        lyrics = lyricLines.asSequence().map { it.text.trim() }.filter { it.isNotEmpty() }.take(4).toList(),
    )

    fun setDraft(chosen: PlayerLayoutDraft) {
        cover = chosen.cover
        controls = chosen.controls
        lyrics = chosen.lyrics
    }
    fun returnToOverview() {
        // Read preferences after Apply (or leave them untouched on Cancel/Back).
        setDraft(PlayerLayoutDraft(vm.store.playerCoverLayout, vm.store.playerControlsLayout, vm.store.playerLyricsLayout))
        onPageChange(PlayerLayoutEditorPage.Overview)
    }
    if (page == PlayerLayoutEditorPage.Overview) {
        Column(Modifier.fillMaxSize()) {
            PlayerLayoutEditorBar(page.title, onClose = onCloseOverview, backButton = popup)
            PlayerLayoutOverview(installed, preview, overviewIndex, { overviewIndex = it }, Modifier.weight(1f)) { next ->
                setDraft(installed)
                section = next.sections.first()
                onPageChange(next)
            }
        }
    } else {
        key(page, section) {
            val pager = rememberPagerState(initialPage = draft.preset(section)) { 2 }
            Column(Modifier.fillMaxSize()) {
                PlayerLayoutEditorBar(
                    page.title,
                    onClose = { returnToOverview() },
                    onApply = {
                        val chosen = draft.withPreset(section, pager.settledPage)
                        val updated = page.withAppliedDraft(installed, chosen)
                        page.sections.forEach { field -> field.apply(vm.store, updated.preset(field)) }
                        returnToOverview()
                    },
                    applyEnabled = !pager.isScrollInProgress,
                    backButton = popup,
                )
                if (page.sections.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        page.sections.forEach { field ->
                            val selected = field == section
                            Surface(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        setDraft(draft.withPreset(section, pager.settledPage))
                                        section = field
                                    }
                                },
                                enabled = !pager.isScrollInProgress,
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                shadowElevation = 3.dp,
                            ) {
                                Text(stringResource(field.title), Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                            }
                        }
                    }
                }
                PlayerPreviewCarousel(pager, Modifier.weight(1f).fillMaxWidth(), stylePicker = true) { preset, cardModifier, previewHeight ->
                    val previewDraft = draft.withPreset(section, preset)
                    val colors = MaterialTheme.colorScheme
                    Card(
                        modifier = cardModifier,
                        shape = RoundedCornerShape(30.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PlayerLayoutDiagram(
                                previewDraft, preview, section == PlayerLayoutSection.Lyrics,
                                Modifier.fillMaxWidth().height(previewHeight),
                            )
                            Text(
                                if (preset == 0) "TokiUI" else stringResource(section.alternative),
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLayoutEditorBar(
    @StringRes title: Int,
    onClose: () -> Unit,
    onApply: (() -> Unit)? = null,
    applyEnabled: Boolean = true,
    backButton: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val haze = remember { HazeState() }
        if (backButton || onApply != null) {
            TokiScrollBackChip(haze, onClose, strong = true, shadowAlpha = .8f)
            Spacer(Modifier.width(8.dp))
        }
        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        if (onApply != null && applyEnabled) {
            TokiGlassIconButton(Icons.Rounded.Check, stringResource(R.string.player_layout_apply),
                haze, shadowAlpha = .8f, onClick = onApply)
        } else if (onApply != null) {
            Spacer(Modifier.size(56.dp))
        } else if (!backButton) {
            TokiGlassIconButton(Icons.Rounded.Close, stringResource(R.string.settings_close),
                haze, shadowAlpha = .8f, onClick = onClose)
        }
    }
}

internal val PlayerLayoutOverviewPages = listOf(PlayerLayoutEditorPage.PlayerHome, PlayerLayoutEditorPage.Lyrics)

@Composable
private fun PlayerLayoutOverview(
    installed: PlayerLayoutDraft,
    content: PlayerLayoutPreviewContent,
    initialIndex: Int,
    onPageSettled: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (PlayerLayoutEditorPage) -> Unit,
) {
    val previews = PlayerLayoutOverviewPages
    val pager = rememberPagerState(initialPage = initialIndex) { previews.size }
    val latestOnPageSettled by rememberUpdatedState(onPageSettled)
    LaunchedEffect(pager.settledPage) { latestOnPageSettled(pager.settledPage) }
    Column(modifier.fillMaxWidth()) {
        PlayerPreviewCarousel(pager, Modifier.weight(1f).fillMaxWidth()) { index, cardModifier, previewHeight ->
            val page = previews[index]
            PlayerLayoutOverviewCard(page, installed, content, previewHeight, cardModifier) { onOpen(page) }
        }

    }
}

/** Both the overview and each style picker use the same peeking carousel. */
@Composable
private fun PlayerPreviewCarousel(
    pager: PagerState,
    modifier: Modifier = Modifier,
    stylePicker: Boolean = false,
    card: @Composable (Int, Modifier, Dp) -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxHeight()) {
            val pageWidth = (maxWidth * .80f).coerceAtMost(440.dp)
            val edge = ((maxWidth - pageWidth) / 2).coerceAtLeast(0.dp)
            val stacked = maxWidth < 350.dp || LocalDensity.current.fontScale > 1.33f
            val originalHeight = if (stylePicker) maxHeight * .8f
                else (maxHeight * (if (stacked) .36f else .53f)).coerceIn(144.dp, 360.dp)
            // Preserve the original height on normal viewports; on short windows
            // make room for the existing one-line caption instead of clipping it.
            val previewHeight = originalHeight.coerceAtMost((maxHeight - 100.dp).coerceAtLeast(1.dp))
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = edge, vertical = 8.dp),
                pageSize = PageSize.Fixed(pageWidth),
                pageSpacing = 12.dp,
            ) { index ->
                card(index, Modifier.fillMaxWidth().graphicsLayer {
                    val distance = abs(index - pager.currentPage - pager.currentPageOffsetFraction)
                        .coerceIn(0f, 1f)
                    alpha = 1f - .28f * distance
                    scaleX = 1f - .08f * distance
                    scaleY = 1f - .08f * distance
                }, previewHeight)
            }
        }
    }
}

private data class PlayerLayoutPreviewContent(val song: Song?, val lyrics: List<String>)

@Composable
private fun PlayerLayoutOverviewCard(
    page: PlayerLayoutEditorPage,
    installed: PlayerLayoutDraft,
    content: PlayerLayoutPreviewContent,
    previewHeight: Dp,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlayerLayoutDiagram(pageIsLyrics = page == PlayerLayoutEditorPage.Lyrics,
                layout = installed, content = content, modifier = Modifier.fillMaxWidth().height(previewHeight))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(page.title), Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Render the same artwork, icons, and seek component without sending any commands to playback. */
@Composable
private fun PlayerLayoutDiagram(
    layout: PlayerLayoutDraft,
    content: PlayerLayoutPreviewContent,
    pageIsLyrics: Boolean,
    modifier: Modifier = Modifier,
) {
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = playerPreviewScale(window.width, window.height,
            with(density) { maxWidth.roundToPx() }, with(density) { maxHeight.roundToPx() })
        if (scale > 0f) {
            PlayerLayoutDiagramContent(layout, content, pageIsLyrics, Modifier.layout { measurable, _ ->
                val measured = measurable.measure(Constraints.fixed(window.width, window.height))
                val width = (window.width * scale).toInt()
                val height = (window.height * scale).toInt()
                layout(width, height) {
                    measured.placeWithLayer((width - measured.width) / 2, (height - measured.height) / 2) {
                        scaleX = scale
                        scaleY = scale
                    }
                }
            })
        }
    }
}

internal fun playerPreviewScale(width: Int, height: Int, availableWidth: Int, availableHeight: Int): Float =
    if (width <= 0 || height <= 0) 0f
    else minOf(.8f, availableWidth.toFloat() / width, availableHeight.toFloat() / height).coerceAtLeast(0f)

@Composable
private fun PlayerLayoutDiagramContent(
    layout: PlayerLayoutDraft, content: PlayerLayoutPreviewContent, pageIsLyrics: Boolean, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val song = content.song ?: Song(
        id = 0L, name = stringResource(R.string.player_layout_demo), artists = emptyList(), durationMs = 210_000L,
    )
    val duration = song.durationMs.takeIf { it > 0 } ?: 210_000L
    val art = Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer))
    val lyricLines = content.lyrics.ifEmpty { listOf(stringResource(R.string.player_layout_demo_lyric)) }
    val insControls = layout.controls == 1
    BoxWithConstraints(modifier.clip(RoundedCornerShape(22.dp)).background(colors.surfaceContainerHigh)) {
        val tight = maxHeight < 290.dp || maxWidth < 230.dp
        val inset = if (tight) 8.dp else 14.dp
        if (pageIsLyrics && layout.lyrics == 1) {
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(colors.primaryContainer, colors.surfaceContainerHigh, colors.tertiaryContainer)),
            ))
        } else if (!pageIsLyrics && layout.cover == 1) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(.56f).insCoverArtworkFade().background(art)) {
                AsyncImage(song.picUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Column(Modifier.fillMaxSize().padding(inset)) {
            if (pageIsLyrics) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.End)) {
                    listOf(Icons.Rounded.Share, Icons.Rounded.Translate, Icons.Rounded.TextFields, Icons.Rounded.MyLocation)
                        .forEach { Icon(it, null, Modifier.size(if (tight) 15.dp else 19.dp)) }
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 12.dp, Alignment.CenterVertically),
                ) {
                    lyricLines.forEachIndexed { index, line ->
                        TokiText(line,
                            style = if (tight) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            color = colors.onSurface.copy(alpha = if (index == 0) 1f else .55f),
                        )
                    }
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (layout.cover == 0) {
                        val artSize = minOf(maxWidth * .82f, maxHeight).coerceAtLeast(0.dp)
                        Box(Modifier.size(artSize).clip(RoundedCornerShape(16.dp)).background(art),
                            contentAlignment = Alignment.Center) {
                            if (song.picUrl.isBlank()) Icon(Icons.Rounded.MusicNote, null, tint = colors.onPrimaryContainer)
                            else AsyncImage(song.picUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = if (tight) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (tight) 4.dp else 7.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    TokiText(if (insControls && !pageIsLyrics) lyricLines.first() else song.name,
                        style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TokiText(if (insControls && !pageIsLyrics) insPlayerQueueTitle(song.name, song.artistText.ifBlank { "TokiMusic" })
                        else song.artistText.ifBlank { "TokiMusic" },
                        style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!insControls) {
                    Icon(Icons.Rounded.StarBorder, null, Modifier.size(16.dp))
                    if (!pageIsLyrics) Icon(Icons.Rounded.FormatQuote, null, Modifier.size(16.dp))
                }
                Icon(Icons.Rounded.MoreHoriz, null, Modifier.size(18.dp))
            }
            PlayerPlaybackProgress(
                song = song,
                durationMs = duration,
                positionMs = duration / 3,
                seekColors = PlayerSeekColors(colors.primary, colors.surfaceVariant, colors.primary),
                primaryText = colors.onSurface,
                secondaryText = colors.onSurfaceVariant,
                preview = true,
                onSeek = {},
            )
            PlayerTransportKeys(
                playing = false, playLabel = stringResource(R.string.player_layout_demo),
                compactControls = tight, insTransport = insControls, insTightHeight = tight,
                titleColor = colors.onSurface, skipBg = colors.secondaryContainer,
                skipTint = colors.onSecondaryContainer, playBg = colors.primary, playTint = colors.onPrimary,
            )
        }
    }
}

/** A broad alpha mask lets Ins artwork disappear before its own edge, revealing the local background. */
internal fun Modifier.insCoverArtworkFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val fade = Brush.verticalGradient(
            0f to Color.White,
            .36f to Color.White,
            .51f to Color.White.copy(alpha = .90f),
            .66f to Color.White.copy(alpha = .56f),
            .80f to Color.White.copy(alpha = .19f),
            .93f to Color.Transparent,
            1f to Color.Transparent,
        )
        onDrawWithContent { drawContent(); drawRect(fade, blendMode = BlendMode.DstIn) }
    }
