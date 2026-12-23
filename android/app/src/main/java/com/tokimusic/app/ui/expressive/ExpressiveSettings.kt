@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.settings.SettingsPage
import com.tokimusic.app.ui.theme.ThemePreferences

private data class SettingsDestination(val key: String, val label: Int, val description: Int, val icon: ImageVector)
@Composable
internal fun ExpressiveSettings(vm: AppViewModel, theme: ThemePreferences, onTheme: (ThemePreferences) -> Unit, close: () -> Unit, pad: Boolean) {
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    val profile by vm.profile.collectAsState()
    val name by vm.customDisplayName.collectAsState()
    val selected = details
    if (selected != null) {
        // Existing account/source/profile and storage forms remain fully operational,
        // but are now reached through an independent native landing and native top bar.
        SettingsPage(vm, theme, onTheme, onClose = { details = null }, pad = pad, active = true, initialSection = selected.takeUnless { it == "Profile" }, expressiveRoot = true)
        return
    }
    BackHandler(onBack = close)
    val groups = listOf(
        listOf(
            SettingsDestination("Sources", R.string.settings_sources, R.string.settings_login_hint_qr, Icons.Rounded.Storage),
            SettingsDestination("Playback", R.string.settings_playback_page, R.string.settings_audio_desc, Icons.Rounded.PlayCircleOutline),
            SettingsDestination("StatusBarLyrics", R.string.settings_floating_lyrics, R.string.settings_lyrics_desc, Icons.Rounded.Lyrics),
            SettingsDestination("Personalize", R.string.settings_design, R.string.settings_design_desc, Icons.Rounded.Palette),
        ),
        listOf(
            SettingsDestination("General", R.string.settings_general, R.string.settings_general_desc, Icons.Rounded.Settings),
            SettingsDestination("Storage", R.string.settings_storage, R.string.settings_storage_desc, Icons.Rounded.Save),
            SettingsDestination("Account", R.string.settings_account, R.string.settings_account_desc, Icons.Rounded.PersonOutline),
        ),
    )
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_my)) }, navigationIcon = {
        IconButton(onClick = close) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back)) }
    }) }) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ElevatedCard(onClick = { details = "Profile" }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(name.takeIf { it.isNotBlank() } ?: profile?.nickname ?: stringResource(R.string.settings_not_logged_in), style = MaterialTheme.typography.titleLarge) },
                        supportingContent = { Text(stringResource(R.string.settings_account)) },
                        leadingContent = { Icon(Icons.Rounded.AccountCircle, null, Modifier.size(44.dp)) },
                        trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
            groups.forEach { group ->
                item {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            group.forEach { destination ->
                                Surface(onClick = { details = destination.key }, color = Color.Transparent) {
                                    ListItem(
                                        headlineContent = { Text(stringResource(destination.label)) },
                                        supportingContent = { Text(stringResource(destination.description)) },
                                        leadingContent = { Icon(destination.icon, null) },
                                        trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                ElevatedCard(onClick = { details = "About" }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(headlineContent = { Text(stringResource(R.string.settings_about_page)) }, leadingContent = { Icon(Icons.Rounded.Info, null) }, trailingContent = { Icon(Icons.Rounded.ChevronRight, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }
        }
    }
}
