package com.tokimusic.app.player

import com.tokimusic.app.R
import com.tokimusic.app.data.AppStrings
import com.tokimusic.app.data.api.ApiException
import com.tokimusic.app.data.api.LtUser
import com.tokimusic.app.data.api.NeteaseApi
import com.tokimusic.app.data.api.apiErrorText
import com.tokimusic.app.data.api.parseLtInvite
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Small player boundary: distinguishes requested playback from audible playback. */
internal class LtPlayback(
    val snapshot: () -> PlayerState,
    val currentPosition: () -> Long,
    val playbackRequested: () -> Boolean,
    val seekTo: (Long) -> Unit,
    val setPlaybackRequested: (Boolean) -> Unit,
)

/**
 * 一起听会话控制器（本轮 0146）。同步是叠加在现有播放器之上的一层：
 * 访客的歌曲查找和播放准备都位于房间协程内；退出即撤销在途工作。
 *
 * 机制（全部出自上游 module/listentogether_* 与官方主机参考页）：
 * - 房主：1 秒监视本地播放快照，变化经 decideHostPublish 翻译成
 *   play/command/report（GOTO/PLAY/PAUSE/seek）与 sync/list REPLACE；
 *   每 10 秒 heartbeat 发布当前 songId/playStatus/progress（毫秒）。
 *   只发布 NeteaseMusic 源歌曲，非网易云歌曲在房期间不外发。
 * - 访客：每 3 秒 room/check 取房间播放状态（响应形状上游未给，
 *   解析是防御式多路径，见 ListenTogether.kt），经 decideGuestFollow
 *   跟随切歌 / 对齐播放态 / 进度（容差 2.5 秒）；每 15 秒刷新一次
 *   sync/playlist/get 的房间列表作为本地队列。访客不发心跳——上游
 *   没有访客上报播放状态的语义证据，访客在房靠 accept + status。
 * - 双方：每 15 秒 status/get 巡查在房状态（响应形状见参考页），
 *   服务端确认不在房才解散本地会话；网络失败只跳过本轮，不误散房。
 * - 结束/退出：上游只有 end/v2 一条路，房主「结束」与访客「退出」
 *   都走它；本地先脱离（停循环、清状态），请求失败如实报原因。
 */
