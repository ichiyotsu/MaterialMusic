@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.blur
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.PlayerState
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.formatDuration
import com.tokimusic.app.ui.player.MoreSheet
import com.tokimusic.app.ui.player.ListenTogetherPanel
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.rememberCoverColors
import com.tokimusic.app.ui.theme.withSeedAccent
import dev.chrisbanes.haze.rememberHazeState

/** This screen owns its own native player geometry; the Media3 session is never recreated. */
@Composable
internal fun ExpressivePlayer(
    vm: AppViewModel,
    back: () -> Unit,
    artist: (Long) -> Unit,
    qqArtist: (String) -> Unit,
    onAlbum: (Song) -> Unit,
    pad: Boolean,
    reduceMotion: Boolean,
) {
    val state by vm.player.state.collectAsState()
    val song = state.current
    val mode by vm.player.playMode.collectAsState()
    val liked by vm.likedIds.collectAsState()
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showTogether by rememberSaveable { mutableStateOf(false) }
    val hazeAdapter = rememberHazeState()
    val cover = rememberCoverColors(song?.id ?: 0, song?.picUrl.orEmpty())
    val dark = LocalDarkTheme.current
    val base = MaterialTheme.colorScheme
    val scheme = remember(base, cover.top, song?.id, dark) { if (song == null) base else base.withSeedAccent(cover.top.toArgb(), dark) }
    val exit: () -> Unit = { if (showLyrics) showLyrics = false else back() }
    BackHandler(showLyrics) { showLyrics = false }
    LaunchedEffect(song?.id, song?.source) { if (song != null) vm.loadLyrics(song) }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MaterialTheme.motionScheme, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    title = { Text(stringResource(if (showLyrics) R.string.player_lyrics_label else R.string.app_now_playing)) },
                    navigationIcon = { FilledTonalIconButton(onClick = exit) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back)) } },
                    actions = {
                        FilledTonalIconButton(onClick = { showQueue = true }) { Icon(Icons.Rounded.QueueMusic, stringResource(R.string.player_queue_label)) }
                        IconButton(onClick = { if (song != null) showMore = true }, enabled = song != null) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) }
                    },
                )
            },
        ) { insets ->
            if (song == null) {
                Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) { Text(stringResource(R.string.player_no_current_song)) }
            } else if (showLyrics) {
                ExpressiveLyrics(vm, state, reduceMotion, Modifier.fillMaxSize().padding(insets))
            } else if (pad) {
                Row(Modifier.fillMaxSize().padding(insets).padding(24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Artwork(song.picUrl, Modifier.widthIn(max = 460.dp).fillMaxWidth().aspectRatio(1f)) }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        PlayerControls(vm, song, state, mode, song.id in liked, reduceMotion, { showLyrics = true }, artist, qqArtist, onAlbum)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Artwork(song.picUrl, Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally))
                    PlayerControls(vm, song, state, mode, song.id in liked, reduceMotion, { showLyrics = true }, artist, qqArtist, onAlbum)
                }
            }
        }
        if (showQueue) ModalBottomSheet(onDismissRequest = { showQueue = false }) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text(stringResource(R.string.player_queue_label), style = MaterialTheme.typography.headlineSmall) }
                itemsIndexed(state.queue) { index, queued ->
                    Surface(onClick = { vm.player.jumpTo(index) }, shape = MaterialTheme.shapes.large, color = if (index == state.index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
                        ListItem(
                            headlineContent = { Text(queued.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text(queued.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = { Artwork(queued.picUrl, Modifier.size(44.dp)) },
                            trailingContent = { if (index == state.index) Icon(Icons.Rounded.GraphicEq, stringResource(R.string.app_now_playing)) },
                            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        )
                    }
                }
            }
        }
        if (showMore && song != null) ModalBottomSheet(onDismissRequest = { showMore = false }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.player_more), style = MaterialTheme.typography.headlineSmall)
                Surface(onClick = { vm.playNext(song); showMore = false }, shape = MaterialTheme.shapes.large) {
                    ListItem(headlineContent = { Text(stringResource(R.string.player_play_next)) }, leadingContent = { Icon(Icons.Rounded.PlaylistAdd, null) })
                }
                Surface(onClick = { showMore = false; showTogether = true }, shape = MaterialTheme.shapes.large) {
                    ListItem(headlineContent = { Text(stringResource(R.string.player_listen_together)) }, leadingContent = { Icon(Icons.Rounded.Groups, null) })
                }
                Surface(onClick = { showMore = false; vm.openSongActions(song) }, shape = MaterialTheme.shapes.large) {
                    ListItem(headlineContent = { Text(song.name) }, supportingContent = { Text(song.artistText) }, leadingContent = { Artwork(song.picUrl, Modifier.size(44.dp)) })
                }
                HorizontalDivider()
                Text(stringResource(R.string.player_lyrics_label), style = MaterialTheme.typography.titleMedium)
                LyricSwitch(R.string.player_lyric_translation, vm.store.showTranslation) { vm.store.showTranslation = it }
                LyricSwitch(R.string.player_lyric_romaji, vm.store.showRomaji) { vm.store.showRomaji = it }
                LyricSwitch(R.string.player_lyric_word_highlight, vm.store.karaokeHighlight) { vm.store.karaokeHighlight = it }
                LyricSwitch(R.string.player_lyric_blur, vm.store.lyricDistanceBlur) { vm.store.lyricDistanceBlur = it }
                Text(stringResource(R.string.player_lyric_timing) + " " + vm.store.lyricTimingOffsetMs + "ms")
                Slider(value = vm.store.lyricTimingOffsetMs.toFloat(), onValueChange = { vm.store.lyricTimingOffsetMs = ((it / 50f).roundToInt() * 50).coerceIn(-500, 500) }, valueRange = -500f..500f, steps = 19)
                Text(stringResource(R.string.player_lyric_timing_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
            }
        }
        if (showTogether) ListenTogetherPanel(vm, pad, hazeAdapter, cover) { showTogether = false }
    }
}

