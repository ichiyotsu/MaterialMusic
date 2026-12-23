package com.tokimusic.app.update

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** 第三轮第 15 项：应用内更新检查。用户决定（2026-11-21）：提醒 + 弹窗——
 * 检查到新版时弹提醒，不自动下载，不做独立更新页；用户点确认后
 * 再下载安装（见 UpdateInstaller）。
 * 第五轮第 15 项：每次冷启动都查一次（去掉每天一次节流；设置 → 通用
 * 有“启动时检查更新”开关，默认开）；有新版时弹底部弹窗（见 UpdateDialog）。
 * 注意：未登录的 GitHub API 每小时限 60 次。 */

data class LatestRelease(
    /** 不带 v 前缀的版本号（如 0.1.7；预发布后缀 -bN 保留原样）。 */
    val version: String,
    /** Release 正文（对话框里截断到 400 字，与应用内更新页的截断一致）。 */
    val notes: String,
    /** TokiMusic-{version}.apk 的下载地址；找不到对应附件时为 null。 */
    val apkUrl: String?,
    /** APK 附件的字节数（GitHub assets 的 size 字段）；拿不到时为 null。 */
    val apkSizeBytes: Long? = null,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: LatestRelease) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    /** 网络失败或服务端返回非 200（由调用方提示“检查失败，请稍后重试”）。 */
    data object Failed : UpdateCheckResult
}

/** Semver 比较（忽略前导 v 与 -aN/-bN 后缀；缺段按 0 计）。
 * 返回 >0 表示 latest 比 current 新，0 表示相同，<0 表示更旧。 */
fun compareVersions(current: String, latest: String): Int {
    fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").substringBefore("-").split(".")
            .map { it.toIntOrNull() ?: 0 }
    val a = parts(current)
    val b = parts(latest)
    for (i in 0 until maxOf(a.size, b.size)) {
        val d = (b.getOrElse(i) { 0 }) - (a.getOrElse(i) { 0 })
        if (d != 0) return d
    }
    return 0
}


private val sequentialTestVersion = Regex("""Test\.([1-9][0-9]*)""", RegexOption.IGNORE_CASE)

private fun testSequence(value: String): Int? =
    sequentialTestVersion.matchEntire(value)?.groupValues?.get(1)?.toIntOrNull()

/** New Test.N builds come after every legacy date-code build; compare N numerically. */
private fun testVersionRank(version: String): Long? {
    val value = version.trim()
    return testSequence(value)?.let { Int.MAX_VALUE.toLong() + it }
        ?: value.toIntOrNull()?.takeIf { it >= 0 }?.toLong()
}

/** Release text distinguishes Test build codes from standard semver (including beta/alpha). */
fun isTestVersion(version: String): Boolean {
    val code = version.trim().removePrefix("v")
    return testSequence(code) != null || (code.isNotEmpty() && code.all { it in '0'..'9' })
}

/** 从 releases/latest 的 JSON 解析版本、说明与 APK 下载地址。 */
fun parseLatestRelease(json: String): LatestRelease? {
    val obj = JSONObject(json)
    if (!obj.has("tag_name")) return null
    val version = obj.optString("tag_name").removePrefix("v")
    val notes = obj.optString("body", "")
    var apkUrl: String? = null
    var anyApkUrl: String? = null
    var apkSizeBytes: Long? = null
    val assets = obj.optJSONArray("assets") ?: return LatestRelease(version, notes, null)
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name")
        val url = asset.optString("browser_download_url")
        if (url.isEmpty()) continue
        if (name.endsWith(".apk")) {
            if (anyApkUrl == null) anyApkUrl = url
            if (name == "TokiMusic-$version.apk") {
                apkUrl = url
                apkSizeBytes = asset.optLong("size", -1).takeIf { it >= 0 }
            }
        }
    }
    return LatestRelease(version, notes, apkUrl ?: anyApkUrl, apkSizeBytes)
}

/** 更新渠道（用户裁决 2026-12-14）：标准版只读标准版 release，
 * 测试版只读测试版 release，互不串读。 */
enum class UpdateChannel { STANDARD, TEST, TEST_NEXT }

private const val NEXT_TEST_TAG_PREFIX = "preview-"

private fun nextTestSequence(tag: String): Int? =
    if (tag.startsWith(NEXT_TEST_TAG_PREFIX)) testSequence(tag.removePrefix(NEXT_TEST_TAG_PREFIX)) else null

/** 渠道判定（纯函数）：测试版包名 com.tokimusic.test 走 TEST，
 * 其余（含标准版 com.tokimusic.app）走 STANDARD。 */
fun updateChannelForPackage(packageName: String): UpdateChannel =
    when (packageName) {
        "com.tokimusic.test" -> UpdateChannel.TEST
        "com.tokimusic.test.next" -> UpdateChannel.TEST_NEXT
        else -> UpdateChannel.STANDARD
    }

