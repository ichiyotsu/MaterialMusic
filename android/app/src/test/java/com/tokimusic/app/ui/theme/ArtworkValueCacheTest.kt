package com.tokimusic.app.ui.theme

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtworkValueCacheTest {
    @Test fun simultaneousSurfacesShareOneSuccessfulExtraction() = runBlocking {
        val cache = ArtworkValueCache<String, Int>(2)
        val start = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var calls = 0
        val player = async { cache.getOrLoad("cover") { calls++; start.complete(Unit); finish.await(); 1 } }
        start.await()
        val details = async { cache.getOrLoad("cover") { calls++; 2 } }
        yield()
        finish.complete(Unit)
        assertEquals(1, player.await())
        assertEquals(1, details.await())
        assertEquals(1, calls)
    }

    @Test fun failureAndCancellationLeaveTheArtworkRetryable() = runBlocking {
        val cache = ArtworkValueCache<String, Int>(2)
        assertNull(cache.getOrLoad("cover") { null })
        val started = CompletableDeferred<Unit>()
        val pending = async { cache.getOrLoad("cover") { started.complete(Unit); CompletableDeferred<Int>().await() } }
        started.await()
        val retry = async { cache.getOrLoad("cover") { 2 } }
        yield()
        pending.cancelAndJoin()
        assertEquals(2, retry.await())
    }

    @Test fun lastUsedPaletteSurvivesEviction() = runBlocking {
        val cache = ArtworkValueCache<String, Int>(2)
        cache.getOrLoad("first") { 1 }
        cache.getOrLoad("second") { 2 }
        assertEquals(1, cache.peek("first"))
        cache.getOrLoad("third") { 3 }
        assertNull(cache.peek("second"))
        assertEquals(1, cache.peek("first"))
        assertEquals(3, cache.peek("third"))
    }
}
