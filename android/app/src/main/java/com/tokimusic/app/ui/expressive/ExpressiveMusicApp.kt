@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tokimusic.app.BuildConfig
import com.tokimusic.app.R
import com.tokimusic.app.data.model.*
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.shouldShowOnboarding
import com.tokimusic.app.ui.isPadLayout
import com.tokimusic.app.ui.albums.AlbumDetailScreen
import com.tokimusic.app.ui.artist.ArtistScreen
import com.tokimusic.app.ui.components.PlaylistDownloadStatusSheet
import com.tokimusic.app.ui.components.LocalOpenSongAlbum
import com.tokimusic.app.ui.components.LocalPopupBackdrop
import com.tokimusic.app.ui.components.LocalNativeWordLyricKeys
import com.tokimusic.app.ui.components.LocalVerifiedDownloadKeys
import com.tokimusic.app.ui.components.formatDuration
import com.tokimusic.app.ui.library.LibraryScreen
import com.tokimusic.app.ui.library.LibrarySection
import com.tokimusic.app.ui.library.LevelDetailScreen
import com.tokimusic.app.ui.stats.ListeningStatsScreen
import com.tokimusic.app.ui.playlists.PlaylistDetailScreen
import com.tokimusic.app.ui.search.SearchOverlay
import com.tokimusic.app.ui.settings.SettingsPage
import com.tokimusic.app.ui.theme.ThemePreferences
import com.tokimusic.app.ui.theme.TokiMusicTheme
import com.tokimusic.app.ui.theme.rememberSystemReduceMotion
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.SharedFlow

private enum class MainArea(val label: Int) {
    Home(R.string.nav_home), Explore(R.string.nav_explore), Library(R.string.nav_media_library)
}

private sealed interface Page {
    data object Settings : Page
    data object Player : Page
    data object Mix : Page
    data object Stats : Page
    data object Level : Page
    data class Playlist(val id: Long) : Page
    data class Artist(val id: Long, val mid: String? = null) : Page
    data class Album(val id: Long, val mid: String? = null) : Page
    data class LibraryDetails(val section: LibrarySection) : Page
}

