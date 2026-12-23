package com.tokimusic.app.player

import android.content.Context
import android.os.Bundle
import android.os.Process
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.tokimusic.app.R
import com.tokimusic.app.data.AppStrings
import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.data.model.MusicSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal const val SESSION_SONG_SOURCE = "com.tokimusic.app.song_source"
internal const val SESSION_SOURCE_ID = "com.tokimusic.app.source_id"
internal const val SESSION_LYRIC_KEY = "com.tokimusic.app.lyric_key"

internal fun mediaCardFavoriteId(source: String?, mediaId: String?, ready: Boolean, enabled: Boolean): Long? =
    mediaId?.toLongOrNull()?.takeIf { it > 0 && ready && enabled && source == MusicSource.NETEASE.name }

internal fun mediaCardLyricTitle(enabled: Boolean, trackKey: String?, documentKey: String?, line: String?): String? =
    line?.takeIf { enabled && trackKey != null && trackKey == documentKey && it.isNotBlank() }

internal class SystemMediaCard(
    private val context: Context,
    private val store: SettingsStore,
    private val favorites: PlaybackFavorites,
    private val scope: CoroutineScope,
) : MediaSession.Callback {
    private val favorite = SessionCommand("com.tokimusic.app.action.FAVORITE", Bundle.EMPTY)
    private val lyrics = SessionCommand("com.tokimusic.app.action.LIVE_LYRICS", Bundle.EMPTY)
    private var previousButtons: List<CommandButton>? = null

    private fun allowed(session: MediaSession, controller: MediaSession.ControllerInfo): Boolean =
        session.isMediaNotificationController(controller) ||
            (controller.uid == Process.myUid() && controller.packageName == context.packageName) ||
            (controller.isTrusted && controller.packageName == "com.android.systemui")

    private fun favoriteId(player: Player): Long? {
        val item = player.currentMediaItem
        return mediaCardFavoriteId(item?.mediaMetadata?.extras?.getString(SESSION_SONG_SOURCE), item?.mediaId,
            favorites.ready.value, store.neteaseEnabled)
    }

    fun refresh(session: MediaSession) {
        val buttons = buildList {
            favoriteId(session.player)?.let { id ->
                val liked = id in favorites.ids.value
                add(CommandButton.Builder(if (liked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
                    .setDisplayName(if (liked) AppStrings.getOrFallback(R.string.player_unlike, "取消喜欢")
                        else AppStrings.getOrFallback(R.string.player_like, "喜欢"))
                    .setSlots(CommandButton.SLOT_OVERFLOW)
                    .setSessionCommand(favorite)
                    .build())
            }
            if (session.player.currentMediaItem != null) {
                val enabled = store.liveLyricsEnabled
                add(CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                    .setIconResId(if (enabled) R.drawable.ic_media_lyrics_on else R.drawable.ic_media_lyrics_off)
                    .setDisplayName(if (enabled) AppStrings.getOrFallback(R.string.action_disable_status_lyrics, "关闭状态栏歌词")
                        else AppStrings.getOrFallback(R.string.action_enable_status_lyrics, "开启状态栏歌词"))
                    .setSlots(CommandButton.SLOT_OVERFLOW)
                    .setSessionCommand(lyrics)
                    .build())
            }
        }
        if (buttons != previousButtons) {
            previousButtons = buttons
            session.setMediaButtonPreferences(buttons)
        }
    }

    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
        if (!allowed(session, controller)) return super.onConnect(session, controller)
        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon().add(favorite).add(lyrics).build())
            .build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        if (!allowed(session, controller)) return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_PERMISSION_DENIED))
        when (customCommand.customAction) {
            lyrics.customAction -> {
                if (session.player.currentMediaItem == null) return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_INVALID_STATE))
                store.liveLyricsEnabled = !store.liveLyricsEnabled
                refresh(session)
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            favorite.customAction -> {
                // Snapshot the selected track at click, not after the asynchronous network request.
                val id = favoriteId(session.player)
                    ?: return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_INVALID_STATE))
                val result = SettableFuture.create<SessionResult>()
                val job = scope.launch {
                    try {
                        favorites.toggle(id)
                        refresh(session)
                        result.set(SessionResult(SessionResult.RESULT_SUCCESS))
                    } catch (cancelled: CancellationException) {
                        result.cancel(false)
                        throw cancelled
                    } catch (_: Exception) {
                        result.set(SessionResult(SessionResult.RESULT_ERROR_IO))
                    }
                }
                job.invokeOnCompletion { if (it != null) result.cancel(false) }
                return result
            }
            else -> return super.onCustomCommand(session, controller, customCommand, args)
        }
    }
}
