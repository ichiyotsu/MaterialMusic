package com.tokimusic.app.lx

import android.content.Context
import android.util.AtomicFile
import java.io.File
import androidx.javascriptengine.IsolateStartupParameters
import androidx.javascriptengine.JavaScriptIsolate
import androidx.javascriptengine.JavaScriptSandbox
import com.google.common.util.concurrent.ListenableFuture
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import java.util.Locale
import java.util.concurrent.Executor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

internal data class LxInstalled(val script: LxScript, val enabled: Boolean, val sources: Map<String, List<String>>)
internal enum class LxInstallResult { Installed, UnsupportedDevice, UnsupportedScript, SaveFailed }

internal class LxSourceStore(private val context: Context) {
    // Restore on a new device must not implicitly grant permission to run code.
    private val file = AtomicFile(File(context.noBackupFilesDir, "trusted_lx_source.json"))
    private val runtime = LxRuntime(context)
    private val _installed = MutableStateFlow<LxInstalled?>(null)
    val installed = _installed.asStateFlow()
    private val storeMutex = Mutex()
    private var loaded = false

    suspend fun initialize() = storeMutex.withLock {
        if (loaded) return@withLock
        _installed.value = withContext(Dispatchers.IO) {
            runCatching {
                val data = JSONObject(file.readFully().toString(Charsets.UTF_8))
                val script = LxScript.parse(data.getString("script"), data.getString("name") + ".js")
                LxInstalled(script, data.optBoolean("enabled"), data.getJSONObject("sources").readSources())
            }.getOrNull()
        }
        loaded = true
    }

    private suspend fun save(source: LxInstalled): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val data = JSONObject().put("script", source.script.raw).put("name", source.script.name)
                .put("enabled", source.enabled).put("sources", JSONObject(source.sources))
            val stream = file.startWrite()
            try {
                stream.write(data.toString().toByteArray(Charsets.UTF_8))
                file.finishWrite(stream)
            } catch (e: Exception) {
                file.failWrite(stream)
                throw e
            }
        }.isSuccess
    }

    suspend fun install(script: LxScript): LxInstallResult {
        initialize()
        if (!runtime.supported()) return LxInstallResult.UnsupportedDevice
        val supported = runtime.inspect(script) ?: return LxInstallResult.UnsupportedScript
        if (supported.isEmpty()) return LxInstallResult.UnsupportedScript
        return storeMutex.withLock {
            val source = LxInstalled(script, true, supported)
            if (!save(source)) return@withLock LxInstallResult.SaveFailed
            _installed.value = source
            LxInstallResult.Installed
        }
    }

    suspend fun setEnabled(enabled: Boolean): Boolean = storeMutex.withLock {
        val current = _installed.value ?: return@withLock false
        val changed = current.copy(enabled = enabled)
        if (!save(changed)) return@withLock false
        _installed.value = changed
        true
    }

    suspend fun remove(): Boolean = storeMutex.withLock {
        withContext(Dispatchers.IO) { file.delete() }
        if (file.baseFile.exists()) return@withLock false
        _installed.value = null
        true
    }

    suspend fun resolve(song: Song, preferred: String): String? {
        initialize()
        val current = _installed.value?.takeIf { it.enabled } ?: return null
        val source = when (song.source) {
            MusicSource.NETEASE -> "wy"
            MusicSource.QQ -> "tx"
            else -> return null
        }
        val qualities = current.sources[source] ?: return null
        val quality = (listOf(
            when (preferred) {
                "lossless", "flac" -> "flac"
                "hires", "flac24bit" -> "flac24bit"
                "higher", "exhigh", "320k" -> "320k"
                else -> "128k"
            }, "320k", "128k", "flac", "flac24bit",
        )).firstOrNull { it in qualities } ?: return null
        val id = if (source == "wy") song.id.toString() else song.sourceId.take(80).ifBlank { return null }
        val mediaMid = song.mediaMid.take(80).ifBlank { id }
        val seconds = (song.durationMs / 1000).coerceIn(0, 3599999)
        val musicInfo = JSONObject()
            .put("songmid", id).put("id", id).put("source", source)
            .put("name", song.name.take(240))
            .put("singer", song.artists.joinToString(" / ") { it.name }.take(240))
            .put("albumName", song.albumName.take(240))
            .put("interval", String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60))
            .put("strMediaMid", mediaMid).put("mediaMid", mediaMid)
            .put("meta", JSONObject().put("songId", id).put("strMediaMid", mediaMid))
        val payload = JSONObject().put("source", source).put("action", "musicUrl")
            .put("info", JSONObject().put("type", quality).put("musicInfo", musicInfo))
        return runtime.resolve(current.script, payload) { _installed.value === current }
            ?.takeIf { _installed.value === current }?.let { raw ->
                toLxPlaybackUri(raw) { _installed.value === current }
            }
    }
}

