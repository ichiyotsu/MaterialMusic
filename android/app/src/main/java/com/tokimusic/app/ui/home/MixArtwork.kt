package com.tokimusic.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Card
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.tokimusic.app.player.Retrospective
import com.tokimusic.app.ui.theme.InterFamily
import com.tokimusic.app.ui.components.DetailInfoHeader
import com.tokimusic.app.ui.components.detailTrackItems
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.player.DetailPlayButtonState
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.detailPlayButtonState
import com.tokimusic.app.player.nextModeAfterSingleButtonTap
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.DetailPlayControls
import com.tokimusic.app.ui.components.DetailScaffold
import com.tokimusic.app.ui.components.DetailSongRow
import com.tokimusic.app.ui.components.DetailTitle
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailPagePalette

internal const val MIX_PLAYLIST_ROUTE = "mix-playlist"

@Composable
internal fun MemoryCoverCount(count: Int, modifier: Modifier = Modifier) {
    TokiText(
        count.toString(),
        modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.56f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
    )
}

internal fun monthCoverTitle(monthKey: Int): AnnotatedString = buildAnnotatedString {
    val title = Retrospective.coverTitle(monthKey)
    val split = title.indexOf('\'')
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(if (split > 0) title.substring(0, split) else title)
    }
    if (split > 0) withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(title.substring(split)) }
}

private val mixCoverTitle = buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("MIX") } }

@Composable
private fun MemoryFeatureArtwork(
    title: AnnotatedString,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    songCount: Int? = null,
) {
    Box(modifier.background(Brush.linearGradient(
        colors, start = Offset.Zero, end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    ))) {
        // Keep the white card title legible over the bright light-mode color families.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.27f),
                    0.42f to Color.Black.copy(alpha = 0.22f),
                    0.66f to Color.Transparent,
                ),
            ),
        )
        TokiText(
            title,
            Modifier.align(Alignment.TopStart).padding(16.dp),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = InterFamily,
                shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 2f), 8f),
            ),
            color = Color.White, maxLines = 1,
        )
        if (songCount != null) MemoryCoverCount(songCount, Modifier.align(Alignment.BottomEnd).padding(12.dp))
    }
}

/** Color-only detail artwork; the shared scaffold blends its lower edge into the page. */
@Composable
internal fun MemoryDetailCover(color: Color, modifier: Modifier) {
    Box(modifier.background(color))
}

@Composable
internal fun MemoryFeatureCard(
    title: AnnotatedString, colors: List<Color>, count: Int, onOpen: () -> Unit,
    description: String? = null,
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.size(140.dp).then(
            if (description != null) Modifier.semantics { contentDescription = description } else Modifier,
        ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        MemoryFeatureArtwork(title, colors, Modifier.fillMaxSize(), songCount = count)
    }
}

@Composable
internal fun MixPlaylistCard(count: Int, onOpen: () -> Unit) {
    val palette = rememberMixCoverColors()
    MemoryFeatureCard(
        mixCoverTitle, listOf(palette.top, palette.bottom), count, onOpen,
        description = stringResource(R.string.home_mix_title),
    )
}

@Composable
private fun rememberMixCoverColors(): CoverColors =
    if (LocalDarkTheme.current) CoverColors(Color(0xFF6954A0), Color(0xFF2A2048))
    else CoverColors(Color(0xFF8072B8), Color(0xFF49356F))

