package com.tokimusic.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.ui.theme.TokiMotion
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.TokiScrollChipBackdrop
import com.tokimusic.app.ui.theme.tokiFaintShadow
import com.tokimusic.app.ui.theme.tokiSpace
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * The one title header for the whole app (TokiStudio 0.1.10).
 * Title uses one text role (headlineMedium Bold); the back key is a 56dp
 * round chip with a 24dp icon. Back chip and title carry the same frost (or
 * the solid fallback) BY DEFAULT — they no longer appear/disappear with
 * scrolling, and the back↔title gap is a fixed 12dp. Text stays onSurface.
 *
 * [strong]（第二轮第 3 项）：标题与底栏同配方——32dp 模糊 + 45% veil。
 * [trailing]：标题行右侧的附加内容（tab 页的头像入口）；结构上贴右边缘——
 * 外层 Row 用 SpaceBetween 分左右两组，标题组贴左、trailing 组贴右，不再
 * 用 weight Spacer 把头像顶过去。
 * [titleAlpha]/[titleOffsetY]（第三轮第 5 项）：只作用在标题 chip 上（淡入 +
 * 上移动画），返回 chip 不参与——歌单详情页滑动时返回按钮一直显示。
 * [titleSolidColor]（第五轮第 25 项）：非空时标题 chip 在磨砂之下先铺一层
 * 不透明底色——详情页滚动后，封面渐变的上端色会透过半透明磨砂让顶栏
 * 看起来还留着封面；不透明底按页面底色（TokiBlack）盖住它。
 * 第六轮第 3 项根因：底色修饰符必须放在 graphicsLayer 之内（之后），
 * 否则 titleAlpha 的淡入淡出只作用于文字、底色永远不透明——进歌单时
 * （alpha 0）文字看不见、黑底整块留在顶栏，就是用户截图里的空黑框。
 * 修饰符顺序是本函数的关键不变量：clip → graphicsLayer → background。
 */
