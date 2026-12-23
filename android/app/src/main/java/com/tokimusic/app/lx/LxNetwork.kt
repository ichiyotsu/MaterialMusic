package com.tokimusic.app.lx

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Proxy
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import org.json.JSONTokener

private const val LX_SCHEME = "tokimusic-lx"
private const val MAX_RESPONSE = 65536L

internal fun lxHttpsUrl(raw: String): HttpUrl? = raw.takeIf { it.length in 1..2048 }
    ?.toHttpUrlOrNull()?.takeIf {
        it.isHttps && it.port == 443 && it.username.isEmpty() && it.password.isEmpty() &&
            it.host.contains('.') && it.host.last().isLetter() && !it.host.endsWith(".localhost") &&
            !it.host.endsWith(".local") && !it.host.endsWith(".internal")
    }

internal fun lxPublicAddress(address: InetAddress): Boolean {
    if (address !is Inet4Address || address.isAnyLocalAddress || address.isLoopbackAddress ||
        address.isLinkLocalAddress || address.isSiteLocalAddress || address.isMulticastAddress) return false
    val (first, second, third) = address.address.map { it.toInt() and 255 }
    return first in 1..223 && !(first == 100 && second in 64..127) &&
        !(first == 192 && (second == 0 || second == 88 && third == 99)) &&
        !(first == 198 && (second in 18..19 || second == 51 && third == 100)) &&
        !(first == 203 && second == 0 && third == 113)
}

private fun guardedClient(): OkHttpClient.Builder = OkHttpClient.Builder()
    .dns(object : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            Dns.SYSTEM.lookup(hostname).filter(::lxPublicAddress)
    })
    .proxy(Proxy.NO_PROXY).cookieJar(CookieJar.NO_COOKIES)
    .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
    .connectTimeout(3, TimeUnit.SECONDS).readTimeout(5, TimeUnit.SECONDS)

private val requestClient = guardedClient().callTimeout(3500, TimeUnit.MILLISECONDS).build()
private val playbackClient = guardedClient().build()

internal suspend fun lxRequest(entry: JSONObject): JSONObject? {
    val url = lxHttpsUrl(entry.optString("url")) ?: return null
    val options = entry.optJSONObject("options") ?: JSONObject()
    val method = options.optString("method", "GET").uppercase()
    if (method !in setOf("GET", "POST") || options.has("formData")) return null
    val headers = options.optJSONObject("headers") ?: options.optJSONObject("header")
    val request = Request.Builder().url(url)
    for (name in listOf("Accept", "Content-Type", "User-Agent")) {
        headers?.keys()?.asSequence()?.firstOrNull { it.equals(name, true) }?.let { key ->
            val value = headers.optString(key)
            if (value.length <= 256 && value.all { it in ' '..'~' }) request.header(name, value)
        }
    }
    val payload = options.opt("body")
    val form = options.optJSONObject("form")
    if (method == "GET" && (payload != null || form != null)) return null
    if (method == "POST") {
        val body = if (form != null) {
            if (form.toString().length > 8192 || form.length() > 32) return null
            val builder = FormBody.Builder()
            for (key in form.keys()) builder.add(key, form.optString(key))
            builder.build()
        } else {
            val data = if (payload == null || payload == JSONObject.NULL) "" else payload.toString()
            if (data.toByteArray(Charsets.UTF_8).size > 8192) return null
            val type = request.build().header("Content-Type") ?: if (payload is JSONObject) "application/json" else "text/plain"
            data.toRequestBody(type.toMediaTypeOrNull())
        }
        request.post(body)
    }
    return suspendCancellableCoroutine { continuation ->
        val call = requestClient.newCall(request.build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWith(Result.success(null))
            }

            override fun onResponse(call: Call, response: Response) {
                val value = runCatching {
                    response.use {
                        if (it.isRedirect) return@use null
                        val source = it.body?.source() ?: return@use null
                        if (source.request(MAX_RESPONSE + 1)) return@use null
                        val content = source.readUtf8()
                        val type = it.header("Content-Type").orEmpty()
                        val body = if (type.contains("json", ignoreCase = true))
                            runCatching { JSONTokener(content).nextValue() }.getOrDefault(content)
                        else content
                        val safeHeaders = JSONObject().put("content-type", type)
                        JSONObject().put("statusCode", it.code).put("statusMessage", it.message)
                            .put("headers", safeHeaders).put("body", body)
                    }
                }.getOrNull()
                continuation.resumeWith(Result.success(value))
            }
        })
    }
}

private fun directUrl(raw: String): HttpUrl? = lxHttpsUrl(raw)?.takeUnless {
    it.encodedPath.endsWith(".m3u8", ignoreCase = true) || it.encodedPath.endsWith(".mpd", ignoreCase = true)
}

private data class LxStream(val url: HttpUrl, val enabled: () -> Boolean)
private val streamLock = Any()
private val streams = object : LinkedHashMap<String, LxStream>() {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LxStream>?) = size > 128
}

internal fun toLxPlaybackUri(raw: String, enabled: () -> Boolean): String? = directUrl(raw)?.let { url ->
    val token = UUID.randomUUID().toString()
    synchronized(streamLock) { streams[token] = LxStream(url, enabled) }
    Uri.Builder().scheme(LX_SCHEME).authority("audio").appendPath(token).build().toString()
}

@UnstableApi
internal fun lxPlaybackFactory(context: Context): DataSource.Factory {
    val standard = DefaultDataSource.Factory(context)
    val restricted = OkHttpDataSource.Factory(playbackClient)
    return DataSource.Factory {
        object : DataSource {
            val normal = standard.createDataSource()
            val custom = restricted.createDataSource()
            var active: DataSource? = null
            var original: Uri? = null

            override fun addTransferListener(transferListener: TransferListener) {
                normal.addTransferListener(transferListener)
                custom.addTransferListener(transferListener)
            }

            override fun open(dataSpec: DataSpec): Long {
                if (dataSpec.uri.scheme != LX_SCHEME) {
                    active = normal
                    return normal.open(dataSpec)
                }
                val stream = synchronized(streamLock) { streams[dataSpec.uri.lastPathSegment] }
                    ?.takeIf { it.enabled() } ?: throw IOException("Inactive LX stream")
                // Do not forward caller auth/cookie/custom headers to an LX server.
                original = dataSpec.uri
                active = custom
                val size = custom.open(DataSpec.Builder().setUri(stream.url.toString())
                    .setPosition(dataSpec.position).setLength(dataSpec.length).build())
                val type = custom.responseHeaders.entries.firstOrNull { it.key.equals("Content-Type", true) }
                    ?.value?.firstOrNull().orEmpty().lowercase()
                if (type.contains("mpegurl") || type.contains("dash+xml") || type.startsWith("text/")) {
                    throw IOException("Unsupported LX stream type")
                }
                return size
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                requireNotNull(active).read(buffer, offset, length)
            override fun getUri(): Uri? = original ?: active?.uri
            override fun getResponseHeaders(): Map<String, List<String>> = active?.responseHeaders.orEmpty()
            override fun close() {
                try { active?.close() } finally { active = null; original = null }
            }
        }
    }
}