class ListenTogetherController internal constructor(
    private val scope: CoroutineScope,
    private val api: NeteaseApi,
    private val player: LtPlayback,
    private val myUid: () -> Long?,
    private val playSongs: suspend (songs: List<Song>, index: Int, playing: Boolean, position: () -> Long) -> Boolean,
    private val showMessage: (String) -> Unit,
) {
    constructor(
        scope: CoroutineScope,
        api: NeteaseApi,
        player: PlayerController,
        myUid: () -> Long?,
        playSongs: suspend (List<Song>, Int, Boolean, () -> Long) -> Boolean,
        showMessage: (String) -> Unit,
    ) : this(
        scope, api, LtPlayback(
            { player.state.value }, player::currentPosition, player::playbackRequested,
            player::seekTo, player::setPlaybackRequested,
        ), myUid, playSongs, showMessage,
    )

    data class UiState(
        val inRoom: Boolean = false,
        val isHost: Boolean = false,
        val roomId: String = "",
        val inviterId: Long = 0,
        val users: List<LtUser> = emptyList(),
        val busy: Boolean = false,
        /** 访客视角：房间当前同步的歌曲名（本地解析到才有）。 */
        val roomSongName: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    /** 播放指令与列表同步共用一个递增序号（参考页 clientSeq 同款）。 */
    private var clientSeq = 1L
    private var loopsJob: Job? = null
    private var guestQueue: List<Song> = emptyList()

    // Duration comparisons should not jump when the device's wall clock changes.
    private fun elapsedMs() = System.nanoTime() / 1_000_000

    private suspend fun <T> request(block: suspend () -> T): T? = try {
        block().also { currentCoroutineContext().ensureActive() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        currentCoroutineContext().ensureActive()
        null
    }

    private fun text(resId: Int, fallback: String, vararg args: Any): String =
        AppStrings.getOrFallback(resId, fallback, *args)

    private fun failText(e: Exception): String =
        if (e is ApiException) apiErrorText(e)
        else text(R.string.lt_failed_reason, "一起听失败：%1\$s", e.message ?: "")

    fun create() {
        val uid = myUid() ?: run {
            showMessage(text(R.string.msg_login_netease_first, "请先登录 NeteaseMusic")); return
        }
        if (_state.value.inRoom || _state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        scope.launch {
            try {
                val roomId = api.listenTogetherCreate()
                _state.value = UiState(inRoom = true, isHost = true, roomId = roomId, inviterId = uid)
                showMessage(text(R.string.lt_room_created, "一起听房间已创建"))
                startLoops()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState()
                showMessage(failText(e))
            }
        }
    }

    fun join(roomInput: String, inviterInput: String) {
        if (myUid() == null) {
            showMessage(text(R.string.msg_login_netease_first, "请先登录 NeteaseMusic")); return
        }
        if (_state.value.inRoom || _state.value.busy) return
        val parsed = parseLtInvite(roomInput)
        val roomId = parsed?.first ?: roomInput.trim()
        val inviterId = parsed?.second ?: inviterInput.trim().toLongOrNull()
        if (roomId.isBlank() || inviterId == null || inviterId <= 0) {
            showMessage(text(R.string.lt_invite_incomplete, "邀请信息不完整：需要房间码和邀请人 ID")); return
        }
        _state.value = _state.value.copy(busy = true)
        scope.launch {
            try {
                api.listenTogetherAccept(roomId, inviterId)
                _state.value = UiState(inRoom = true, isHost = false, roomId = roomId, inviterId = inviterId)
                showMessage(text(R.string.lt_room_joined, "已加入一起听"))
                startLoops()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState()
                showMessage(failText(e))
            }
        }
    }

    /** 退出（访客）/ 结束（房主）：本地先脱离，end/v2 失败如实上报。 */
    fun leave() {
        val s = _state.value
        if (!s.inRoom) return
        stopLoops()
        _state.value = UiState()
        guestQueue = emptyList()
        scope.launch {
            try {
                if (!api.listenTogetherEnd(s.roomId)) {
                    showMessage(text(R.string.lt_end_unconfirmed, "结束房间未获服务端确认，房间可能仍在"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(failText(e))
            }
        }
    }

    fun release() {
        stopLoops()
    }

    private fun startLoops() {
        stopLoops()
        val s = _state.value
        if (!s.inRoom) return
        loopsJob = scope.launch {
            launch { statusLoop() }
            if (s.isHost) launch { hostLoop(s.roomId) } else launch { guestLoop(s.roomId) }
        }
    }

    private fun stopLoops() {
        loopsJob?.cancel()
        loopsJob = null
    }

    private fun dissolve() {
        stopLoops()
        _state.value = UiState()
        guestQueue = emptyList()
        showMessage(text(R.string.lt_room_ended, "一起听已结束"))
    }

    /** 在房巡查（双方）：只有服务端明确回「不在房」才解散。 */
    private suspend fun statusLoop() {
        while (true) {
            delay(15_000)
            val st = request { api.listenTogetherStatus() } ?: continue
            if (!st.confirmed) continue
            if (!st.inRoom) {
                dissolve()
                return
            }
            val cur = _state.value
            if (cur.inRoom && st.users.isNotEmpty()) {
                _state.value = cur.copy(users = st.users)
            }
        }
    }

    private fun hostSnapshot(): LtHostSnapshot {
        val st = player.snapshot()
        val song = st.queue.getOrNull(st.index)
        return if (song != null && song.source == MusicSource.NETEASE) {
            LtHostSnapshot(
                songId = song.id,
                playing = st.isPlaying,
                positionMs = player.currentPosition(),
                queueIds = st.queue.filter { it.source == MusicSource.NETEASE }.map { it.id },
            )
        } else {
            LtHostSnapshot(songId = -1, playing = false, positionMs = 0, queueIds = emptyList())
        }
    }

    private suspend fun hostLoop(roomId: String) {
        var prev: LtHostSnapshot? = null
        var prevAtMs = 0L
        var lastHeartbeatAtMs = 0L
        while (true) {
            val nowMs = elapsedMs()
            val snap = hostSnapshot()
            val actions = decideHostPublish(prev, snap, prevAtMs, nowMs, lastHeartbeatAtMs)
            for (action in actions) {
                val ok = request {
                    when (action) {
                        is LtHostAction.PlayCommand -> api.listenTogetherPlayCommand(
                            roomId, action.commandType, action.playing, action.progressMs,
                            action.formerSongId, action.targetSongId, clientSeq++,
                        )
                        is LtHostAction.SyncList -> api.listenTogetherSyncList(
                            roomId, myUid() ?: 0L, clientSeq++, action.displayIds,
                        )
                        is LtHostAction.Heartbeat -> api.listenTogetherHeartbeat(
                            roomId, action.songId, action.playing, action.progressMs,
                        )
                    }
                } != null
                if (ok && action is LtHostAction.Heartbeat) lastHeartbeatAtMs = nowMs
            }
            prev = snap
            prevAtMs = nowMs
            delay(1_000)
        }
    }

    private suspend fun guestLoop(roomId: String) {
        // Try the complete queue first, but do not let a stalled list block playback.
        withTimeoutOrNull(3_000) { refreshGuestPlaylist(roomId) }
        var lastQueueRefreshAt = elapsedMs()
        pollGuestOnce(roomId)
        while (true) {
            delay(3_000)
            pollGuestOnce(roomId)
            if (elapsedMs() - lastQueueRefreshAt >= 15_000) {
                lastQueueRefreshAt = elapsedMs()
                withTimeoutOrNull(3_000) { refreshGuestPlaylist(roomId) }
            }
        }
    }

    private suspend fun pollGuestOnce(roomId: String) {
        val check = request { api.listenTogetherRoomCheck(roomId) } ?: return
        if (check.users.isNotEmpty()) _state.value = _state.value.copy(users = check.users)
        val remote = LtRemoteState(check.playState ?: return, elapsedMs())

        val local = player.snapshot()
        val localSongId = neteaseRoomSongId(local.queue.getOrNull(local.index))
        for (action in decideGuestFollow(
            remote = remote,
            localSongId = localSongId,
            localPlaying = player.playbackRequested(),
            localPositionMs = player.currentPosition(),
            nowMs = elapsedMs(),
        )) {
            when (action) {
                is LtFollowAction.SwitchSong -> {
                    val idx = guestQueue.indexOfFirst { neteaseRoomSongId(it) == action.songId }
                    val queue = if (idx >= 0) guestQueue else {
                        val songs = request { api.songDetail(listOf(action.songId)) } ?: return
                        val match = songs.firstOrNull { neteaseRoomSongId(it) == action.songId } ?: return
                        listOf(match)
                    }
                    val index = idx.coerceAtLeast(0)
                    val switched = playSongs(queue, index, action.playing) {
                        expectedRemotePosition(remote, elapsedMs())
                    }
                    currentCoroutineContext().ensureActive()
                    if (switched) _state.value = _state.value.copy(roomSongName = queue[index].name)
                }
                is LtFollowAction.SeekTo -> player.seekTo(action.positionMs)
                is LtFollowAction.SetPlaying -> player.setPlaybackRequested(action.playing)
            }
        }
    }

    private suspend fun refreshGuestPlaylist(roomId: String) {
        val ids = request { api.listenTogetherSyncPlaylist(roomId) } ?: return
        if (ids.isEmpty()) {
            guestQueue = emptyList()
            return
        }
        if (ids == guestQueue.map { it.id }) return
        val songs = request { api.songDetail(ids) } ?: return
        val byId = songs.filter { it.source == MusicSource.NETEASE }.associateBy { it.id }
        guestQueue = ids.mapNotNull { byId[it] }
    }
}
