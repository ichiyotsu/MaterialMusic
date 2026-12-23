package com.tokimusic.app.data.lyric

import android.content.Context
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A bounded, local index learned only from existing source requests, never from row composition. */
internal class NativeLyricCapabilities(context: Context) {
    private val prefs = context.getSharedPreferences("tokimusic_native_lyric_capabilities", Context.MODE_PRIVATE)
    private val _keys = MutableStateFlow(
        prefs.getString("native_words", "").orEmpty().lineSequence().filter { it.isNotBlank() }.toSet(),
    )
    val keys = _keys.asStateFlow()

    @Synchronized
    fun record(song: Song, nativeLines: List<LyricLine>) {
        val key = sourceSongBadgeKey(song) ?: return
        val old = _keys.value
        val available = nativeLines.any(LyricLine::hasTimedWords)
        if (available == (key in old)) return
        val updated = if (available) (old + key).takeLastKeys() else old - key
        _keys.value = updated
        prefs.edit().putString("native_words", updated.joinToString("\n")).apply()
    }

    private fun Set<String>.takeLastKeys(): Set<String> = toList().takeLast(1024).toSet()
}

// NetEase sourceId is not populated consistently by all endpoints. Use its
// numeric track ID; use QQ's provider ID, not a synthetic generic ID.
internal fun sourceSongBadgeKey(song: Song): String? = when (song.source) {
    MusicSource.NETEASE -> song.id.takeIf { it > 0 }?.let { "NETEASE:$it" }
    MusicSource.QQ -> song.sourceId.takeIf { it.isNotBlank() }?.let { "QQ:$it" }
    else -> null
}