/** New, independent presentation root. The existing repositories and Media3 controller remain the source of truth. */
@Composable
fun ExpressiveMusicApp(
    openPlayerInitially: Boolean = false,
    openPlayerRequests: SharedFlow<Boolean>? = null,
) {
    val vm: AppViewModel = viewModel()
    val context = LocalContext.current
    val message by vm.userMessage.collectAsState()
    LaunchedEffect(message) {
        message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.consumeMessage() }
    }
    val previousVersion = remember(vm) { vm.store.lastLaunchedVersionCode }
    var showOnboarding by rememberSaveable {
        val install = runCatching { context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0L)) }.getOrNull()
        mutableStateOf(shouldShowOnboarding(
            hasExistingData = vm.store.firstLoginMs > 0L || vm.store.cookie.isNotBlank() || vm.store.qqMusicId.isNotBlank(),
            shownVersion = vm.store.onboardingShownVersion,
            lastLaunchedVersion = previousVersion,
            currentVersion = BuildConfig.VERSION_CODE,
            firstInstallTime = install?.firstInstallTime ?: 0L,
            lastUpdateTime = install?.lastUpdateTime ?: 0L,
        ))
    }
    LaunchedEffect(vm) { if (previousVersion < BuildConfig.VERSION_CODE) vm.store.lastLaunchedVersionCode = BuildConfig.VERSION_CODE }
    var theme by remember {
        mutableStateOf(ThemePreferences(
            reduceMotion = vm.store.reduceMotion,
            lightMode = vm.store.lightMode,
            accentArgb = vm.store.designAccentArgb,
            dynamicColor = vm.store.designDynamicColor,
            sharedPageMotion = vm.store.designSharedMotion,
        ))
    }
    val onTheme: (ThemePreferences) -> Unit = {
        theme = it
        vm.store.reduceMotion = it.reduceMotion
        vm.store.lightMode = it.lightMode
        vm.store.designAccentArgb = it.accentArgb
        vm.store.designDynamicColor = it.dynamicColor
        vm.store.designSharedMotion = it.sharedPageMotion
    }
    val config = LocalConfiguration.current
    val pad = isPadLayout(config.screenWidthDp.toFloat(), config.screenHeightDp.toFloat(), config.smallestScreenWidthDp.toFloat())
    val reduceMotion = theme.reduceMotion || rememberSystemReduceMotion()
    TokiMusicTheme(reduceMotion, theme.lightMode, theme.accentArgb, theme.dynamicColor, expressivePalette = true) {
        var area by rememberSaveable { mutableStateOf(MainArea.Home) }
        var librarySection by rememberSaveable { mutableStateOf(LibrarySection.Songs) }
        val stack = remember { mutableStateListOf<Page>().apply { if (openPlayerInitially) add(Page.Player) } }
        val page = stack.lastOrNull()
        var settingsInitial by rememberSaveable { mutableStateOf<String?>(null) }
        var searching by rememberSaveable { mutableStateOf(false) }
        var expanded by rememberSaveable { mutableStateOf(true) }
        val open: (Page) -> Unit = { next -> searching = false; if (stack.lastOrNull() != next) stack.add(next) }
        val back: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
        val switch: (MainArea) -> Unit = { area = it; stack.clear(); expanded = true }
        LaunchedEffect(openPlayerRequests) { openPlayerRequests?.collect { if (it) open(Page.Player) } }
        BackHandler(enabled = stack.isNotEmpty() && page != Page.Settings) { back() }
        val state by vm.player.state.collectAsState()
        val hazeAdapter = rememberHazeState() // Only existing secondary feature adapters need this parameter.
        var title by remember(page) { mutableStateOf("") }
        var followAction by remember(page) { mutableStateOf<Pair<Boolean, () -> Unit>?>(null) }
        var downloadStatus by remember { mutableStateOf<Pair<Playlist, Int>?>(null) }
        val openArtist: (Long) -> Unit = { open(Page.Artist(it)) }
        val openQqArtist: (String) -> Unit = { open(Page.Artist(0L, it)) }
        val openPlaylist: (Long) -> Unit = { open(Page.Playlist(it)) }
        val openAlbum: (Song) -> Unit = { song ->
            if (song.albumMid.isNotBlank()) open(Page.Album(0L, song.albumMid))
            else if (song.albumId > 0) open(Page.Album(song.albumId))
        }
        val nativeWordLyricKeys by vm.nativeWordLyricKeys.collectAsState()
        val verifiedDownloadKeys by vm.verifiedDownloadBadgeKeys.collectAsState(initial = emptySet())
        CompositionLocalProvider(
            LocalOpenSongAlbum provides openAlbum,
            LocalPopupBackdrop provides hazeAdapter,
            LocalNativeWordLyricKeys provides nativeWordLyricKeys,
            LocalVerifiedDownloadKeys provides verifiedDownloadKeys,
        ) {
        when (page) {
            Page.Settings -> ExpressiveSettings(vm, theme, onTheme, close = { settingsInitial = null; back() }, pad = pad, onPlayer = { open(Page.Player) }, initialDestination = settingsInitial)
            Page.Player -> ExpressivePlayer(vm, back, openArtist, openQqArtist, onAlbum = openAlbum, pad = pad, reduceMotion = reduceMotion)
            else -> Scaffold(
                // Native app bar, and a truly floating toolbar. There is no bottomBar slot or fixed navigation band.
                topBar = {
                    if (page == null) when(area) {
                        MainArea.Home -> ExpressiveHomeHeader(onSources = { settingsInitial = "Sources"; open(Page.Settings) }, onStats = { open(Page.Stats) }, onSettings = { open(Page.Settings) })
                        MainArea.Explore -> ExpressiveExploreHeader(onMix = { open(Page.Mix) }, onSettings = { open(Page.Settings) })
                        MainArea.Library -> ExpressiveLibraryHeader(librarySection, { librarySection = it }, onMix = { open(Page.Mix) }, onLocal = { open(Page.LibraryDetails(LibrarySection.Local)) }, onSettings = { open(Page.Settings) })
                    } else TopAppBar(
                        title = { Text(
                            if (page == null) (if (area == MainArea.Home) "MaterialMusic" else stringResource(area.label)) else title.ifBlank {
                                when (page) {
                                    Page.Mix -> stringResource(R.string.home_mix_title)
                                    Page.Stats -> stringResource(R.string.library_listening_time)
                                    Page.Level -> stringResource(R.string.library_music_level)
                                    is Page.Artist -> stringResource(R.string.app_artist)
                                    is Page.Album -> stringResource(R.string.app_album)
                                    is Page.Playlist -> stringResource(R.string.app_playlist)
                                    is Page.LibraryDetails -> stringResource(page.section.titleRes)
                                    else -> ""
                                }
                            },
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.headlineMediumEmphasized,
                        ) },
                        navigationIcon = {
                            if (page != null) IconButton(onClick = back) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                            }
                        },
                        actions = {
                            followAction?.let { action ->
                                IconButton(onClick = action.second) {
                                    Icon(if (action.first) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.player_favorite))
                                }
                            }
                            if (state.current != null) IconButton(onClick = { open(Page.Player) }) { Icon(Icons.Rounded.PlayCircle, stringResource(R.string.player_layout_page_title)) }
                            IconButton(onClick = { searching = true }) { Icon(Icons.Rounded.Search, stringResource(R.string.nav_search)) }
                            IconButton(onClick = { open(Page.Settings) }) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings_my)) }
                        },
                    )
                },
                floatingActionButtonPosition = FabPosition.Center,
                floatingActionButton = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveMiniPlayer(vm, onOpen = { open(Page.Player) })
                        if (page == null) {
                            Row(Modifier.fillMaxWidth(.94f).widthIn(max = 480.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (expanded) HorizontalFloatingToolbar(
                                    expanded = expanded,
                                    modifier = Modifier.weight(1f),
                                    colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                                        toolbarContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        toolbarContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                ) {
                                    MainArea.entries.forEach { item ->
                                        val icon = when(item) { MainArea.Home -> Icons.Rounded.Home; MainArea.Explore -> Icons.Rounded.Explore; MainArea.Library -> Icons.Rounded.LibraryMusic }
                                        FilledTonalIconToggleButton(checked = area == item, onCheckedChange = { switch(item) }, modifier = Modifier.weight(1f).height(54.dp), shapes = IconButtonDefaults.toggleableShapes()) {
                                            Icon(icon, stringResource(item.label), Modifier.size(27.dp))
                                        }
                                    }
                                }
                                if (!expanded) Spacer(Modifier.weight(1f))
                                FloatingActionButton(onClick = { if (expanded) searching = true else expanded = true }, modifier = Modifier.size(64.dp), shape = MaterialTheme.shapes.large, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                    Icon(if (expanded) Icons.Rounded.Search else Icons.Rounded.Menu, stringResource(if(expanded) R.string.nav_search else R.string.player_more), Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                },
            ) { insets ->
                val scrollModifier = with(FloatingToolbarDefaults) {
                    Modifier.fillMaxSize().padding(insets).floatingToolbarVerticalNestedScroll(
                        expanded = expanded, onExpand = { expanded = true }, onCollapse = { expanded = false },
                    )
                }
                Box(scrollModifier) {
                    when (val dest = page) {
                        null -> when (area) {
                            MainArea.Home -> DiscoveryHome(vm, openPlaylist, openMix = { open(Page.Mix) }, openLocal = { open(Page.LibraryDetails(LibrarySection.Local)) })
                            MainArea.Explore -> DiscoveryExplore(vm, openPlaylist, onMix = { open(Page.Mix) })
                            MainArea.Library -> ExpressiveLibrary(vm, openPlaylist, openArtist, openQqArtist, { open(Page.Album(it)) }, { open(Page.LibraryDetails(it)) }, { open(Page.Stats) }, { open(Page.Level) }, selection = librarySection)
                        }
                        is Page.Playlist -> ExpressivePlaylist(vm, dest.id, onTitle = { title = it }, onStatus = { p, count -> downloadStatus = p to count })
                        is Page.Artist -> ExpressiveArtist(vm, dest.id, dest.mid, onTitle = { title = it }, onAlbum = { open(Page.Album(it)) }, onQqAlbum = { open(Page.Album(0L, it)) })
                        is Page.Album -> ExpressiveAlbum(vm, dest.id, dest.mid, onTitle = { title = it }, onArtist = openArtist, onQqArtist = openQqArtist)
                        Page.Mix -> ExpressiveMix(vm, openArtist, openQqArtist)
                        Page.Stats -> ListeningStatsScreen(vm, 0.dp, 164.dp)
                        Page.Level -> LevelDetailScreen(vm, 0.dp, 164.dp)
                        is Page.LibraryDetails -> LibraryScreen(vm, 0.dp, 164.dp, onOpenSettings = { open(Page.Settings) }, onOpenPlaylist = openPlaylist, section = dest.section, onOpenSection = { open(Page.LibraryDetails(it)) }, onCloseSection = back, onOpenListeningStats = { open(Page.Stats) }, onOpenLevelDetail = { open(Page.Level) }, onOpenArtist = openArtist, onOpenAlbum = { open(Page.Album(it)) }, onOpenQqArtist = openQqArtist, pad = pad)
                        else -> Unit
                    }
                }
            }
        }
        }
        if (searching) SearchOverlay(vm, hazeAdapter, onDismiss = { searching = false }, onOpenPlaylist = openPlaylist, onOpenArtist = openArtist, onOpenQqArtist = openQqArtist)
        val actions by vm.songActions.collectAsState()
        val liked by vm.likedIds.collectAsState()
        val ownPlaylists by vm.myPlaylists.collectAsState()
        val profile by vm.profile.collectAsState()
        actions?.let { a ->
            ExpressiveSongActions(
                context = a, liked = a.song.id in liked,
                myPlaylists = groupPlaylists(ownPlaylists, profile?.uid ?: 0L)[PlaylistGroup.Created].orEmpty(),
                onDismiss = vm::closeSongActions, onToggleLike = { vm.toggleLike(a.song.id) },
                onAddToPlaylist = { vm.addSongToPlaylist(a.song, it); vm.closeSongActions() },
                onRemoveFromPlaylist = { a.playlistId?.let { vm.removeSongFromPlaylist(a.song, it) }; vm.closeSongActions() },
                onDownload = if (a.song.source in listOf(MusicSource.NETEASE, MusicSource.QQ)) ({ vm.downloadSong(a.song); vm.closeSongActions() }) else null,
                onOpenAlbum = if (a.song.albumId > 0L || a.song.albumMid.isNotBlank()) ({ vm.closeSongActions(); openAlbum(a.song) }) else null,
            )
        }
        downloadStatus?.let { (playlist, count) -> PlaylistDownloadStatusSheet(vm, playlist, count) { downloadStatus = null } }
        if (showOnboarding) ExpressiveOnboarding(
            vm.store.neteaseEnabled, vm.store.qqEnabled, theme.lightMode,
            onSourceChange = { netease, qq -> vm.setSourceEnabled(MusicSource.NETEASE, netease); vm.setSourceEnabled(MusicSource.QQ, qq) },
            onLightModeChange = { onTheme(theme.copy(lightMode = it)) },
            onFinish = { vm.store.onboardingShownVersion = BuildConfig.VERSION_CODE; showOnboarding = false },
        )
    }
}

