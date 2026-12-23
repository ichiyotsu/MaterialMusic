package com.tokimusic.app.player

import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.data.api.NeteaseClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** One server-backed list shared by the app and the playback service. No QQ/local IDs can leak into it. */
internal class PlaybackFavorites(private val store: SettingsStore, private val api: NeteaseClient) {
    private val _ids = MutableStateFlow(emptySet<Long>())
    val ids = _ids.asStateFlow()
    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()
    private val writes = Mutex()
    private var accountId: Long? = null
    private var accountEpoch = 0L
    private var revision = 0L

    fun setAccount(uid: Long?) {
        if (accountId == uid) return
        accountId = uid
        accountEpoch++
        revision++
        _ids.value = emptySet()
        _ready.value = false
    }

    fun snapshotRevision(): Long = revision

    fun replaceIfCurrent(uid: Long, requestedAt: Long, ids: Set<Long>) {
        if (accountId != uid || revision != requestedAt) return
        _ids.value = ids
        _ready.value = true
    }

    suspend fun toggle(id: Long) {
        val epoch = accountEpoch
        writes.withLock {
            check(accountId != null && epoch == accountEpoch && _ready.value && store.neteaseEnabled)
            val next = id !in _ids.value
            api.like(id, next)
            // Never publish into another account, even if the same account re-logged in.
            if (epoch == accountEpoch) {
                revision++
                _ids.value = if (next) _ids.value + id else _ids.value - id
            }
        }
    }
}
