package com.tokimusic.app.player

import com.tokimusic.app.data.api.LtPlayState
import com.tokimusic.app.data.api.LtRoomCheck
import com.tokimusic.app.data.api.NeteaseApi
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import java.lang.reflect.Proxy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ListenTogetherControllerTest {
    private val target = Song(42L, "Room song", emptyList())

    // Fail on unplanned requests: none of these tests hits a provider or needs credentials.
    private fun roomApi(): NeteaseApi = Proxy.newProxyInstance(
        NeteaseApi::class.java.classLoader, arrayOf(NeteaseApi::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "listenTogetherAccept" -> Unit
            "listenTogetherSyncPlaylist" -> listOf(target.id)
            "listenTogetherRoomCheck" -> LtRoomCheck(playState = LtPlayState(target.id, false, 12_000L))
            "songDetail" -> listOf(target)
            "listenTogetherEnd" -> true
            else -> error("Unexpected request: ${method.name}")
        }
    } as NeteaseApi

    @Test fun guestSwitchesSameNumericIdOnAnotherProviderWithoutAutoplay() = runBlocking {
        val switched = CompletableDeferred<Triple<Song, Boolean, Long>>()
        val unrelatedTrack = target.copy(source = MusicSource.QQ, name = "Different provider")
        val controller = ListenTogetherController(
            this, roomApi(),
            LtPlayback({ PlayerState(listOf(unrelatedTrack), 0) }, { 0L }, { true }, { error("Seeked unrelated track") }, { error("Changed playback intent outside switch") }),
            { 1L },
            { songs, index, playing, position -> switched.complete(Triple(songs[index], playing, position())); true },
            {},
        )
        try {
            controller.join("room-1", "2")
            assertEquals(Triple(target, false, 12_000L), withTimeout(2_000) { switched.await() })
        } finally {
            controller.leave()
        }
    }

    @Test fun guestLeavingCancelsPlaybackPreparation() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val controller = ListenTogetherController(
            this, roomApi(),
            LtPlayback({ PlayerState() }, { 0L }, { false }, {}, {}),
            { 1L },
            { _, _, _, _ ->
                started.complete(Unit)
                try { awaitCancellation() }
                finally { cancelled.complete(Unit) }
            },
            {},
        )
        try {
            controller.join("room-1", "2")
            withTimeout(2_000) { started.await() }
            controller.leave()
            withTimeout(2_000) { cancelled.await() }
            assertFalse(controller.state.value.inRoom)
        } finally {
            controller.leave()
        }
    }

    @Test fun guestPauseClearsPlayIntentWhileSameTrackIsBuffering() = runBlocking {
        val paused = CompletableDeferred<Boolean>()
        val controller = ListenTogetherController(
            this, roomApi(),
            LtPlayback({ PlayerState(listOf(target), 0, isPlaying = false) }, { 12_000L }, { true }, {}, { paused.complete(it) }),
            { 1L },
            { _, _, _, _ -> error("Same track should not be restarted") },
            {},
        )
        try {
            controller.join("room-1", "2")
            assertFalse(withTimeout(2_000) { paused.await() })
        } finally {
            controller.leave()
        }
    }
}
