package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.lyric.sourceSongBadgeKey
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song

internal val LocalNativeWordLyricKeys = staticCompositionLocalOf<Set<String>> { emptySet() }
internal val LocalVerifiedDownloadKeys = staticCompositionLocalOf<Set<String>> { emptySet() }

@Composable
internal fun SongTitleBadges(song: Song, ink: Color) {
    val sourceKey = sourceSongBadgeKey(song)
    val downloadKey = if (song.source == MusicSource.LOCAL) "LOCAL:${song.sourceId}" else sourceKey
    val hasNativeWords = sourceKey != null && sourceKey in LocalNativeWordLyricKeys.current
    val downloaded = downloadKey != null && downloadKey in LocalVerifiedDownloadKeys.current
    val chipColor = ink.copy(alpha = 0.16f)
    if (hasNativeWords) {
        val label = stringResource(R.string.song_badge_native_timing)
        Spacer(Modifier.width(5.dp))
        Box(
            Modifier.size(16.dp).background(chipColor, RoundedCornerShape(3.dp))
                .clearAndSetSemantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            TokiText("E", style = androidx.compose.material3.MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ink)
        }
    }
    if (downloaded) {
        Spacer(Modifier.width(5.dp))
        Box(
            Modifier.size(16.dp).background(chipColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, stringResource(R.string.song_badge_downloaded), Modifier.size(12.dp), tint = ink)
        }
    }
}