private class LxRuntime(private val context: Context) {
    // Isolates run one at a time. Never block the normal player waiting behind a hung script.
    private companion object { val lock = Mutex() }

    fun supported(): Boolean = runCatching { JavaScriptSandbox.isSupported() }.getOrDefault(false)

    suspend fun inspect(script: LxScript): Map<String, List<String>>? = run(script, null) { true }
        ?.optJSONObject("supported")?.readSources()

    suspend fun resolve(script: LxScript, payload: JSONObject, enabled: () -> Boolean): String? =
        run(script, payload, enabled)?.optString("result")?.takeIf { it.isNotBlank() }

    private suspend fun run(script: LxScript, payload: JSONObject?, enabled: () -> Boolean): JSONObject? =
        withTimeoutOrNull(if (payload != null) 8000L else 4000L) {
            lock.withLock {
                if (!enabled() || !supported()) return@withLock null
                try {
                    JavaScriptSandbox.createConnectedInstanceAsync(context).await(onLost = { it.close() }).use { sandbox ->
                        if (!sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_ISOLATE_TERMINATION) ||
                            !sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_ISOLATE_MAX_HEAP_SIZE)) {
                            return@withLock null
                        }
                        val caps = IsolateStartupParameters().apply {
                            setMaxHeapSizeBytes(32L * 1024 * 1024)
                            if (sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_EVALUATE_WITHOUT_TRANSACTION_LIMIT)) {
                                setMaxEvaluationReturnSizeBytes(64 * 1024)
                            }
                        }
                        sandbox.createIsolate(caps).use { isolate ->
                            val bridge = withContext(Dispatchers.IO) {
                                context.assets.open("toki_lx_bridge.js").bufferedReader().use { it.readText() }
                            }
                            isolate.evaluate(bridge)
                            isolate.evaluate("__toki.setup(${script.scriptInfo().jsString()})")
                            isolate.evaluate(script.raw + "\n; 'loaded';")
                            if (payload != null) isolate.evaluate("__toki.begin(${payload.jsString()})")
                            var count = 0
                            var response: JSONObject? = null
                            while (enabled()) {
                                val state = JSONObject(isolate.evaluate("__toki.poll()"))
                                if (state.optBoolean("failure")) break
                                if (payload == null && state.optBoolean("initialized") || state.has("result")) {
                                    response = state
                                    break
                                }
                                val requests = state.optJSONArray("requests")
                                if (requests != null) for (i in 0 until requests.length()) {
                                    if (++count > 5 || !enabled()) return@withLock null
                                    val entry = requests.optJSONObject(i) ?: return@withLock null
                                    // Import validation is offline; even a trusted source does
                                    // not call out until the user actually starts playback.
                                    val answer = if (payload != null) lxRequest(entry) else null
                                    if (!enabled()) return@withLock null
                                    isolate.evaluate("__toki.reply(${entry.optInt("id")},${(answer ?: JSONObject.NULL).jsString()})")
                                }
                                delay(20)
                            }
                            response
                        }
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    // Syntax, unsupported APIs, invalid results, and service failure all fall back.
                    null
                }
            }
        }
}

private fun JSONObject.readSources(): Map<String, List<String>> = listOf("wy", "tx").mapNotNull { key ->
    val values = optJSONArray(key) ?: return@mapNotNull null
    val supported = (0 until values.length()).map { values.optString(it) }
        .filter { it in setOf("128k", "320k", "flac", "flac24bit") }.distinct()
    if (supported.isEmpty()) null else key to supported
}.toMap()

private fun Any.jsString(): String = JSONObject.quote(toString()).replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
private suspend fun JavaScriptIsolate.evaluate(script: String) = evaluateJavaScriptAsync(script).await()
private suspend fun <T> ListenableFuture<T>.await(onLost: (T) -> Unit = {}): T =
    suspendCancellableCoroutine { continuation ->
        addListener({
            runCatching { get() }
                .onSuccess { result -> continuation.resume(result) { _, value, _ -> onLost(value) } }
                .onFailure { continuation.resumeWith(Result.failure(it)) }
        }, Executor { it.run() })
        // Leave the connection future intact so a late Sandbox result can be closed via onLost.
    }