@Composable
internal fun Artwork(url: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        if (url.isNotBlank()) AsyncImage(url, null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null) }
    }
}

@Composable
private fun ExpressiveLibrary(
    vm: AppViewModel, playlist: (Long) -> Unit, artist: (Long) -> Unit, qqArtist: (String) -> Unit,
    album: (Long) -> Unit, details: (LibrarySection) -> Unit, stats: () -> Unit, level: () -> Unit,
    selection: LibrarySection,
) {
    val tracks by vm.localTracks.collectAsState()
    val home by vm.home.collectAsState()
    val mine by vm.mine.collectAsState()
    val liked by vm.likedSongs.collectAsState()
    val playlists by vm.myPlaylists.collectAsState()
    val artists by vm.artists.collectAsState()
    val albums by vm.albums.collectAsState()
    val qq by vm.qqLibrary.collectAsState()
    LaunchedEffect(selection) {
        when (selection) {
            LibrarySection.Liked -> { vm.loadLikedSongs(); vm.loadQqLibrary() }
            LibrarySection.Artists -> { vm.loadArtists(); vm.loadQqLibrary() }
            LibrarySection.Albums -> vm.loadAlbums()
            LibrarySection.Songs, LibrarySection.Local -> { vm.refreshLocalTracks(); vm.scanLocalSongs() }
            else -> vm.loadQqLibrary()
        }
    }
    val songs = remember(tracks, home.localSongs, mine.recent, liked, qq) { (home.localSongs + vm.localTrackSongs() + mine.recent + liked + qq?.favSongs.orEmpty()).distinctBy { it.source to it.id } }
    var grid by rememberSaveable { mutableStateOf(false) }
    var sortByTitle by rememberSaveable { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 174.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = stats) { Text(stringResource(R.string.library_listening_time)) }
                FilledTonalButton(onClick = level) { Text(stringResource(R.string.library_music_level)) }
            }
        }
        when (selection) {
            LibrarySection.Songs, LibrarySection.Liked, LibrarySection.Local -> {
                val current = when (selection) { LibrarySection.Local -> (home.localSongs + vm.localTrackSongs()).distinctBy { it.source to it.id }; LibrarySection.Liked -> (liked + qq?.favSongs.orEmpty()).distinctBy { it.source to it.id }; else -> songs }
                val ordered = if (sortByTitle) current.sortedBy { it.name.lowercase() } else current
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val playable = rememberPlayable(ordered, vm).playable
                        FilledTonalButton(onClick = { vm.play(playable.shuffled(), 0) }, enabled = playable.isNotEmpty(), modifier = Modifier.heightIn(min = 46.dp)) {
                            Icon(Icons.Rounded.Shuffle, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.player_mode_shuffle), maxLines = 1)
                        }
                        Spacer(Modifier.weight(1f))
                        FilledTonalIconToggleButton(checked = sortByTitle, onCheckedChange = { sortByTitle = it }) { Icon(Icons.Rounded.Sort, stringResource(R.string.material_sort_title)) }
                        SingleChoiceSegmentedButtonRow {
                            SegmentedButton(selected = grid, onClick = { grid = true }, shape = SegmentedButtonDefaults.itemShape(0,2)) { Icon(Icons.Rounded.GridView, stringResource(R.string.material_grid)) }
                            SegmentedButton(selected = !grid, onClick = { grid = false }, shape = SegmentedButtonDefaults.itemShape(1,2)) { Icon(Icons.Rounded.ViewList, stringResource(R.string.material_list)) }
                        }
                    }
                }
                if (grid) items(ordered.chunked(2)) { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { song ->
                            Card(onClick = { val all = ordered.filter { vm.songBlockedLabel(it) == null }; val index = all.indexOf(song); if(index >= 0) vm.play(all,index) }, enabled = vm.songBlockedLabel(song) == null, modifier = Modifier.weight(1f)) {
                                Artwork(song.picUrl, Modifier.fillMaxWidth().aspectRatio(1f))
                                Text(song.name, Modifier.padding(8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMediumEmphasized)
                                IconButton(onClick = { vm.openSongActions(song) }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) }
                            }
                        }
                        if(group.size == 1) Spacer(Modifier.weight(1f))
                    }
                } else songRows(ordered, vm)
                item { TextButton(onClick = { details(selection) }) { Text(stringResource(R.string.player_more)) } }
                if (current.isEmpty()) item { Text(stringResource(if (selection == LibrarySection.Liked) R.string.library_no_liked else R.string.library_no_recent), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            LibrarySection.Playlists -> {
                items((playlists + qq?.playlists.orEmpty()).distinctBy { it.id }, key = { "playlist:${it.id}" }) { pl ->
                    Surface(onClick = { playlist(pl.id) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) { ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent), headlineContent = { Text(pl.name) }, supportingContent = { Text(stringResource(R.string.library_liked_count, pl.trackCount)) }, leadingContent = { Artwork(pl.coverUrl, Modifier.size(56.dp)) }) }
                }
                item { OutlinedButton(onClick = { details(selection) }) { Text(stringResource(R.string.player_more)) } }
            }
            LibrarySection.Artists -> {
                items((artists + qq?.followedArtists.orEmpty()).distinctBy { it.id to it.mid }, key = { "artist:${it.id}:${it.mid}" }) { a ->
                    Surface(onClick = { if (a.mid.isNotBlank()) qqArtist(a.mid) else artist(a.id) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) { ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent), headlineContent = { Text(a.name) }, leadingContent = { Artwork(a.picUrl, Modifier.size(56.dp)) }) }
                }
                item { OutlinedButton(onClick = { details(selection) }) { Text(stringResource(R.string.player_more)) } }
            }
            LibrarySection.Albums -> {
                items(albums, key = { "album:${it.id}" }) { a -> Surface(onClick = { album(a.id) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) { ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent), headlineContent = { Text(a.name) }, supportingContent = { Text(a.artistText) }, leadingContent = { Artwork(a.coverUrl, Modifier.size(56.dp)) }) } }
                item { OutlinedButton(onClick = { details(selection) }) { Text(stringResource(R.string.player_more)) } }
            }
        }
    }
}
}

private fun LazyListScope.songGroup(title: Int, input: List<Song>, vm: AppViewModel) {
    if (input.isEmpty()) return
    item { Text(stringResource(title), style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(top = 12.dp).semantics { heading() }) }
    songRows(input.distinctBy { it.source to it.id }, vm)
}
private fun LazyListScope.songRows(songs: List<Song>, vm: AppViewModel) {
    itemsIndexed(songs) { _, song ->
        val netease by vm.neteaseEnabled.collectAsState()
        val qq by vm.qqEnabled.collectAsState()
        val localKeys by vm.localKeys.collectAsState()
        val blocked = remember(song, netease, qq, localKeys) { vm.songBlockedLabel(song) }
        Surface(onClick = {
            val available = songs.filter { vm.songBlockedLabel(it) == null }
            val index = available.indexOfFirst { it.source == song.source && it.id == song.id }
            if (index >= 0) vm.play(available, index)
        }, enabled = blocked == null, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                headlineContent = { Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLargeEmphasized) },
                supportingContent = { Text(blocked ?: song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Artwork(song.picUrl, Modifier.size(56.dp)) },
                trailingContent = { FilledTonalIconButton(onClick = { vm.openSongActions(song) }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) } },
            )
        }
    }
}
