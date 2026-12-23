@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.library.LibrarySection

@Composable
internal fun ExpressiveHomeHeader(onSources: () -> Unit, onStats: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.weight(1f, fill = false)) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Rounded.MusicNote, null, Modifier.size(22.dp))
                Text("MaterialMusic", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMediumEmphasized)
            }
        }
        Spacer(Modifier.weight(1f))
        HeaderAction(Icons.Rounded.Cloud, stringResource(R.string.settings_sources), onSources)
        HeaderAction(Icons.Rounded.CalendarMonth, stringResource(R.string.library_listening_time), onStats)
        HeaderAction(Icons.Rounded.Settings, stringResource(R.string.settings_my), onSettings)
    }
}

@Composable
internal fun ExpressiveExploreHeader(onMix: () -> Unit, onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.nav_explore), Modifier.weight(1f).semantics { heading() }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.displaySmallEmphasized)
            HeaderAction(Icons.Rounded.AutoAwesome, stringResource(R.string.home_mix_title), onMix, tonal = true)
            HeaderAction(Icons.Rounded.Settings, stringResource(R.string.settings_my), onSettings, tonal = true)
        }
    }
}

private fun libraryIcon(section: LibrarySection): ImageVector = when(section) {
    LibrarySection.Songs -> Icons.Rounded.MusicNote
    LibrarySection.Playlists -> Icons.Rounded.QueueMusic
    LibrarySection.Artists -> Icons.Rounded.Person
    LibrarySection.Albums -> Icons.Rounded.Album
    LibrarySection.Local -> Icons.Rounded.FolderOpen
    LibrarySection.Liked -> Icons.Rounded.Favorite
}
@Composable
internal fun ExpressiveLibraryHeader(section: LibrarySection, onSection: (LibrarySection) -> Unit, onMix: () -> Unit, onLocal: () -> Unit, onSettings: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SplitButtonLayout(
                        leadingButton = {
                            SplitButtonDefaults.TonalLeadingButton(onClick = { menu = true }, modifier = Modifier.heightIn(min = 52.dp)) {
                                Icon(libraryIcon(section), null, Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(section.titleRes), style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        trailingButton = {
                            SplitButtonDefaults.TonalTrailingButton(checked = menu, onCheckedChange = { menu = it }, modifier = Modifier.heightIn(min = 52.dp)) {
                                Icon(Icons.Rounded.ExpandMore, stringResource(R.string.search_options))
                            }
                        },
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        LibrarySection.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(stringResource(option.titleRes)) }, leadingIcon = { Icon(libraryIcon(option), null) }, onClick = { onSection(option); menu = false })
                        }
                    }
                }
                HeaderAction(Icons.Rounded.AutoAwesome, stringResource(R.string.home_mix_title), onMix, tonal = true)
                HeaderAction(Icons.Rounded.Download, stringResource(R.string.library_local), onLocal, tonal = true)
                HeaderAction(Icons.Rounded.Settings, stringResource(R.string.settings_my), onSettings, tonal = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                LibrarySection.entries.forEach { item ->
                    Surface(shape = CircleShape, color = if (section == item) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .28f), modifier = Modifier.padding(horizontal = 3.dp).width(if (section == item) 22.dp else 9.dp).height(4.dp)) {}
                }
            }
        }
    }
}

@Composable
private fun HeaderAction(icon: ImageVector, label: String, onClick: () -> Unit, tonal: Boolean = false) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = if(tonal) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Icon(icon, label, Modifier.size(22.dp))
    }
}

@Composable
internal fun ExpressiveMiniPlayer(vm: AppViewModel, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val state by vm.player.state.collectAsState()
    val song = state.current ?: return
    ExpressiveArtworkTheme(song.id, song.picUrl) {
        Surface(onClick = onOpen, modifier = modifier.fillMaxWidth(.94f).widthIn(max = 520.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
            Row(Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(Modifier.size(46.dp), shape = CircleShape) { Artwork(song.picUrl, Modifier.fillMaxSize()) }
                Column(Modifier.weight(1f)) {
                    Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmallEmphasized)
                }
                FilledTonalIconButton(onClick = vm.player::previous, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.player_prev)) }
                FilledIconToggleButton(checked = state.isPlaying, onCheckedChange = { vm.player.toggle() }, modifier = Modifier.size(48.dp), shapes = IconButtonDefaults.toggleableShapes(shape = CircleShape, checkedShape = MaterialTheme.shapes.medium, pressedShape = MaterialTheme.shapes.small)) {
                    Icon(if(state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if(state.isPlaying) R.string.common_pause else R.string.common_play))
                }
                FilledTonalIconButton(onClick = vm.player::next, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.player_next)) }
            }
        }
    }
}