/** Test tag 代号解析（纯函数）：test-YYMMNN → YYMMNN 数值；
 * 非 test- 前缀或后缀非纯数字返回 null。 */
fun testCodeFromTag(tag: String): Int? {
    if (!tag.startsWith("test-")) return null
    val code = tag.removePrefix("test-")
    if (code.isEmpty() || !code.all { it.isDigit() }) return null
    return code.toIntOrNull()
}

/**
 * Pick the highest published Test prerelease with an Android APK.
 * Windows-only or not-yet-uploaded releases must not hide a usable Android update.
 */
fun pickLatestTestRelease(json: String, nextLineage: Boolean = false): LatestRelease? {
    val array = JSONArray(json)
    var best: LatestRelease? = null
    var bestRank = -1L
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        if (obj.optBoolean("draft", false) || !obj.optBoolean("prerelease", false)) continue
        val tag = obj.optString("tag_name")
        val sequence = if (nextLineage) nextTestSequence(tag) else testSequence(tag)
        if (nextLineage && sequence == null) continue
        val version = sequence?.let { "Test.$it" } ?: testCodeFromTag(tag)?.toString() ?: continue
        val rank = testVersionRank(version) ?: continue
        if (rank <= bestRank) continue
        val legacyApk = "TokiMusicTest-$version.apk"
        val expectedApk = sequence?.let { "TokiMusicTest.$it.apk" } ?: legacyApk

        val assets = obj.optJSONArray("assets") ?: continue
        var apk: JSONObject? = null
        for (j in 0 until assets.length()) {
            val asset = assets.optJSONObject(j) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true) ||
                asset.optString("browser_download_url").isBlank() ||
                asset.optString("state", "uploaded") != "uploaded"
            ) continue
            if (!nextLineage && ((sequence == null && apk == null) || name == legacyApk)) apk = asset
            if (name == expectedApk) {
                apk = asset
                break
            }
        }
        val download = apk ?: continue
        best = LatestRelease(
            version = version,
            notes = obj.optString("body", ""),
            apkUrl = download.optString("browser_download_url"),
            apkSizeBytes = download.optLong("size", -1).takeIf { it >= 0 },
        )
        bestRank = rank
    }
    return best
}

object UpdateChecker {
    private const val LATEST_URL = "https://api.github.com/repos/ichiyotsu/tokimusic/releases/latest"
    private const val RELEASES_URL =
        "https://api.github.com/repos/ichiyotsu/tokimusic/releases?per_page=30"
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * 查一次更新，按包名分渠道：标准版读 releases/latest 做 semver
     * 比较；测试版读 releases 列表，从 Test.N 与旧 test-数字预发布中
     * 挑选可下载的新版。apiUrl 仅供测试注入。
     */
    suspend fun checkForUpdate(
        currentVersion: String,
        packageName: String = "com.tokimusic.app",
        apiUrl: String? = null,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (packageName == "com.ichiyotsu.materialmusic" || packageName == "com.ichiyotsu.materialmusic.test" || packageName == "com.ichiyotsu.materialmusic.test.preview") return@withContext UpdateCheckResult.UpToDate
        val channel = updateChannelForPackage(packageName)
        try {
            val req = Request.Builder()
                .url(apiUrl ?: if (channel == UpdateChannel.STANDARD) LATEST_URL else RELEASES_URL)
                .header("User-Agent", "TokiMusic-Android")
                .header("Accept", "application/vnd.github+json")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext UpdateCheckResult.Failed
                val body = resp.body?.string() ?: return@withContext UpdateCheckResult.Failed
                when (channel) {
                    UpdateChannel.STANDARD -> {
                        val release = parseLatestRelease(body)
                            ?: return@withContext UpdateCheckResult.Failed
                        if (isTestVersion(release.version) || testCodeFromTag(release.version) != null || nextTestSequence(release.version) != null) {
                            return@withContext UpdateCheckResult.UpToDate
                        }
                        if (compareVersions(currentVersion, release.version) > 0) {
                            UpdateCheckResult.UpdateAvailable(release)
                        } else {
                            UpdateCheckResult.UpToDate
                        }
                    }
                    UpdateChannel.TEST, UpdateChannel.TEST_NEXT -> {
                        // 没有可下载 APK 的 Test 预发布：不提示更新。
                        val release = pickLatestTestRelease(body, nextLineage = channel == UpdateChannel.TEST_NEXT)
                            ?: return@withContext UpdateCheckResult.UpToDate
                        val currentRank = testVersionRank(currentVersion)
                            ?: return@withContext UpdateCheckResult.Failed
                        val latestRank = testVersionRank(release.version)
                            ?: return@withContext UpdateCheckResult.Failed
                        if (latestRank > currentRank) {
                            UpdateCheckResult.UpdateAvailable(release)
                        } else {
                            UpdateCheckResult.UpToDate
                        }
                    }
                }
            }
        } catch (_: Exception) {
            UpdateCheckResult.Failed
        }
    }
}