@Composable
fun OverlayTitleHeader(
    title: String,
    onBack: (() -> Unit)?,
    onHeightMeasured: (Dp) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    titleAlpha: Float = 1f,
    titleOffsetY: Float = 0f,
    trailing: (@Composable () -> Unit)? = null,
    titleSolidColor: Color? = null,
    // 第六轮第 1 项：标题组最左侧的插槽（主页左上角源切换下拉入口）——
    // 只在主页双源都启用时传，放在返回 chip 之前，与标题 chip 同样 12dp 间距。
    leading: (@Composable () -> Unit)? = null,
    // 0.1.19 第 1 项：仅设置打开时为 true——顶栏此时才注册成 haze 源，
    // 让 SettingsBackdrop 糊到标题与头像（见 Row 上的注释）。
    captureForBackdrop: Boolean = false,
    // 本轮（0125）第 3 项：标题文字正后方的小徽章（如等级页的 "beta"），
    // 非空时在标题 chip 内、标题文字后渲染；样式与页内小徽章同口径。
    titleBadge: String? = null,
    // 本轮（0133）第 3 项：页名标题（Home / Library）的专用字体——
    // 非空时标题文字用它 + titleFontWeight 渲染（Fredoka SemiBold）；
    // 空 = 现状（主题字体 + Bold）。判定在 TokiMusicApp 侧
    // （isPageNameTitle），本组件只负责应用。
    titleFontFamily: FontFamily? = null,
    titleFontWeight: FontWeight? = null,
    // 2026-12-11：详情页封面主题色——非空时返回 chip 与标题 chip 底
    // 改主题容器色、图标/标题字改主题 on 色；空 = 原玻璃 + onSurface。
    chipContainerColor: Color? = null,
    chipContentColor: Color? = null,
    // 2026-12-13 批次 A 第 4 项：悬浮件淡阴影强度 0→1（详情页
    // 滚动离顶后根层淡入、回顶淡出）；返回/标题 chip 同步，
    // 收藏/关注钮由调用方给 TokiGlassIconButton 传同一值。
    shadowAlpha: Float = 0f,
    // Nested headers are already inside a status-bar-safe sheet.
    includeStatusBarInset: Boolean = true,
    detailEdgeColor: Color? = null,
) {
    val density = LocalDensity.current
    val content = chipContentColor ?: MaterialTheme.colorScheme.onSurface
    val titleShape = RoundedCornerShape(percent = 50)
    // 2026-12-12 第 5 项：二级页顶栏两段式进出——进入时标题先
    // 右移让位（slot 展开）、返回钮再从左侧弹出；退出时返回钮
    // 先弹出去、标题再移回。slotProgress 管标题位移（返回钮槽
    // 宽 0→68dp 含 12dp 间距），chipProgress 管返回钮滑入/出
    // 与透明度；时序先后分明，参数走 Motion token。首帧即二级
    // 页（onBack 非空）直接落位不播；onBack 变空后保留最后的
    // 回调渲染到退出动画结束。
    val slotProgress = remember { Animatable(if (onBack != null) 1f else 0f) }
    val chipProgress = remember { Animatable(if (onBack != null) 1f else 0f) }
    var backComposed by remember { mutableStateOf(onBack != null) }
    var lastOnBack by remember { mutableStateOf(onBack) }
    if (onBack != null) lastOnBack = onBack
    LaunchedEffect(onBack != null) {
        if (onBack != null) {
            backComposed = true
            if (slotProgress.value < 1f) {
                slotProgress.animateTo(1f, TokiMotion.standard())
            }
            if (chipProgress.value < 1f) {
                chipProgress.animateTo(1f, TokiMotion.menuEnter())
            }
        } else if (backComposed) {
            chipProgress.animateTo(0f, TokiMotion.menuExit())
            slotProgress.animateTo(0f, TokiMotion.standard())
            backComposed = false
            lastOnBack = null
        }
    }
    Row(
        modifier
            // 0.1.18 第 17 项曾无条件把顶栏注册为 haze 源，好让设置遮罩
            // 糊到标题与头像；0.1.19 第 1 项定位到这正是标题模糊在正常
            // 使用时消失的根因：hazeSource 子树录进 HazeState 内容层时，
            // 子树内部的 hazeBlur 会被抑制（防递归），而标题 chip / 返回
            // chip 的磨砂（tokiContentGlass，Sources 输入）正好在这个
            // Row 里面——平时 chip 只剩 45% veil 平涂、没有模糊。
            // 改成条件式：只在设置打开（captureForBackdrop）时才注册为
            // 源——那时整个窗口本来就被 SettingsBackdrop 的模糊 + 压暗
            // 盖住，chip 自身磨砂被抑制看不出来，标题与头像照样进设置
            // 模糊（第 17 项的覆盖不丢）；平时不注册，chip 恢复对页面
            // 内容源的正常磨砂。配方不变，只改注册时机。
            .then(if (captureForBackdrop) Modifier.hazeSource(hazeState) else Modifier)
            .fillMaxWidth()
            .onSizeChanged { onHeightMeasured(with(density) { it.height.toDp() }) }
            .then(if (includeStatusBarInset) Modifier.statusBarsPadding() else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = tokiSpace("xl")),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 标题组贴左：返回 chip 与标题 chip 固定 12dp 间距；标题 chip 只取
        // 文字所需宽度（weight fill=false），长标题在组内截断。
        Row(
            Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(tokiSpace("md")))
            }
            if (backComposed && lastOnBack != null) {
                // 槽宽随 slotProgress 展开/收回，标题被推右/移回；
                // 返回钮在槽内随 chipProgress 从左侧弹出/弹回。
                Box(
                    Modifier
                        .width((68f * slotProgress.value).coerceIn(0f, 76f).dp)
                        .graphicsLayer {
                            // The slot masks the sliding chip, but shouldn't crop its settled halo.
                            clip = slotProgress.value < 0.99f || chipProgress.value < 0.99f
                        },
                ) {
                    Box(
                        Modifier.graphicsLayer {
                            translationX = -(1f - chipProgress.value) * 68.dp.toPx()
                            alpha = chipProgress.value.coerceIn(0f, 1f)
                        },
                    ) {
                        TokiScrollBackChip(hazeState, lastOnBack!!, strong = strong, containerColor = chipContainerColor, contentColor = chipContentColor, shadowAlpha = shadowAlpha, detailEdgeColor = detailEdgeColor)
                    }
                }
            }
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 56.dp)
                    // 第六轮第 3 项：底色在 graphicsLayer 之内——与文字一起淡入淡出、
                    // 一起上移；放外面时 alpha 管不到底色，进页会留一个空黑框。
                    // 批次 A 第 4 项：淡阴影同样在 graphicsLayer 之内
                    // （标题隐藏时阴影一起隐形，不留空影），clip 在其后。
                    .graphicsLayer { alpha = titleAlpha; translationY = titleOffsetY }
                    .tokiFaintShadow(shadowAlpha, titleShape, detailChrome = true)
                    .clip(titleShape)
                    .let { if (titleSolidColor != null && chipContainerColor == null) it.background(titleSolidColor, titleShape) else it },
                contentAlignment = Alignment.CenterStart,
            ) {
                TokiScrollChipBackdrop(
                    shape = titleShape,
                    hazeState = hazeState,
                    strong = strong,
                    modifier = Modifier.matchParentSize(),
                    overrideColor = chipContainerColor,
                    detailEdgeColor = detailEdgeColor,
                )
                // Round 3 item 20: the title text crossfades/slides up when the
                // top-bar title switches (Home sections: 主页 / 推荐歌单 / 推荐新歌).
                // 0.1.18 第 6 项：淡入淡出走 effects spec、上下滑走 spatial spec
                //（MD3E motionScheme；之前是手写 tween(300)）。
                            AnimatedContent(
                    targetState = title,
                    transitionSpec = {
                        (fadeIn(TokiMotion.fade()) + slideInVertically(TokiMotion.standard()) { it / 4 }) togetherWith
                            (fadeOut(TokiMotion.fade()) + slideOutVertically(TokiMotion.standard()) { -it / 4 })
                    },
                    label = "headerTitle",
                ) { currentTitle ->
                    Row(
                        Modifier.padding(horizontal = tokiSpace("lg")),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TokiText(
                            currentTitle,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = titleFontWeight ?: FontWeight.Bold,
                            fontFamily = titleFontFamily,
                            color = content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (titleBadge != null) {
                            Box(
                                Modifier.clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                TokiText(
                                    titleBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (trailing != null) {
            // 头像组贴右：与标题组之间至少留 12dp，其余空间由 SpaceBetween 分配。
            Box(Modifier.padding(start = tokiSpace("md"))) {
                trailing()
            }
        }
    }
}

/** Back key: its own 56dp round chip, same frost as the title, always on. */
@Composable
fun TokiScrollBackChip(
    hazeState: HazeState,
    onClick: () -> Unit,
    strong: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    // 批次 A 第 4 项：淡阴影强度（见 OverlayTitleHeader.shadowAlpha）。
    shadowAlpha: Float = 0f,
    detailEdgeColor: Color? = null,
) {
    androidx.compose.material3.FilledTonalIconButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
    }
}

/**
 * 0.1.14 第 5 项：返回 chip 同款磨砂圆钮（56dp 圆 + TokiScrollChipBackdrop
 * + pressScale + 24dp 图标），给顶栏右侧的操作按钮用（歌单收藏星星 /
 * 歌手关注），与返回按钮同一视觉配方。头像入口不在此列（用户没要求）。
 */
@Composable
fun TokiGlassIconButton(
    icon: ImageVector,
    label: String,
    hazeState: HazeState,
    // 2026-12-11：详情页封面主题色（收藏/关注钮）；空 = 原玻璃。
    // 放在 onClick 之前，保证既有尾随 lambda 调用不变。
    containerColor: Color? = null,
    contentColor: Color? = null,
    // 批次 A 第 4 项：淡阴影强度（详情页滚动离顶后淡入）。
    shadowAlpha: Float = 0f,
    detailEdgeColor: Color? = null,
    onClick: () -> Unit,
) {
    androidx.compose.material3.FilledTonalIconButton(onClick = onClick) {
        Icon(icon, contentDescription = label)
    }
}
