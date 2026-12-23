package com.tokimusic.app.ui.search

import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.PadPopupWidthFraction
import com.tokimusic.app.ui.components.PopupCornerRadius
import com.tokimusic.app.ui.components.PopupEdgeInset
import com.tokimusic.app.ui.components.usePadPopupRegion
import com.tokimusic.app.ui.components.TokiGlassDropdown
import com.tokimusic.app.ui.components.dropdownRegionInWindow
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchOverlay(
    vm: AppViewModel,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val home by vm.home.collectAsState()
    var submitted by remember { mutableStateOf<SearchHistoryEntry?>(null) }
    val history = remember(submitted) { vm.readSearchHistory() }
    val query = androidx.compose.foundation.text.input.rememberTextFieldState()
    var filter by rememberSaveable { mutableStateOf(history.firstOrNull()?.filter ?: SearchFilter.Songs) }
    var optionsOpen by remember { mutableStateOf(false) }
    val state = androidx.compose.material3.rememberSearchBarState(
        initialValue = androidx.compose.material3.SearchBarValue.Expanded,
    )
    val focus = remember { FocusRequester() }
    val submit: (SearchHistoryEntry) -> Unit = { entry ->
        if (entry.query.isNotBlank() && !home.localMode) {
            val clean = entry.copy(query = entry.query.trim())
            query.edit { replace(0, length, clean.query) }
            filter = clean.filter
            submitted = clean
            vm.submitSearch(clean)
        }
    }
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == androidx.compose.material3.SearchBarValue.Collapsed) onDismiss()
    }
    androidx.compose.material3.ExpandedFullScreenSearchBar(
        state = state,
        inputField = {
            val keyboard = LocalSoftwareKeyboardController.current
            androidx.compose.material3.SearchBarDefaults.InputField(
                textFieldState = query,
                searchBarState = state,
                onSearch = { submit(SearchHistoryEntry(it, filter)); keyboard?.hide() },
                modifier = Modifier.focusRequester(focus),
                enabled = !home.localMode,
                placeholder = { androidx.compose.material3.Text(stringResource(if (home.localMode) R.string.search_hint_local_mode else filter.hintRes())) },
                leadingIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_close))
                    }
                },
                trailingIcon = {
                    Row {
                        if (query.text.isNotEmpty()) IconButton(onClick = { query.edit { replace(0, length, "") } }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_clear))
                        }
                        IconButton(onClick = { submit(SearchHistoryEntry(query.text.toString(), filter)); keyboard?.hide() },
                            enabled = query.text.isNotBlank() && !home.localMode) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.nav_search))
                        }
                        Box {
                            IconButton(onClick = { optionsOpen = true }, enabled = !home.localMode) {
                                Icon(Icons.Rounded.ExpandMore, contentDescription = stringResource(R.string.search_options))
                            }
                            androidx.compose.material3.DropdownMenu(expanded = optionsOpen, onDismissRequest = { optionsOpen = false }) {
                                listOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Lyrics, SearchFilter.Playlists).forEach { item ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { androidx.compose.material3.Text(stringResource(item.labelRes)) },
                                        onClick = { filter = item; optionsOpen = false },
                                        leadingIcon = { Icon(item.icon(), contentDescription = null) },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
    ) {
        val keyboard = LocalSoftwareKeyboardController.current
        val request = submitted
        if (request != null) {
            SearchResultsPage(vm, request.query, request.filter, 0.dp, 0.dp,
                onEdit = { focus.requestFocus(); keyboard?.show() },
                onOpenPlaylist = onOpenPlaylist, onOpenArtist = onOpenArtist,
                onOpenQqArtist = onOpenQqArtist, showQueryHeader = false)
        } else if (history.isNotEmpty()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                androidx.compose.material3.Text(stringResource(R.string.search_history),
                    style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(16.dp))
                history.forEach { entry ->
                    androidx.compose.material3.ListItem(
                        onClick = { submit(entry); keyboard?.hide() },
                        enabled = !home.localMode,
                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                        trailingContent = { androidx.compose.material3.Text(stringResource(entry.filter.labelRes)) },
                    ) { androidx.compose.material3.Text(entry.query, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

private fun SearchFilter.hintRes() = when (this) {
    SearchFilter.Songs -> R.string.search_hint_songs
    SearchFilter.Playlists -> R.string.search_hint_playlists
    SearchFilter.Artists -> R.string.search_hint_artists
    SearchFilter.Lyrics -> R.string.search_hint_lyrics
}