@Composable
private fun PlayerControls(
    vm: AppViewModel, song: Song, state: PlayerState, mode: PlayMode, liked: Boolean,
    reduceMotion: Boolean, lyrics: () -> Unit, artist: (Long) -> Unit, qqArtist: (String) -> Unit, album: (Song) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(song.name, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(song.artistText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.minimumInteractiveComponentSize().clickable(enabled = song.artists.isNotEmpty()) {
                    song.artists.firstOrNull()?.let { if (it.mid.isNotBlank()) qqArtist(it.mid) else if (it.id > 0) artist(it.id) }
                })
            if (song.albumName.isNotBlank()) Text(song.albumName, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.minimumInteractiveComponentSize().clickable(enabled = song.albumId > 0 || song.albumMid.isNotBlank()) { album(song) }, style = MaterialTheme.typography.bodyMedium)
        }
        FilledTonalIconButton(onClick = lyrics) { Icon(Icons.Rounded.Lyrics, stringResource(R.string.player_lyrics_label)) }
    }
    WavySeek(vm, state, reduceMotion)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = vm.player::previous, modifier = Modifier.weight(1f).height(72.dp), shape = MaterialTheme.shapes.extraLarge) {
            Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.player_prev), Modifier.size(32.dp))
        }
        FilledIconToggleButton(checked = state.isPlaying, onCheckedChange = { vm.player.toggle() }, modifier = Modifier.weight(1.28f).height(80.dp), shapes = IconButtonDefaults.toggleableShapes(shape = MaterialTheme.shapes.extraLarge, checkedShape = MaterialTheme.shapes.large, pressedShape = MaterialTheme.shapes.medium)) {
            Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if (state.isPlaying) R.string.common_pause else R.string.common_play), Modifier.size(38.dp))
        }
        FilledTonalButton(onClick = vm.player::next, modifier = Modifier.weight(1f).height(72.dp), shape = MaterialTheme.shapes.extraLarge) {
            Icon(Icons.Rounded.SkipNext, stringResource(R.string.player_next), Modifier.size(32.dp))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        FilledTonalIconToggleButton(checked = mode == PlayMode.Shuffle, onCheckedChange = { vm.player.setPlayMode(if (it) PlayMode.Shuffle else PlayMode.Sequential) }) { Icon(Icons.Rounded.Shuffle, stringResource(R.string.player_mode_shuffle)) }
        FilledTonalIconButton(onClick = { vm.player.setPlayMode(when (mode) { PlayMode.RepeatAll -> PlayMode.RepeatOne; PlayMode.RepeatOne -> PlayMode.Sequential; else -> PlayMode.RepeatAll }) }) {
            Icon(if (mode == PlayMode.RepeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, stringResource(R.string.player_mode_loop), tint = if (mode == PlayMode.RepeatAll || mode == PlayMode.RepeatOne) MaterialTheme.colorScheme.primary else LocalContentColor.current)
        }
        FilledTonalIconToggleButton(checked = liked, onCheckedChange = { vm.toggleLike(song.id) }) {
            Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.player_favorite))
        }
    }
}

