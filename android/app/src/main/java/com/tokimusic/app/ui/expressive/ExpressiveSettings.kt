@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import com.tokimusic.app.ui.components.Avatar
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
internal fun ExpressiveSettings(vm: AppViewModel, theme: ThemePreferences, onTheme: (ThemePreferences) -> Unit, close: () -> Unit, pad: Boolean, onPlayer: () -> Unit, initialDestination: String? = null) {
    var details by rememberSaveable(initialDestination) { mutableStateOf(initialDestination) }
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
    val avatar by vm.customAvatarPath.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp)) {
                FilledTonalIconButton(onClick = close, modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), Modifier.size(26.dp)) }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = { ExpressiveMiniPlayer(vm, onPlayer) },
    ) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.material_settings_title), style = MaterialTheme.typography.displayMediumEmphasized, modifier = Modifier.padding(bottom = 14.dp).semantics { heading() })
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), shape = CircleShape, singleLine = true,
                    placeholder = { Text(stringResource(R.string.material_settings_search)) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = if(query.isNotBlank()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, stringResource(R.string.search_clear)) } }) else null,
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh, unfocusedBorderColor = Color.Transparent))
            }
            if(query.isBlank()) item {
                Card(onClick = { details = "Profile" }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    ListItem(
                        modifier = Modifier.padding(vertical = 12.dp),
                        headlineContent = { Text(name.takeIf { it.isNotBlank() } ?: profile?.nickname ?: stringResource(R.string.settings_not_logged_in), style = MaterialTheme.typography.headlineSmallEmphasized) },
                        supportingContent = { Text(stringResource(R.string.settings_account), style = MaterialTheme.typography.bodyLarge) },
                        leadingContent = { if(avatar.isNotBlank() || profile?.avatarUrl?.isNotBlank() == true) Avatar(avatar.ifBlank { profile?.avatarUrl.orEmpty() }, 62) else Icon(Icons.Rounded.AccountCircle, null, Modifier.size(62.dp)) },
                        trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
            val all = groups.flatten() + SettingsDestination("About", R.string.settings_about_page, R.string.settings_general_desc, Icons.Rounded.Info)
            item {
                val matched = all.filter { d -> stringResource(d.label).contains(query, true) || stringResource(d.description).contains(query, true) }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    matched.forEachIndexed { index, destination ->
                        val shape = RoundedCornerShape(topStart = if(index == 0) 28.dp else 5.dp, topEnd = if(index == 0) 28.dp else 5.dp, bottomStart = if(index == matched.lastIndex) 28.dp else 5.dp, bottomEnd = if(index == matched.lastIndex) 28.dp else 5.dp)
                        Surface(onClick = { details = destination.key }, shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            val role = index % 3
                            val iconBack = when(role) { 0 -> MaterialTheme.colorScheme.primaryContainer; 1 -> MaterialTheme.colorScheme.secondaryContainer; else -> MaterialTheme.colorScheme.tertiaryContainer }
                            val iconFront = when(role) { 0 -> MaterialTheme.colorScheme.onPrimaryContainer; 1 -> MaterialTheme.colorScheme.onSecondaryContainer; else -> MaterialTheme.colorScheme.onTertiaryContainer }
                            ListItem(
                                modifier = Modifier.heightIn(min = 90.dp),
                                headlineContent = { Text(stringResource(destination.label), style = MaterialTheme.typography.titleLargeEmphasized) },
                                supportingContent = { Text(stringResource(destination.description), style = MaterialTheme.typography.bodyMedium) },
                                leadingContent = {
                                    Surface(Modifier.size(56.dp), shape = CircleShape, color = iconBack, contentColor = iconFront) { Box(contentAlignment = Alignment.Center) { Icon(destination.icon, null, Modifier.size(27.dp)) } }
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    if(matched.isEmpty()) Text(stringResource(R.string.search_no_results), Modifier.padding(16.dp))
                }
            }
        }
    }
}
