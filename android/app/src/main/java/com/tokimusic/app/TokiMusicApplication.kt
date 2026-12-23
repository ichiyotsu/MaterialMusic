package com.tokimusic.app
import android.app.Application
import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.data.api.NeteaseClient
import com.tokimusic.app.data.api.QqClient
import com.tokimusic.app.player.FloatingLyricsController
import com.tokimusic.app.player.PlayerController
class TokiMusicApplication : Application() {
    lateinit var store: SettingsStore; lateinit var api: NeteaseClient; lateinit var qqClient: QqClient; lateinit var player: PlayerController
    internal lateinit var playbackFavorites: com.tokimusic.app.player.PlaybackFavorites
        private set
    lateinit var floatingLyrics: FloatingLyricsController
    override fun onCreate() {
        super.onCreate()
        // 第五轮第 4 项：崩溃捕获越早装越好，初始化阶段的崩溃也要能落盘。
        CrashLog.install(this)
        // 0127 第 9 条：非 Compose 层的本地化文案入口，先于各组件初始化。
        com.tokimusic.app.data.AppStrings.init(this)
        store = SettingsStore(this); api = NeteaseClient(store); qqClient = QqClient(store); player = PlayerController(this)
        playbackFavorites = com.tokimusic.app.player.PlaybackFavorites(store, api)
        // 悬浮歌词（0.1.21 追加）：Application 级控制器，开关关时轮询
        // 只读设置、不建窗；见 player/FloatingLyrics.kt。
        floatingLyrics = FloatingLyricsController(this, store, player).also { it.start() }
    }
}