@Composable
private fun WavySeek(vm: AppViewModel, state: PlayerState, reduceMotion: Boolean) {
    val duration = state.durationMs.coerceAtLeast(1)
    var seeking by remember(state.current?.id) { mutableStateOf<Float?>(null) }
    val progress = seeking ?: (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val sliderState = rememberSliderState(value = progress)
    LaunchedEffect(progress) { if (sliderState.value != progress) sliderState.value = progress }
    Slider(
        state = sliderState,
        onValueChange = { sliderState.value = it; seeking = it },
        onValueChangeFinished = { seeking?.let { vm.player.seekTo((it * duration).toLong()) }; seeking = null },
        enabled = state.durationMs > 0,
        modifier = Modifier.fillMaxWidth(),
        track = { slider ->
            LinearWavyProgressIndicator(
                progress = { slider.value.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                amplitude = { if (state.isPlaying && !reduceMotion) 1f else 0f },
            )
        },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatDuration((progress * duration).toLong()), style = MaterialTheme.typography.bodyMedium)
        Text(formatDuration(state.durationMs), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ExpressiveLyrics(vm: AppViewModel, state: PlayerState, reduceMotion: Boolean, modifier: Modifier) {
    val lyrics by vm.lyrics.collectAsState()
    val lyricPosition = (state.positionMs - vm.store.lyricTimingOffsetMs).coerceAtLeast(0L)
    val current = lyrics.indexOfLast { it.startMs <= lyricPosition }
    val list = rememberLazyListState()
    LaunchedEffect(current, lyrics.size) {
        if (current >= 0) {
            val target = (current - 1).coerceAtLeast(0)
            if (reduceMotion) list.scrollToItem(target) else list.animateScrollToItem(target)
        }
    }
    Column(modifier.padding(horizontal = 20.dp)) {
        if (lyrics.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(stringResource(R.string.lyrics_empty)) }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(vertical = 30.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            itemsIndexed(lyrics) { i, line ->
                val active = i == current
                val on = MaterialTheme.colorScheme.onSurface
                val dim = MaterialTheme.colorScheme.onSurfaceVariant
                Column(Modifier.fillMaxWidth().clickable { vm.player.seekTo((line.startMs + vm.store.lyricTimingOffsetMs).coerceAtLeast(0L)) }.then(if (!active && vm.store.lyricDistanceBlur && !reduceMotion && abs(i-current) > 1) Modifier.blur(2.dp) else Modifier)) {
                    if (vm.store.showRomaji && !line.romaji.isNullOrBlank()) Text(line.romaji.orEmpty(), color = if (active) on else dim, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = buildAnnotatedString {
                            line.words.forEach { word ->
                                pushStyle(SpanStyle(color = if (active && (!vm.store.karaokeHighlight || word.startMs <= lyricPosition)) MaterialTheme.colorScheme.primary else if (active) on else dim,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal))
                                append(word.text); pop()
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (vm.store.showTranslation && !line.translation.isNullOrBlank()) Text(line.translation.orEmpty(), color = if (active) on else dim, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        WavySeek(vm, state, reduceMotion)
        Button(onClick = vm.player::toggle, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
            Spacer(Modifier.width(8.dp)); Text(stringResource(if (state.isPlaying) R.string.common_pause else R.string.common_play))
        }
    }
}

@Composable
private fun LyricSwitch(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(headlineContent = { Text(stringResource(label)) }, trailingContent = { Switch(checked = checked, onCheckedChange = onChange) })
}
