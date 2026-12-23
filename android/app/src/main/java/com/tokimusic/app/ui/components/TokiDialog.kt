package com.tokimusic.app.ui.components

import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion

/**
 * 全应用统一弹窗（0.1.21）：结构固定——
 * 左上角 icon → 标题 → 副标题（可省略）→ 正文 → 右下角双按钮
 * （取消 / 确认）。单按钮或带输入的弹窗也走这个组件（正文区放
 * 输入控件，按钮按需只给一个），不留旧 AlertDialog 样式孤岛。
 * 配色全走主题（surfaceContainerHigh / onSurface / error），
 * 深浅模式都成立。
 */
@Composable
fun TokiDialog(
    icon: ImageVector,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = stringResource(R.string.common_cancel),
    confirmDestructive: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = { Icon(icon, contentDescription = null) },
        title = { androidx.compose.material3.Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (subtitle != null) androidx.compose.material3.Text(subtitle)
                content()
            }
        },
        confirmButton = {
            if (confirmText != null && onConfirm != null) {
                TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                    androidx.compose.material3.Text(confirmText,
                        color = if (confirmDestructive && confirmEnabled) MaterialTheme.colorScheme.error else Color.Unspecified)
                }
            }
        },
        dismissButton = {
            if (dismissText != null) TextButton(onClick = onDismiss) { androidx.compose.material3.Text(dismissText) }
        },
    )
}
