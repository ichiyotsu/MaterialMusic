package com.tokimusic.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import com.tokimusic.app.data.api.LtUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.api.buildLtShareLink
import com.tokimusic.app.data.api.parseLtInvite
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.ExpressiveActionHeight
import com.tokimusic.app.ui.components.ExpressiveActionShape
import com.tokimusic.app.ui.components.TokiFloatingGlassSheet
import com.tokimusic.app.ui.components.reportFloatingSheetContentHeight
import com.tokimusic.app.ui.components.TokiSettingsCard
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.first

@Composable
fun ListenTogetherPanel(
    vm: AppViewModel,
    pad: Boolean,
    hazeState: HazeState? = null,
    coverColors: CoverColors? = null,
    onDismiss: () -> Unit,
) {
    val lt by vm.listenTogetherState.collectAsState()
    val profile by vm.profile.collectAsState()
    val playerState by vm.player.state.collectAsState()
    val enabled by vm.neteaseEnabled.collectAsState()
    val uid = profile?.uid?.takeIf { enabled && it > 0 }
    val lightMode = !LocalDarkTheme.current
    var invitation by rememberSaveable(uid) { mutableStateOf("") }
    var friends by remember(uid) { mutableStateOf<List<LtUser>?>(null) }
    var failed by remember(uid) { mutableStateOf(false) }
    var retry by remember(uid) { mutableStateOf(0) }
    var shown by remember(uid) { mutableStateOf(12) }
    var pending by remember(uid) { mutableStateOf<Long?>(null) }
    var sent by remember(uid) { mutableStateOf<Set<Long>>(emptySet()) }
    var sendError by remember(uid) { mutableStateOf<Long?>(null) }
    val currentSong = playerState.queue.getOrNull(playerState.index)
    val shareSongId = if (currentSong?.source == MusicSource.NETEASE) currentSong.id else 0L
    val canInvite = uid != null && (!lt.inRoom || lt.isHost)
    fun activeAccount(account: Long) =
        vm.neteaseEnabled.value && vm.profile.value?.uid == account
    LaunchedEffect(uid, retry, canInvite) {
        if (uid == null || !canInvite || friends != null) return@LaunchedEffect
        failed = false
        try {
            val loaded = vm.api.listenTogetherFriends(uid)
            currentCoroutineContext().ensureActive()
            if (activeAccount(uid)) friends = loaded.filter { it.userId > 0 && it.userId != uid }.distinctBy { it.userId }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (activeAccount(uid)) failed = true
        }
    }
    LaunchedEffect(uid, pending) {
        val account = uid ?: return@LaunchedEffect
        val friend = pending ?: return@LaunchedEffect
        try {
            if (!activeAccount(account)) return@LaunchedEffect
            val before = vm.listenTogetherState.value
            if (!before.inRoom && !before.busy) vm.listenTogether.create()
            val room = vm.listenTogetherState.first { !it.busy }
            currentCoroutineContext().ensureActive()
            if (!activeAccount(account) || !room.inRoom || !room.isHost ||
                room.roomId.isBlank() || room.inviterId != account
            ) {
                if (activeAccount(account)) sendError = friend
                return@LaunchedEffect
            }
            vm.api.listenTogetherSendInvite(friend, buildLtShareLink(shareSongId, room.roomId, room.inviterId))
            currentCoroutineContext().ensureActive()
            if (activeAccount(account)) sent = sent + friend
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (activeAccount(account)) sendError = friend
        } finally {
            if (activeAccount(account)) pending = null
        }
    }
    TokiFloatingGlassSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        coverColors = coverColors,
        pageTint = coverColors?.let { detailCoverThemeFor(it, lightMode = lightMode).container },
        initiallyExpanded = true,
        quickEntrance = true,
    ) {
        Column(
            Modifier.weight(1f, fill = false)
                .align(Alignment.CenterHorizontally)
                .then(if (pad) Modifier.widthIn(max = 640.dp) else Modifier)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .reportFloatingSheetContentHeight()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokiText(
                    stringResource(R.string.player_listen_together),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (lt.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            Spacer(Modifier.height(8.dp))
            TokiSettingsCard(horizontalMargin = 0.dp) {
                if (uid == null) {
                    TokiText(stringResource(if (enabled) R.string.msg_login_netease_first else R.string.lt_friend_source_disabled))
                }
                if (canInvite) {
                    TokiText(stringResource(R.string.lt_friend_picker_title), style = MaterialTheme.typography.titleMedium)
                    TokiText(stringResource(R.string.lt_friend_picker_hint), style = MaterialTheme.typography.bodySmall)
                    val contacts = friends
                    when {
                        failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                            TokiText(stringResource(R.string.lt_friend_load_failed), Modifier.weight(1f))
                            TextButton(onClick = { retry++ }) { TokiText(stringResource(R.string.lt_friend_retry)) }
                        }
                        contacts == null -> CircularProgressIndicator(Modifier.padding(8.dp).size(22.dp), strokeWidth = 2.dp)
                        contacts.isEmpty() -> TokiText(stringResource(R.string.lt_friend_empty), Modifier.padding(vertical = 8.dp))
                        else -> {
                            contacts.take(shown).forEach { friend ->
                                val name = friend.nickname.ifBlank { friend.userId.toString() }
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = pending == null && !lt.busy && friend.userId !in sent, role = Role.Button) {
                                            sendError = null
                                            pending = friend.userId
                                        }.padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(40.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                        TokiText(name.take(1), color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        if (friend.avatarUrl.isNotBlank()) {
                                            AsyncImage(friend.avatarUrl, null, Modifier.size(40.dp), contentScale = ContentScale.Crop)
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    TokiText(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (pending == friend.userId) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    else if (friend.userId in sent) TokiText(stringResource(R.string.lt_friend_sent))
                                    else if (sendError == friend.userId) TokiText(stringResource(R.string.lt_friend_send_failed), color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (shown < contacts.size) TextButton(onClick = { shown += 12 }) {
                                TokiText(stringResource(R.string.lt_friend_more))
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                if (!lt.inRoom && uid != null) {
                    TokiText(stringResource(R.string.lt_join_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val parsed = remember(invitation) { parseLtInvite(invitation) }
                    val validInvite = parsed?.first?.isNotBlank() == true && (parsed?.second ?: 0L) > 0
                    OutlinedTextField(
                        value = invitation,
                        onValueChange = { invitation = it },
                        label = { TokiText(stringResource(R.string.lt_invite_link_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = { vm.listenTogether.join(invitation, "") },
                        enabled = !lt.busy && pending == null && validInvite,
                        modifier = Modifier.fillMaxWidth().height(ExpressiveActionHeight),
                        shape = ExpressiveActionShape,
                    ) {
                        TokiText(stringResource(R.string.lt_join))
                    }
                }
                if (lt.inRoom) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TokiText(
                            stringResource(if (lt.isHost) R.string.lt_role_host else R.string.lt_role_guest),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.width(12.dp))
                        TokiText(
                            stringResource(R.string.lt_room_code) + "：" + lt.roomId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!lt.isHost && lt.roomSongName != null) {
                        TokiText(
                            stringResource(R.string.lt_syncing_song, lt.roomSongName!!),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    TokiText(stringResource(R.string.lt_members), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (lt.users.isEmpty()) {
                        TokiText(
                            stringResource(R.string.lt_members_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (user in lt.users) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        user.avatarUrl, user.nickname,
                                        Modifier.size(36.dp).clip(CircleShape),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    TokiText(user.nickname, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = { vm.listenTogether.leave(); onDismiss() },
                        enabled = pending == null && !lt.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TokiText(
                            stringResource(if (lt.isHost) R.string.lt_end else R.string.lt_leave),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
