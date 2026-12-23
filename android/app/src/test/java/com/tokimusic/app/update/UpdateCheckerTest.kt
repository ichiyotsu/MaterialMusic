package com.tokimusic.app.update

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 第三轮第 15 项：版本比较、release 解析与检查流程的回归测试。 */
class UpdateCheckerTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer(); server.start() }
    @After fun tearDown() { server.shutdown() }

    @Test fun compareVersionsNewer() {
        assertTrue(compareVersions("0.1.6", "0.1.7") > 0)
        assertTrue(compareVersions("0.1.9", "0.1.10") > 0)
        assertTrue(compareVersions("0.1.6", "0.2.0") > 0)
        assertTrue(compareVersions("0.1.6", "v0.1.7") > 0)
    }

    @Test fun compareVersionsSameOrOlder() {
        assertEquals(0, compareVersions("0.1.6", "0.1.6"))
        assertEquals(0, compareVersions("v0.1.6", "0.1.6"))
        // -aN/-bN 后缀不参与比较（预发布与正式版同号时不提示更新）。
        assertEquals(0, compareVersions("0.1.6", "0.1.6-b1"))
        assertTrue(compareVersions("0.1.7", "0.1.6") < 0)
    }

    @Test fun standardPrereleasesAreNotLabeledTest() {
        assertFalse(isTestVersion("0.1.30-beta1"))
        assertFalse(isTestVersion("0.2.0-alpha1"))
        assertFalse(isTestVersion("v0.2.0-beta2"))
    }

    @Test fun isTestVersionFalseForStable() {
        assertFalse(isTestVersion("0.1.22"))
        assertFalse(isTestVersion("0.2.0"))
        assertFalse(isTestVersion("v0.1.22"))
        // 旧 -bN 后缀不是 beta/alpha 词，不算测试版本标记。
        assertFalse(isTestVersion("0.1.6-b1"))
    }

    private fun sampleJson(tag: String) = """
        {
          "tag_name": "$tag",
          "body": "1 Android 修复了播放器问题",
          "assets": [
            {"name": "TokiMusic-${tag.removePrefix("v")}.apk", "browser_download_url": "https://example.com/TokiMusic.apk", "size": 27832027},
            {"name": "TokiMusic-${tag.removePrefix("v")}.aab", "browser_download_url": "https://example.com/TokiMusic.aab", "size": 29827677}
          ]
        }
    """.trimIndent()

    @Test fun parseLatestReleaseFindsApk() {
        val release = parseLatestRelease(sampleJson("v0.1.7"))!!
        assertEquals("0.1.7", release.version)
        assertEquals("1 Android 修复了播放器问题", release.notes)
        assertEquals("https://example.com/TokiMusic.apk", release.apkUrl)
    }

    @Test fun parseLatestReleaseCapturesApkSize() {
        val release = parseLatestRelease(sampleJson("v0.1.7"))!!
        assertEquals(27_832_027L, release.apkSizeBytes)
    }

    @Test fun parseLatestReleaseWithoutApkAsset() {
        val release = parseLatestRelease("""{"tag_name": "v0.1.7", "body": "", "assets": []}""")!!
        assertEquals("0.1.7", release.version)
        assertNull(release.apkUrl)
    }

    @Test fun checkForUpdateFindsNewVersion() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(sampleJson("v0.1.7")))
        val result = UpdateChecker.checkForUpdate("0.1.6", "com.tokimusic.app", server.url("releases/latest").toString())
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        assertEquals("0.1.7", (result as UpdateCheckResult.UpdateAvailable).release.version)
    }

    @Test fun checkForUpdateUpToDate() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(sampleJson("v0.1.6")))
        val result = UpdateChecker.checkForUpdate("0.1.6", "com.tokimusic.app", server.url("releases/latest").toString())
        assertEquals(UpdateCheckResult.UpToDate, result)
    }

    @Test fun checkForUpdateFailedOnServerError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("{}"))
        val result = UpdateChecker.checkForUpdate("0.1.6", "com.tokimusic.app", server.url("releases/latest").toString())
        assertEquals(UpdateCheckResult.Failed, result)
    }

    // ---- 更新渠道分离（2026-12-14）：标准版读标准版，测试版读测试版 ----

    @Test fun channelForPackage() {
        assertEquals(UpdateChannel.TEST, updateChannelForPackage("com.tokimusic.test"))
        assertEquals(UpdateChannel.STANDARD, updateChannelForPackage("com.tokimusic.app"))
        assertEquals(UpdateChannel.STANDARD, updateChannelForPackage("com.example.other"))
    }

    @Test fun testCodeFromTagParses() {
        assertEquals(261203, testCodeFromTag("test-261203"))
        assertNull(testCodeFromTag("v0.1.29"))
        assertNull(testCodeFromTag("test-"))
        assertNull(testCodeFromTag("test-2612a3"))
        assertNull(testCodeFromTag("test261203"))
    }

    @Test fun isTestVersionForTestCode() {
        assertTrue(isTestVersion("261203"))
    }

    private fun releasesListJson() = """
        [
          {"tag_name": "v0.1.29", "prerelease": false, "body": "标准版",
           "assets": [{"name": "TokiMusic-0.1.29.apk", "browser_download_url": "https://example.com/std.apk", "size": 100}]},
          {"tag_name": "test-261201", "prerelease": true, "body": "旧测试",
           "assets": [{"name": "TokiMusicTest-261201.apk", "browser_download_url": "https://example.com/261201.apk", "size": 200}]},
          {"tag_name": "test-261203", "prerelease": true, "body": "新测试",
           "assets": [
             {"name": "TokiMusicTest-261203.exe", "browser_download_url": "https://example.com/261203.exe", "size": 300},
             {"name": "TokiMusicTest-261203.apk", "browser_download_url": "https://example.com/261203.apk", "size": 400}
           ]},
          {"tag_name": "test-261299", "prerelease": false, "body": "非预发布不算",
           "assets": [{"name": "TokiMusicTest-261299.apk", "browser_download_url": "https://example.com/261299.apk", "size": 500}]}
        ]
    """.trimIndent()

    @Test fun pickLatestTestReleaseFiltersAndPicksMaxCode() {
        val release = pickLatestTestRelease(releasesListJson())!!
        assertEquals("261203", release.version)
        assertEquals("https://example.com/261203.apk", release.apkUrl)
        assertEquals(400L, release.apkSizeBytes)
    }

    @Test fun pickLatestTestReleaseSkipsDraftAndUnreadyAndroidAssets() {
        val list = """
            [
              {"tag_name":"test-261206","prerelease":true,"draft":true,"assets":[
                 {"name":"TokiMusicTest-261206.apk","browser_download_url":"https://example.com/draft.apk"}]},
              {"tag_name":"test-261205","prerelease":true,"assets":[
                 {"name":"TokiMusicTest-261205.exe","browser_download_url":"https://example.com/windows.exe"}]},
              {"tag_name":"test-261204","prerelease":true,"assets":[
                 {"name":"TokiMusicTest-261204.apk","browser_download_url":"https://example.com/pending.apk","state":"new"}]},
              {"tag_name":"test-261203","prerelease":true,"assets":[
                 {"name":"test-alternate.apk","browser_download_url":"https://example.com/android.apk","state":"uploaded","size":400}]}
            ]
        """.trimIndent()
        val release = pickLatestTestRelease(list)!!
        assertEquals("261203", release.version)
        assertEquals("https://example.com/android.apk", release.apkUrl)
        assertEquals(400L, release.apkSizeBytes)
    }

    @Test fun pickLatestTestReleaseNoneWhenNoTestRelease() {
        assertNull(pickLatestTestRelease("""[{"tag_name": "v0.1.29", "prerelease": false, "assets": []}]"""))
        assertNull(pickLatestTestRelease("[]"))
    }

    @Test fun checkForUpdateTestChannelFindsNewCode() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(releasesListJson()))
        val result = UpdateChecker.checkForUpdate("261202", "com.tokimusic.test", server.url("releases").toString())
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        assertEquals("261203", (result as UpdateCheckResult.UpdateAvailable).release.version)
    }

    @Test fun checkForUpdateTestChannelUpToDateWhenCodeEqual() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(releasesListJson()))
        val result = UpdateChecker.checkForUpdate("261203", "com.tokimusic.test", server.url("releases").toString())
        assertEquals(UpdateCheckResult.UpToDate, result)
    }

    @Test fun checkForUpdateTestChannelUpToDateWhenNoTestRelease() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200)
            .setBody("""[{"tag_name": "v0.1.29", "prerelease": false, "assets": []}]"""))
        val result = UpdateChecker.checkForUpdate("261202", "com.tokimusic.test", server.url("releases").toString())
        assertEquals(UpdateCheckResult.UpToDate, result)
    }

    @Test fun testSequenceSortsNumericallyAndKeepsPlatformAndChannelSeparate() = runBlocking {
        fun asset(version: String, filename: String = "TokiMusic$version.apk", state: String = "uploaded") =
            """{"name":"$filename","state":"$state","browser_download_url":"https://example.com/$filename","size":400}"""
        fun release(tag: String, item: String, prerelease: Boolean = true, draft: Boolean = false) =
            """{"tag_name":"$tag","prerelease":$prerelease,"draft":$draft,"assets":[$item]}"""
        val list = listOf(
            release("test-261203", asset("261203")),
            release("Test.2", asset("Test.2", "TokiMusicTest-Test.2.apk")),
            release("Test.10", asset("Test.10")),
            release("Test.11", asset("Test.11", "TokiMusicTest-Test.11.exe")),
            release("Test.12", asset("Test.12", state = "new")),
            release("Test.13", asset("Test.13"), draft = true),
            release("Test.14", asset("Test.14"), prerelease = false),
            release("Test.15", asset("Test.15", "TokiMusic-Test.15.apk")),
            release("Test.00", asset("Test.00")),
        ).joinToString(",", "[", "]")
        assertEquals("Test.10", pickLatestTestRelease(list)?.version)
        assertTrue(isTestVersion("Test.10"))
        assertFalse(isTestVersion("Test.00"))
        for (current in listOf("261219", "Test.2", "Test.10", "Test.11")) {
            server.enqueue(MockResponse().setResponseCode(200).setBody(list))
            val result = UpdateChecker.checkForUpdate(current, "com.tokimusic.test", server.url("releases").toString())
            if (current == "261219" || current == "Test.2") {
                assertEquals("Test.10", (result as UpdateCheckResult.UpdateAvailable).release.version)
            } else {
                assertEquals(UpdateCheckResult.UpToDate, result)
            }
        }
        server.enqueue(MockResponse().setResponseCode(200).setBody(release("Test.100", asset("Test.100"), prerelease = false)))
        assertEquals(
            UpdateCheckResult.UpToDate,
            UpdateChecker.checkForUpdate("0.2.1", "com.tokimusic.app", server.url("latest").toString()),
        )
    }


    @Test fun separateSigningLineageNeverCrossesExistingUpdateTracks() = runBlocking {
        fun release(tag: String, n: Int, prerelease: Boolean = true) =
            """{"tag_name":"$tag","prerelease":$prerelease,"assets":[{"name":"TokiMusicTest.$n.apk","browser_download_url":"https://example.com/$n.apk","state":"uploaded"}]}"""
        val list = listOf(release("Test.30", 30), release("preview-Test.22", 22),
            release("preview-Test.23", 24), release("preview-Test.24", 24, false))
            .joinToString(",", "[", "]")
        assertEquals("Test.30", pickLatestTestRelease(list)?.version)
        assertEquals("Test.22", pickLatestTestRelease(list, nextLineage = true)?.version)
        assertEquals(UpdateChannel.TEST_NEXT, updateChannelForPackage("com.tokimusic.test.next"))
        server.enqueue(MockResponse().setBody(list))
        val next = UpdateChecker.checkForUpdate("Test.21", "com.tokimusic.test.next", server.url("/releases").toString())
        assertEquals("Test.22", (next as UpdateCheckResult.UpdateAvailable).release.version)
        // The same already-installed version must not trigger a second update.
        server.enqueue(MockResponse().setBody(list))
        assertEquals(UpdateCheckResult.UpToDate,
            UpdateChecker.checkForUpdate("Test.22", "com.tokimusic.test.next", server.url("/releases").toString()))
        // A new-lineage prerelease is invisible to a legacy test installation.
        server.enqueue(MockResponse().setBody("[" + release("preview-Test.22", 22) + "]"))
        assertEquals(UpdateCheckResult.UpToDate,
            UpdateChecker.checkForUpdate("261020", "com.tokimusic.test", server.url("/releases").toString()))
        server.enqueue(MockResponse().setBody(release("preview-Test.22", 22)))
        assertEquals(UpdateCheckResult.UpToDate,
            UpdateChecker.checkForUpdate("0.2.1", "com.tokimusic.mobile", server.url("/latest").toString()))
    }
}