@Composable
internal fun MixPlaylistScreen(
    vm: AppViewModel,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
    onHeaderVisible: (Boolean) -> Unit,
    onCoverColors: (CoverColors) -> Unit,
    onScrolledChange: (Boolean) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val home by vm.home.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val mix = home.favoriteMix
    val songs = mix.songs
    val title = stringResource(R.string.home_mix_title)
    val coverColors = rememberMixCoverColors()
    val palette = detailPagePalette(coverColors, lightMode = !LocalDarkTheme.current)
    val controls = palette.controls
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val localKeys by vm.localKeys.collectAsState()
    val blocked = remember(songs, neteaseEnabled, qqEnabled, localKeys) { songs.map(vm::songBlockedLabel) }
    val playable = remember(songs, blocked) { songs.filterIndexed { index, _ -> blocked[index] == null } }
    val playing by vm.player.state.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    val sourceKey = "mix:liked"
    val buttonState = detailPlayButtonState(playing.sourceKey, sourceKey, playing.isPlaying, playing.queue.isEmpty())
    LaunchedEffect(coverColors) { onCoverColors(coverColors) }
    var expandedIndex by remember(songs) { mutableStateOf<Int?>(null) }

        DetailScaffold(
            coverUrl = "",
            coverArtwork = { MemoryDetailCover(coverColors.top, Modifier.matchParentSize()) },
            coverName = title,
            palette = palette,
            pad = pad,
            padListTopPadding = topPadding,
            bottomFadeHeight = 32.dp,
            bottomPadding = bottomPadding,
            onHeaderVisible = onHeaderVisible,
            onScrolledChange = onScrolledChange,
            showFloatingTitleOnPad = true,
            onListScrolling = { expandedIndex = null },
            loadError = false,
            errorContent = {},
            titleBlock = {
                DetailInfoHeader(
                    wide = pad,
                    info = {
                        // Use the same title-block slot as regular playlist creators.
                        TokiText(
                            "TokiMusic",
                            style = MaterialTheme.typography.titleSmall,
                            color = controls.titleDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        DetailTitle(title, controls.title)
                    },
                    controls = if (playable.isNotEmpty()) {
                        {
                            DetailPlayControls(
                                playMode = playMode,
                                modeButtonBg = controls.containerStrong,
                                modeIconTint = controls.onContainer,
                                playButtonBg = controls.accent,
                                playIconTint = controls.accentOn,
                                buttonState = buttonState,
                                onPlayAll = {
                                    if (buttonState == DetailPlayButtonState.Play) {
                                        vm.player.setPlayMode(PlayMode.Sequential)
                                        vm.play(playable, 0, title, sourceKey)
                                    } else {
                                        vm.player.toggle()
                                    }
                                },
                                onToggleMode = { vm.player.setPlayMode(nextModeAfterSingleButtonTap(playMode)) },
                            )
                        }
                    } else null,
                    metadata = {
                        TokiText(
                            stringResource(R.string.playlist_count_duration, songs.size, formatTotalDurationMs(songs.sumOf { it.durationMs })),
                            style = MaterialTheme.typography.bodyMedium,
                            color = controls.titleDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        if (songs.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            val basis = when (mix.basis) {
                                FavoriteMixBasis.Genre -> stringResource(R.string.home_mix_genre_basis, mix.genre.orEmpty())
                                FavoriteMixBasis.Artist -> stringResource(R.string.home_mix_artist_basis)
                                FavoriteMixBasis.Track -> stringResource(R.string.home_mix_track_basis)
                            }
                            TokiText(basis, style = MaterialTheme.typography.bodyMedium, color = controls.titleDim)
                        }
                    },
                )
            },
            listContent = {
                if (songs.isEmpty()) {
                    item {
                        TokiText(
                            stringResource(R.string.common_no_songs),
                            Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = controls.titleDim,
                        )
                    }
                }
                detailTrackItems(songs, wide = pad) { song, i, segmentIndex, segmentSize ->
                    DetailSongRow(
                        song, i, songs.size,
                        segmentIndex = segmentIndex,
                        segmentSize = segmentSize,
                        rowBackground = coverColors.onCoverButtonBg(),
                        onOpenArtist = {},
                        onOpenArtistAt = { resolveArtistTapAt(song, it, onOpenArtist, onOpenQqArtist) },
                        onLongPress = { expandedIndex = if (expandedIndex == i) null else i },
                        dimmed = blocked[i] != null,
                        dimmedLabel = blocked[i],
                        expanded = expandedIndex == i,
                        liked = song.id in likedIds,
                        isCurrent = song.isCurrentOf(playing.current),
                        isPlaying = playing.isPlaying,
                        theme = controls,
                        onAddToPlaylist = { expandedIndex = null; vm.openAddSongToPlaylist(song) },
                        onToggleLike = { vm.toggleLike(song.id) },
                        onPlayAction = {
                            expandedIndex = null
                            val at = playable.indexOf(song)
                            if (at >= 0) vm.play(playable, at, title, sourceKey)
                        },
                        onClick = {
                            val wasExpanded = expandedIndex == i
                            expandedIndex = null
                            if (!wasExpanded) {
                                val index = playable.indexOf(song)
                                if (index >= 0) vm.play(playable, index, title, sourceKey)
                            }
                        },
                    )
                }
            },
        )
}
