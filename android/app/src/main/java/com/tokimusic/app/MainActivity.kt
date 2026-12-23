package com.tokimusic.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tokimusic.app.ui.expressive.ExpressiveMusicApp
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    companion object {
        /** 第六轮第 29 项：通知栏媒体卡片点进时直达播放器页。 */
        const val EXTRA_OPEN_PLAYER = "open_player"
    }

    // 第六轮第 29 项：singleTop 下从通知点进走 onNewIntent，把“打开播放器”
    // 的请求发给已在运行的 Compose 界面（冷启动走 onCreate 的初始参数）。
    private val openPlayerRequests = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val openPlayerInitially = intent?.getBooleanExtra(EXTRA_OPEN_PLAYER, false) == true
        setContent { ExpressiveMusicApp(openPlayerInitially = openPlayerInitially, openPlayerRequests = openPlayerRequests) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) openPlayerRequests.tryEmit(true)
    }
}
