package com.tokimusic.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.Dest
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.FredokaFamily
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.tokiPillColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

data class NavBarEntry(val dest: Dest, val icon: ImageVector, val label: Int)

/**
 * 底部悬浮胶囊 tab（纯图标无文字）。2026-12-11 大改版 Phase A：
 * 五区全进胶囊——主页 / 探索 / 媒体库 / 搜索 / 我的（原 2 tab +
 * 独立搜索圆钮 + 顶栏头像的分散入口收拢；搜索圆钮组件保留但不再
 * 上栏，头像保留为「我的」快捷入口）。图标维持 Rounded 实心单套，
 * 选中态只靠胶囊底色（pillColor）表达，图标着色恒为 onSurface。
 */
val navEntries = listOf(
    NavBarEntry(Dest.Home, Icons.Rounded.Home, R.string.nav_home),
    NavBarEntry(Dest.Explore, Icons.Rounded.Explore, R.string.nav_explore),
    NavBarEntry(Dest.Library, Icons.Rounded.LibraryMusic, R.string.nav_media_library),
    NavBarEntry(Dest.Search, Icons.Rounded.Search, R.string.nav_search),
)

/**
 * Narrow-window capsule, TokiStudio 0.1.10 structure.
 *
 * Size animation and clipping are separated: the glass lives on a
 * matchParentSize sibling (the ONLY regular child — the item row — is what
 * sizes the capsule; two matchParentSize children would collapse it to 0,
 * the 0.1.7 vanishing-bar bug). The clip guard sits on the item row: it
 * clips to the row width plus an 8dp slack into the gap before the side
 * button, never on the outer box (clipping the glass box would blacken
 * its edge mid-animation).
 *
 * Glass: frost only, no thick stroke. 0.1.21 第 4 项：玻璃关的实色
 * 适配（3dp primary 描边 + 加宽内边距）已随实色预设整套删除。
 *
 * Phase C 第 1 步：选中指示器从静态 pill 改为独立透镜层（lens）。
 * 第 3 步组合校准：骨架换 Cirro 双边缘果冻——左右边缘各一条
 * Animatable，方向感知分配领先边 300/0.15 / trailing 边 400/0.15
 * （向右切换右边缘领先、向左互换），指示器先被拉长再回缩；质感
 * 保留 Glasmio lift/flex——按下浮起（内容 scale 1.16、lift
 * 250/0、最短保持 0.22s），flex 由中心加速度低通驱动 scaleX
 * （lensFlex，clamp 0.75–1.15），匀速不形变。按住拖动跨 tab
 * 流动（领先边贴手指、另一边 200/0 跟随）、松手落位触发
 * onSelect，普通点按仍直接选。透镜是胶囊玻璃内的 pillColor 底 +
 * 轻高光描边层，玻璃 matchParentSize sibling 结构不动。Pad 同
 * 组件自动受益。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingNavBar(
    current: Dest,
    onSelect: (Dest) -> Unit,
    modifier: Modifier = Modifier,
    glass: Modifier = Modifier,
) {
    androidx.compose.material3.ShortNavigationBar(
        modifier = modifier,
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) {
        navEntries.forEach { entry ->
            androidx.compose.material3.ShortNavigationBarItem(
                selected = current == entry.dest,
                onClick = { onSelect(entry.dest) },
                icon = { Icon(entry.icon, contentDescription = null) },
                label = { androidx.compose.material3.Text(stringResource(entry.label)) },
            )
        }
    }
}

/**
 * Independent round glass button beside the capsule (TokiStudio 0.1.10,
 * after TokiNote's standalone button): 56dp circle, 8dp from the capsule,
 * same glass layer as the capsule. 0.1.21 第 4 项：玻璃关时整圆填
 * primary 的实色形态已随实色预设删除，只剩玻璃形态。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokiSideActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    glass: Modifier,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    if (selected) {
        androidx.compose.material3.FilledIconButton(onClick = onClick, modifier = modifier) {
            Icon(icon, contentDescription = contentDescription)
        }
    } else {
        androidx.compose.material3.FilledTonalIconButton(onClick = onClick, modifier = modifier) {
            Icon(icon, contentDescription = contentDescription)
        }
    }
}

/**
 * 导航项：纯图标，无文字标签。选中底色已移交 lens 透镜层（本项不再
 * 自绘 pill），图标着色恒为 onSurface（深色方案白、浅色方案墨色，
 * 0.1.21 第 7 项）；宽 64dp、高 56dp，图标 24dp。按下反馈由 lens
 * lift 承担：透镜下图标按与透镜中心的接近度放大到 1.16（拖动跨
 * tab 时放大权重随透镜平滑交接），故本项不再挂 pressScale / ripple。
 */
@Composable
private fun NavItem(
    entry: NavBarEntry,
    selected: Boolean,
    onSelect: (Dest) -> Unit,
    itemWidth: Dp,
    centerAnim: Animatable<Float, *>,
    dragCenterPx: Float? = null,
    liftAnim: Animatable<Float, *>,
    itemCenterPx: Float,
    itemWidthPx: Float,
) {
    val haptic = LocalHapticFeedback.current
    val iconTint = MaterialTheme.colorScheme.onSurface
    // 本轮（0133）第 3 项：胶囊本体是纯图标（0.1.19 形态），它唯一
    // 会渲染出来的文字就是长按标签——页名标签（Home / Library）
    // 在这里用 Fredoka SemiBold，与悬浮标题栏的页名同款。
    TokiLongPressLabel(entryLabel(entry), labelFontFamily = FredokaFamily, labelFontWeight = FontWeight.SemiBold) {
        Box(
            modifier = Modifier
                .size(width = itemWidth, height = 56.dp)
                .semantics { this.selected = selected }
                .clickable(indication = null, interactionSource = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(entry.dest)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                entry.icon,
                contentDescription = entryLabel(entry),
                tint = iconTint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val centerNow = dragCenterPx ?: centerAnim.value
                        val proximity =
                            (1f - abs(centerNow - itemCenterPx) / itemWidthPx).coerceIn(0f, 1f)
                        val s = 1f + (TokiMotion.LENS_LIFT_CONTENT_SCALE - 1f) * liftAnim.value * proximity
                        scaleX = s
                        scaleY = s
                    },
            )
        }
    }
}

@Composable
private fun entryLabel(entry: NavBarEntry): String = stringResource(entry.label)
