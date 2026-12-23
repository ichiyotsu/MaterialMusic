package com.tokimusic.app.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Icon-only control: long press shows [label], which is also the content description.
 * [labelFontFamily]/[labelFontWeight]（本轮 0133 第 3 项）：标签文字的
 * 专用字体——底部胶囊的页名标签（Home / Library）传 Fredoka SemiBold，
 * 其余调用处不传、维持默认。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokiLongPressLabel(
    label: String,
    modifier: Modifier = Modifier,
    labelFontFamily: FontFamily? = null,
    labelFontWeight: FontWeight? = null,
    // 2026-12-13 第 3 项：顶部区域按钮的指示文本改到按钮下方
    // 显示（上方会被屏幕顶边裁掉）；底部/行内按钮维持上方。
    below: Boolean = false,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            if (below) TooltipAnchorPosition.Below else TooltipAnchorPosition.Above,
        ),
        tooltip = { PlainTooltip { TokiText(label, fontFamily = labelFontFamily, fontWeight = labelFontWeight) } },
        state = rememberTooltipState(),
        modifier = modifier,
    ) {
        content()
    }
}
