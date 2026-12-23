package com.tokimusic.app.player

import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi

internal data class SystemMediaLyricTitle(val songKey: String, val line: String)

private val systemMediaLyricSpaces = Regex("\\s+")

internal fun systemMediaLyricTitle(
    enabled: Boolean, isPlaying: Boolean, songKey: String?, line: String?,
): SystemMediaLyricTitle? {
    if (!enabled || !isPlaying || songKey.isNullOrBlank() || line.isNullOrBlank()) return null
    val text = line.trim().replace(systemMediaLyricSpaces, " ")
    if (text.isEmpty()) return null
    val clipped = if (text.codePointCount(0, text.length) > 120) {
        text.substring(0, text.offsetByCodePoints(0, 119)).trimEnd() + "…"
    } else text
    return SystemMediaLyricTitle(songKey, clipped)
}

/**
 * Only project the media session's current title. The timeline and the engine's
 * MediaItems are never replaced, so audio, media IDs and queue/progress stay intact.
 */
@UnstableApi
internal class SystemLyricSessionPlayer(private val engine: Player) : ForwardingSimpleBasePlayer(engine) {
    private var title: SystemMediaLyricTitle? = null

    fun updateLyricTitle(next: SystemMediaLyricTitle?) {
        if (title == next) return
        title = next
        invalidateState()
    }

    override fun getState(): SimpleBasePlayer.State {
        val normal = super.getState()
        val projected = title ?: return normal
        if (!engine.isPlaying ||
            !engine.isCommandAvailable(Player.COMMAND_GET_CURRENT_MEDIA_ITEM) ||
            !engine.isCommandAvailable(Player.COMMAND_GET_METADATA) ||
            !engine.isCommandAvailable(Player.COMMAND_GET_TIMELINE)
        ) return normal
        val songKey = engine.currentMediaItem?.mediaMetadata?.extras?.getString(SESSION_LYRIC_KEY)
        if (songKey != projected.songKey) return normal
        val metadata = engine.mediaMetadata.buildUpon()
            .setTitle(projected.line)
            .setDisplayTitle(projected.line)
            .build()
        val tracks = if (engine.isCommandAvailable(Player.COMMAND_GET_TRACKS)) engine.currentTracks else Tracks.EMPTY
        return normal.buildUpon().setPlaylist(engine.currentTimeline, tracks, metadata).build()
    }
}
