package com.tokimusic.app.ui.settings

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tokimusic.app.ui.theme.TokiPlayKey
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.tokimusic.app.data.AppLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.viewinterop.AndroidView
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.OverlayTitleHeader
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.app.CrashLog
import com.tokimusic.app.data.local.LocalBucket
import com.tokimusic.app.data.local.displayName
import com.tokimusic.app.data.local.formatFileSize
import com.tokimusic.app.player.FLOATING_LYRICS_MAX_TEXT_SP
import com.tokimusic.app.player.FLOATING_LYRICS_MIN_TEXT_SP
import com.tokimusic.app.player.FLOATING_LYRICS_MIN_OPACITY
import com.tokimusic.app.player.clampFloatingOpacity
import com.tokimusic.app.player.clampFloatingHorizontalFraction
import com.tokimusic.app.player.clampFloatingTextSizeSp
import com.tokimusic.app.player.clampFloatingTopFraction
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.player.PlayerLayoutEditorDialog
import com.tokimusic.app.ui.AuthState
import com.tokimusic.app.data.model.MusicSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tokimusic.app.ui.components.Avatar
import com.tokimusic.app.ui.components.TokiSlider
import com.tokimusic.app.ui.components.TokiSwitch
import com.tokimusic.app.ui.components.TokiDialog
import com.tokimusic.app.ui.components.SegmentPosition
import com.tokimusic.app.ui.components.SettingsRow
import com.tokimusic.app.ui.components.TokiLongPressLabel
import com.tokimusic.app.ui.components.defaultCustomId
import com.tokimusic.app.ui.components.positionOf
import com.tokimusic.app.ui.components.segmentedCorners
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.tokimusic.app.ui.theme.tokiPageColor
import com.tokimusic.app.ui.theme.FredokaFamily
import com.tokimusic.app.ui.components.detailListRowShape
import com.tokimusic.app.ui.components.BetaBadge
import com.tokimusic.app.ui.components.MusicSourceCard
import com.tokimusic.app.ui.components.SourceActionIcon
import com.tokimusic.app.ui.components.NeteaseBadgeBackground
import com.tokimusic.app.ui.components.QqBadgeBackground
import com.tokimusic.app.ui.theme.ThemePreferences
import com.tokimusic.app.BuildConfig
import com.tokimusic.app.update.UpdateCheckResult
import com.tokimusic.app.update.UpdateChecker
import com.tokimusic.app.update.UpdatePrompt
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.tokimusic.app.ui.components.TokiGlassDropdown
import com.tokimusic.app.ui.components.dropdownRegionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntRect
import com.tokimusic.app.ui.components.TokiText

// 本轮（0127）第 6 条：「个性化」改名「设计」、「Toki 账号」改名「账号」
// （枚举名保持 Personalize / Account 不动，只改显示名；账号带 beta 徽章，
// 见一级页入口行与二级页标题行的 BetaBadge）。
private enum class SettingsSub(@StringRes val titleRes: Int) { General(R.string.settings_general), Sources(R.string.settings_sources), Storage(R.string.settings_storage), Personalize(R.string.settings_design), Playback(R.string.settings_playback_page), StatusBarLyrics(R.string.settings_floating_lyrics), Account(R.string.settings_account), About(R.string.settings_about_page) }


/**
 * 0.1.13 第 20 项：二级页面的行底卡——与设置主页同款（28dp 圆角、
 * surfaceContainer 底、4dp 外边距 + 24dp 内边距），每组内容一张卡。
 */
@Composable
/**
 * 0.1.15 第 21 项：二级页的表改分段圆角——同组相邻卡片按位置传
 * position（首上 28 / 下 4，中 4，末上 4 / 下 28，单项 28，
 * 见 ui.components.segmentedCorners）；组内间距由弹窗 LazyColumn
 * 的 spacedBy(4.dp) 给（见 SettingsSheet）。
 * 0.1.17 第 7 项：[onClick] 非空时用 M3 的 Card(onClick)——涟漪
 * 按卡片形状裁剪、撑满整个栏位；之前把 clickable 放在行内 Row
 * 上，涟漪只盖卡片内边距以内的区域。
 */
private fun SettingsSubCard(
    position: SegmentPosition = SegmentPosition.Single,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = detailListRowShape(position)
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    val scheme = MaterialTheme.colorScheme
    val colors = CardDefaults.cardColors(
        containerColor = scheme.surfaceContainer,
        contentColor = scheme.onSurface,
    )
    val rowContent: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), content = content)
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors, content = rowContent)
    } else {
        Card(modifier = modifier, shape = shape, colors = colors, content = rowContent)
    }
}

/**
 * 0.1.16 第 2 条：设置板块的首次淡入上浮——220ms 淡入 + 上浮
 * 12dp，按 index 依次延迟 45ms 一档。只播一次：播过的组记进
 * sheet 作用域的 shown 集，列表重建（如二级页切换回来）时直接
 * 显示，不重播。用 graphicsLayer（不占布局），列表高度不跳；
 * 动画期间内容在槽位里淡入，不影响滚动。
 */
@Composable
private fun settingsGroupEnterModifier(
    key: String,
    index: Int,
    shown: MutableSet<String>,
): Modifier {
    var visible by remember { mutableStateOf(key in shown) }
    LaunchedEffect(Unit) {
        if (key !in shown) {
            // stagger 延迟后入场：透明度 tween200、位移 standard
            // 300/0.1（Cirro 分工），不再双 tween。
            kotlinx.coroutines.delay(index * 45L)
            shown += key
            visible = true
        }
    }
    val density = LocalDensity.current
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = TokiMotion.fade(),
        label = "settings-group-alpha",
    )
    val offsetYPx by animateFloatAsState(
        targetValue = if (visible) 0f else with(density) { 12.dp.toPx() },
        animationSpec = TokiMotion.standard(),
        label = "settings-group-offset",
    )
    return Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = offsetYPx
    }
}

/** Full-screen Mine destination with its own pinned title and nested back stack. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsPage(
    vm: AppViewModel,
    theme: ThemePreferences,
    onTheme: (ThemePreferences) -> Unit,
    onClose: () -> Unit,
    pad: Boolean,
    active: Boolean,
    initialSection: String? = null,
) {
    var sub by remember(initialSection) { mutableStateOf(SettingsSub.entries.firstOrNull { it.name == initialSection }) }
    var showLayoutEditor by remember { mutableStateOf(false) }
    // 0.1.16 第 2 条：一级页各板块首次淡入上浮只播一次——播过的组
    // 记在这里（「我的」页面作用域）；二级页切换会重建 LazyColumn，回来
    // 时已播过的组直接显示（切换本身已有 AnimatedContent 过渡）。
    val shownGroups = remember { mutableStateSetOf<String>() }
    // 大排查 B3：各页滚动位置分开记——AnimatedContent 切换会重建
    // LazyColumn，0.1.16 第 2 条之前滚动回到顶部（0.1.15 时是同一
    // 个列表切内容，位置保留的）。状态记在「我的」作用域的 map 里、
    // 按 sub 取（null = 一级页），切页时恢复各自的位置；过渡本身
    // 不受影响（新旧内容各拿各的状态）。
    val listStates = remember { mutableMapOf<SettingsSub?, LazyListState>() }
    val backToParent = {
        if (initialSection != null && sub?.name == initialSection) onClose()
        else sub = when (sub) {
            SettingsSub.StatusBarLyrics -> SettingsSub.Playback
            else -> null
        }
    }
    val profile by vm.profile.collectAsState()
    val authState by vm.authState.collectAsState()
    // 第六轮第 1/19 项：QQ 登录态与源启用开关（供 logo 行与确认弹窗用）。
    val qqProfile by vm.qqProfile.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    // 0.1.13 第 4 项：QQ 是否登录只看凭证（见 AppViewModel.qqLoggedIn）。
    val qqLoggedIn by vm.qqLoggedIn.collectAsState()
    val qqAuthState by vm.qqAuthState.collectAsState()
    // 0.1.13 第 18 项：自定义头像 / 显示名 / ID。
    val customAvatarPath by vm.customAvatarPath.collectAsState()
    val customDisplayName by vm.customDisplayName.collectAsState()
    val customUserId by vm.customUserId.collectAsState()
    var showLogin by remember { mutableStateOf(false) }
    var showQqLogin by remember { mutableStateOf(false) }
    // 大排查 S3：音质偏好是 SharedPreferences 直值（不是 Compose
    // 状态），音频页用这份本地 state 驱动单选——直接读偏好点选后不
    // 触发重组，圆点看起来没动。放这里（SettingsPage 的组合作用域），
    // 因为 LazyColumn 的 content 构建块不是 @Composable 作用域，
    // audioSection 里不能直接 remember。
    var audioQuality by remember { mutableStateOf(vm.store.audioQuality) }
    // 第六轮第 19 项：开关 / 退出登录的二次确认（AlertDialog 弹窗，
    // Q12-2 定弹窗而非底部 sheet）。
    var sourceConfirm by remember { mutableStateOf<SourceConfirm?>(null) }
    val pageColor = tokiPageColor()
    val hazeState = remember { HazeState() }
    var dropdownRegion by remember { mutableStateOf<IntRect?>(null) }
    val activeSub = sub
    val navigateBack = if (activeSub != null) backToParent else onClose
    BackHandler(enabled = active, onBack = navigateBack)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pageColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            if (initialSection != null) {
                androidx.compose.material3.TopAppBar(
                    title = { Text(stringResource(activeSub?.titleRes ?: R.string.settings_my)) },
                    navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.Rounded.Close, stringResource(R.string.common_back)) } },
                )
            } else OverlayTitleHeader(
                title = stringResource(activeSub?.titleRes ?: R.string.settings_my),
                onBack = navigateBack,
                onHeightMeasured = {},
                hazeState = hazeState,
                strong = true,
                titleFontFamily = if (activeSub == null) FredokaFamily else null,
                titleFontWeight = if (activeSub == null) FontWeight.SemiBold else null,
                titleBadge = if (activeSub == SettingsSub.Account) "beta" else null,
                shadowAlpha = 0.8f,
            )
            Box(
                Modifier.weight(1f)
                    .align(Alignment.CenterHorizontally)
                    .then(if (pad) Modifier.widthIn(max = 720.dp) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = if (pad) 24.dp else 16.dp)
                    .onGloballyPositioned { dropdownRegion = it.dropdownRegionInWindow() }
                    .hazeSource(hazeState),
            ) {
                Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = sub,
                    transitionSpec = {
                        if (theme.reduceMotion) {
                            (androidx.compose.animation.EnterTransition.None togetherWith
                                androidx.compose.animation.ExitTransition.None).using(null)
                        } else if (targetState != null &&
                            !(initialState == SettingsSub.StatusBarLyrics && targetState == SettingsSub.Playback)
                        ) {
                            (slideInHorizontally(TokiMotion.push()) { it } + fadeIn(TokiMotion.fade())) togetherWith
                                (slideOutHorizontally(TokiMotion.push()) { -it } + fadeOut(TokiMotion.fade()))
                        } else {
                            (slideInHorizontally(TokiMotion.pop()) { -it } + fadeIn(TokiMotion.fade())) togetherWith
                                (slideOutHorizontally(TokiMotion.pop()) { it } + fadeOut(TokiMotion.fade()))
                        }
                    },
                    label = "settings-sub-page",
                    modifier = Modifier.fillMaxSize(),
                ) { targetSub ->
                Box(Modifier.fillMaxSize()) {
                // 大排查 B3：本页的滚动状态从 sheet 作用域的 map 里取（没有
                // 就新建一个记进去），进出二级页不再丢位置。
                val listState = remember(targetSub) { listStates.getOrPut(targetSub) { LazyListState() } }
                // 本轮（0124）第 1 项：自研回弹已移除，列表回到平台默认 overscroll。
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // 本轮（0128）第 1 条：顶 padding 12dp——与组间
                    // spacedBy(12.dp) 相等，标题栏到第一组的间距与组间
                    // 距一致（旧实现顶 padding 为 0，只剩标题 chip 在
                    // 64dp 栏内居中的约 4dp 视觉间隙）；底 padding
                    // 24dp 是滚到底时末组离屏底的呼吸位（在列表内，
                    // 不是旧实现那种列表外的空带）。
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    // 0.1.16 第 2 条：组间统一 12dp——每组是一个 item，
                    // 间距全由这里的 spacedBy(12.dp) 给；组内分段圆角的
                    // 4dp 细缝在组内 Column 里给（见 mainSections 与各
                    // 二级页 section）。标题/说明文字不再自带上下边距。
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (targetSub) {
                        null -> mainSections(
                            vm, profile, authState, customAvatarPath, customDisplayName, customUserId,
                            shownGroups,
                        ) { sub = it }
                        SettingsSub.General -> generalSection(vm, { dropdownRegion }, hazeState)
                        SettingsSub.Sources -> sourceSections(
                            vm, profile, authState, qqProfile, neteaseEnabled, qqEnabled, qqLoggedIn, qqAuthState,
                            onShowLogin = { showLogin = true },
                            onShowQqLogin = { showQqLogin = true },
                            onRequestConfirm = { sourceConfirm = it },
                        )
                        SettingsSub.Storage -> storageSection(vm)
                        SettingsSub.Personalize -> personalizeSection(theme, onTheme) {
                            showLayoutEditor = true
                        }
                        SettingsSub.Playback -> {
                            item { DesignHeading(stringResource(R.string.settings_audio)) }
                            audioSection(vm, audioQuality) { audioQuality = it; vm.store.audioQuality = it }
                            item { DesignHeading(stringResource(R.string.settings_lyrics)) }
                            lyricsSection(vm) { sub = SettingsSub.StatusBarLyrics }
                        }
                        SettingsSub.StatusBarLyrics -> item {
                            StatusBarLyricsControls(vm) { sub = SettingsSub.Playback }
                        }
                        SettingsSub.About -> aboutSection(vm)
                        SettingsSub.Account -> accountSection(vm)
                    }
                }
                // 本轮：顶部 24dp 淡出按滚动状态恢复——0.1.21 为修「第一个
                // 栏自带渐变」把整层删掉后，滚动态下内容顶边是硬切、顶栏
                // 边缘没有任何模糊/淡出。现在只在列表已离开顶部（能往回
                // 滚）时画顶部淡出，停在顶部时不画（0.1.21 的修复不回退）；
                // 一级页与各二级页都适用。
                val showTopFade by remember { androidx.compose.runtime.derivedStateOf { listState.canScrollBackward } }
                if (showTopFade) {
                    Box(
                        Modifier.fillMaxWidth().height(24.dp).align(Alignment.TopCenter).background(
                            Brush.verticalGradient(listOf(pageColor, Color.Transparent)),
                        ),
                    )
                }
                // 本轮（0124）第 3 项：底部淡出带原先无条件绘制——主页面
                // 内容不满一屏（不用滚）时，列表底也压着一条 24dp 的
                // Transparent→sheetBg 渐变带，玻璃模式下 sheetBg 是半透明
                //  veil 色、带下又透出 85dp 玻璃模糊，视觉上就是页底一条
                // 「莫名的条」。与顶带同口径：仅当列表还能向下滚
                // （canScrollForward）时才画，内容到底/不满屏不画。
                // 本轮（0128）第 1 条 b：淡出改为一级页与全部二级页都画
                // （0124 第 3 项当时只给一级页）——内容 Box 的 bottom
                // padding 已去掉，淡出锚点就是屏幕真底边。
                val showBottomFade by remember { derivedStateOf { listState.canScrollForward } }
                if (showBottomFade) {
                    Box(
                        Modifier.fillMaxWidth().height(24.dp).align(Alignment.BottomCenter).background(
                            Brush.verticalGradient(listOf(Color.Transparent, pageColor)),
                        ),
                    )
                }
                }
                }
                }
                // 0.1.16 第 2 条：登录弹窗移出 LazyColumn——之前是零高度的
                // list item，spacedBy(12.dp) 下会在列表底多出空隙；
                // AlertDialog 是独立窗口，放哪里渲染都一样。
                if (showLayoutEditor && activeSub == SettingsSub.Personalize) {
                    PlayerLayoutEditorDialog(vm, onDismiss = { showLayoutEditor = false })
                }
                if (showLogin) LoginDialog(vm) { showLogin = false }
                if (showQqLogin) QqSmsLoginDialog(vm, onDismiss = { showQqLogin = false })
                // 第六轮第 19 项：开关 / 退出登录的二次确认弹窗（AlertDialog，
                // 默认内容边距 24dp 横向，与页边距一致）。
                sourceConfirm?.let { confirm ->
                    SourceConfirmDialog(
                        confirm = confirm,
                        onDismiss = { sourceConfirm = null },
                        onConfirm = {
                            when (confirm) {
                                is SourceConfirm.Toggle -> vm.setSourceEnabled(confirm.source, confirm.enable)
                                is SourceConfirm.Logout -> when (confirm.source) {
                                    MusicSource.NETEASE -> vm.logout()
                                    MusicSource.QQ -> vm.qqLogout()
                                    // LOCAL / YouTubeMusic have no login to log out of (no confirm dialog offers it).
                                    MusicSource.LOCAL -> Unit
                                    MusicSource.YOUTUBEMUSIC -> Unit
                                }
                            }
                            sourceConfirm = null
                        },
                    )
                }
            }
        }
    }

}

/** 第六轮第 19 项：源开关 / 退出登录的二次确认（弹窗，Q12-2）。 */
private sealed interface SourceConfirm {
    data class Toggle(val source: MusicSource, val enable: Boolean) : SourceConfirm
    data class Logout(val source: MusicSource) : SourceConfirm
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.mainSections(
    vm: AppViewModel,
    profile: com.tokimusic.app.data.model.UserProfile?,
    authState: AuthState,
    customAvatarPath: String,
    customDisplayName: String,
    customUserId: String,
    shownGroups: MutableSet<String>,
    onOpenSub: (SettingsSub) -> Unit,
) {
    mainAccountSections(vm, profile, authState, customAvatarPath, customDisplayName, customUserId, shownGroups) {
        onOpenSub(SettingsSub.Sources)
    }
    mainEntrySections(shownGroups, onOpenSub)
}

private val MineRowIconInset = 24.dp

/** Profile editing stays on Mine; login and source actions are in Sources. */
private fun LazyListScope.mainAccountSections(
    vm: AppViewModel,
    profile: com.tokimusic.app.data.model.UserProfile?,
    authState: AuthState,
    customAvatarPath: String,
    customDisplayName: String,
    customUserId: String,
    shownGroups: MutableSet<String>,
    onOpenSources: () -> Unit,
) {
    item {
        // 0.1.16 第 2 条：头像卡是第一组（stagger 第 0 档）；组间
        // 12dp 由 LazyColumn 的 spacedBy 给，顶上不再另加 Spacer
        // （标题行底边距 12dp 就是顶上间距）。
        // 0.1.13 第 18 项：头像 / 显示名 / ID 自定义（Tokinote 方案——
        // 头像用图片选择器挑图后拷进应用私有目录，显示名与 ID 用展开的
        // OutlinedTextField 编辑，保存即生效）。
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var editing by remember { mutableStateOf(false) }
        // 0.1.17 第 16 项：展开 chevron 的旋转角（0° 收起 / 180° 展开），
        // 放在 Card 外层记，避免在 profile 条件分支里记动画状态。
        val chevronRotation by animateFloatAsState(
            targetValue = if (editing) 180f else 0f,
            animationSpec = TokiMotion.standard(),
            label = "editChevron",
        )
        // 0.1.21：编辑区预填当前登录用户的真实值——User 预填昵称
        // （自定义名优先）、ID 预填默认 ID（自定义优先）；未登录时
        // 编辑区不展开（profile == null 才有编辑按钮），卡面本身
        // 显示明确的未登录态，不留空白假装有值。
        var nameDraft by remember(customDisplayName, profile?.nickname) {
            mutableStateOf(customDisplayName.ifBlank { profile?.nickname ?: "" })
        }
        var idDraft by remember(customUserId, profile?.uid) {
            mutableStateOf(
                if (profile == null) customUserId
                else customUserId.ifBlank { defaultCustomId(vm.store.firstLoginMs, profile.uid) },
            )
        }
        val avatarPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val path = saveProfileAvatar(context, uri)
                    if (path != null) {
                        vm.setCustomAvatarPath(path)
                        Toast.makeText(context, context.getString(R.string.settings_avatar_changed), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.settings_avatar_change_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        // 批次 B 第 8 项：头像卡同走面板主题玻璃底。
        val avatarSheetGlass = LocalTokiSheetGlass.current
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .then(settingsGroupEnterModifier("main-avatar", 0, shownGroups))
                .then(
                    if (avatarSheetGlass != null) {
                        Modifier.tokiSheetButtonGlass(
                            avatarSheetGlass.hazeState,
                            avatarSheetGlass.veilColor,
                            RoundedCornerShape(20.dp),
                        )
                    } else {
                        Modifier
                    },
                ),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (avatarSheetGlass != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = avatarSheetGlass?.contentColor ?: MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(Modifier.padding(MineRowIconInset), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    // 0.1.21：头像加一圈约 25% 透明度的柔和阴影环——
                    // 账户卡渐变去掉后头像容易融进纯色背景，靠这圈
                    // 阴影把头像从背景里分出来（深浅模式同值成立）。
                    Box(
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.25f),
                        ),
                    ) {
                        // The avatar is a shortcut to Sources, not a second login action.
                        Box(
                            if (profile == null || authState == AuthState.Expired) {
                                Modifier.clip(CircleShape).clickable(onClick = onOpenSources)
                            } else {
                                Modifier
                            },
                        ) {
                            Avatar(
                                url = customAvatarPath.ifBlank { profile?.avatarUrl.orEmpty() },
                                size = 64,
                                defaultImage = painterResource(R.drawable.toki_default_avatar),
                            )
                        }
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.settings_change_avatar),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    TokiText(
                        customDisplayName.ifBlank { profile?.nickname ?: stringResource(R.string.settings_not_logged_in) },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    // 0.1.21（用户追加）：头像旁不再重复显示 UID/ID——
                    // 下方编辑区已有 User/ID 两栏，头像旁只留昵称；
                    // 未登录时保留扫码登录提示行。
                    if (profile == null) {
                        TokiText(
                            stringResource(R.string.settings_login_hint_qr),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (profile != null) {
                    // 0.1.17 第 16 项：文字“编辑”按钮改成展开 chevron
                    // icon，旋转 180° 表示展开/收起。
                    IconButton(onClick = { editing = !editing }) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (editing) stringResource(R.string.settings_collapse) else stringResource(R.string.settings_edit),
                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }
            // 0.1.17 第 16 项：编辑区展开/收起用 AnimatedVisibility
            //（淡入 + 纵向展开 / 淡出 + 纵向收起），不再生硬跳变。
            AnimatedVisibility(
                visible = editing && profile != null,
                enter = fadeIn(TokiMotion.fade()) +
                    expandVertically(TokiMotion.standard()),
                exit = fadeOut(TokiMotion.exitTween()) +
                    shrinkVertically(TokiMotion.exitTween()),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { TokiText("User") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = idDraft,
                        onValueChange = { idDraft = it },
                        label = { TokiText("ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // 0.1.17 第 16 项：保存/取消按钮居右对齐。
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    ) {
                        Button(
                            onClick = {
                                vm.setCustomDisplayName(nameDraft.trim())
                                vm.setCustomUserId(idDraft.trim())
                                editing = false
                            },
                            Modifier.height(56.dp),
                        ) { TokiText(stringResource(R.string.settings_save)) }
                        OutlinedButton(
                            onClick = {
                                nameDraft = customDisplayName.ifBlank { profile?.nickname ?: "" }
                                idDraft = if (profile == null) customUserId
                                    else customUserId.ifBlank { defaultCustomId(vm.store.firstLoginMs, profile.uid) }
                                editing = false
                            },
                            Modifier.height(56.dp),
                        ) { TokiText(stringResource(R.string.common_cancel)) }
                    }
                }
            }
        }
    }
    // 0.1.16 第 2 条：过期提示是独立一组（stagger 第 2 档），上下
    // 8dp 边距删掉——组间 12dp 由 spacedBy 给。
    if (authState == AuthState.Expired) item {
        // Open Sources to re-authenticate with the existing QR flow.
        Card(
            onClick = onOpenSources,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .then(settingsGroupEnterModifier("main-expired", 2, shownGroups)),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        ) {
            TokiText(
                stringResource(R.string.login_expired_qr),
                Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private fun LazyListScope.sourceSections(
    vm: AppViewModel,
    profile: com.tokimusic.app.data.model.UserProfile?,
    authState: AuthState,
    qqProfile: com.tokimusic.app.data.api.QqProfile?,
    neteaseEnabled: Boolean,
    qqEnabled: Boolean,
    qqLoggedIn: Boolean,
    qqAuthState: AuthState,
    onShowLogin: () -> Unit,
    onShowQqLogin: () -> Unit,
    onRequestConfirm: (SourceConfirm) -> Unit,
) {
    item(key = "netease-source") {
        SourceRow(
            name = "NeteaseMusic",
            iconRes = R.drawable.ic_source_netease,
            iconTint = NeteaseBadgeBackground,
            accountText = profile?.let { "UID ${it.uid}" },
            // Offline startup may skip account lookups; keep saved credentials usable.
            loggedIn = profile != null || (!neteaseEnabled && !qqEnabled && vm.store.cookie.isNotBlank()),
            expired = authState == AuthState.Expired,
            enabled = neteaseEnabled,
            onToggle = { onRequestConfirm(SourceConfirm.Toggle(MusicSource.NETEASE, it)) },
            onLogout = { onRequestConfirm(SourceConfirm.Logout(MusicSource.NETEASE)) },
            onLogin = onShowLogin,
        )
    }
    item(key = "qq-music-source") {
        SourceRow(
            name = "QQMusic",
            iconRes = R.drawable.ic_source_qq,
            iconTint = QqBadgeBackground,
            accountText = qqProfile?.let { p ->
                if (p.musicId.isNotBlank()) "${p.nickname} · ID ${p.musicId}" else p.nickname
            },
            loggedIn = qqLoggedIn,
            expired = qqAuthState == AuthState.Expired,
            enabled = qqEnabled,
            onToggle = { onRequestConfirm(SourceConfirm.Toggle(MusicSource.QQ, it)) },
            onLogout = { onRequestConfirm(SourceConfirm.Logout(MusicSource.QQ)) },
            onLogin = onShowQqLogin,
        )
    }
    item(key = "lx-custom-source") { com.tokimusic.app.lx.LxSourceSettingsRow(vm.lxSources) }
}

/** Settings entries in navigation order. */
private fun LazyListScope.mainEntrySections(
    shownGroups: MutableSet<String>,
    onOpenSub: (SettingsSub) -> Unit,
) {
    // Codesign: browsing/listening settings first, then app management.
    item(key = "settings-listening-entries") {
        Column(
            Modifier.fillMaxWidth().then(settingsGroupEnterModifier("main-listening", 3, shownGroups)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SubRow(stringResource(R.string.settings_playback_page), onClick = { onOpenSub(SettingsSub.Playback) }, position = SegmentPosition.First, icon = Icons.Rounded.PlayCircleOutline)
            SubRow(stringResource(R.string.settings_design), onClick = { onOpenSub(SettingsSub.Personalize) }, position = SegmentPosition.Middle, icon = Icons.Rounded.Palette)
            SubRow(stringResource(R.string.settings_sources), onClick = { onOpenSub(SettingsSub.Sources) }, position = SegmentPosition.Last, icon = Icons.Rounded.GraphicEq)
        }
    }
    item(key = "settings-management-entries") {
        Column(
            Modifier.fillMaxWidth().then(settingsGroupEnterModifier("main-management", 4, shownGroups)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SubRow(stringResource(R.string.settings_general), onClick = { onOpenSub(SettingsSub.General) }, position = SegmentPosition.First, icon = Icons.Rounded.Settings)
            SubRow(stringResource(R.string.settings_storage), onClick = { onOpenSub(SettingsSub.Storage) }, position = SegmentPosition.Middle, icon = Icons.Rounded.Storage)
            SubRow(stringResource(R.string.settings_account), onClick = { onOpenSub(SettingsSub.Account) }, position = SegmentPosition.Middle, badge = "beta", icon = Icons.Rounded.PersonOutline)
            SubRow(stringResource(R.string.settings_about_page), onClick = { onOpenSub(SettingsSub.About) }, position = SegmentPosition.Last, icon = Icons.Rounded.Info)
        }
    }
}

/**
 * 设置入口行（第 8 项，TokiNote 我的页 function card 做法）：28dp 圆角
 * surface 容器底卡，标题 + 右侧 chevron，64dp 高。
 * 0.1.15 第 21 项：五入口行同组分段圆角（通用首项、成就末项，中间 4dp）。
 */
@Composable
private fun SubRow(
    title: String,
    onClick: () -> Unit,
    position: SegmentPosition = SegmentPosition.Single,
    // 本轮（0127）第 6 条：标题后的小徽章（如「账号」的 "beta"），
    // 非空时在标题正后方渲染；样式与音乐等级徽章同款（见 BetaBadge）。
    badge: String? = null,
    // 本轮（0136）第 10 条：选中态——Pad 主从布局下入口列落位成
    // 主栏后，当前打开的二级页入口要可辨：卡底换 primaryContainer、
    // 标题与 chevron 换 onPrimaryContainer（M3 选中卡口径，与
    // 歌手页 SectionPill 选中 = 主色系的既有做法同族）。手机不传。
    selected: Boolean = false,
    showChevron: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    // 批次 B 第 8 项：入口卡底走面板主题玻璃（模糊 + 封面主题
    // 色）；选中态（Pad 主从）改 accent 填充 + 成对字色。
    val sheetGlass = LocalTokiSheetGlass.current
    val cardShape = detailListRowShape(position)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            .then(
                if (sheetGlass != null && !selected) {
                    Modifier.tokiSheetButtonGlass(sheetGlass.hazeState, sheetGlass.veilColor, cardShape)
                } else {
                    Modifier
                },
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = when {
                selected -> sheetGlass?.accentColor ?: MaterialTheme.colorScheme.primaryContainer
                sheetGlass != null -> Color.Transparent
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = when {
                selected -> sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer
                sheetGlass != null -> sheetGlass.contentColor
                else -> MaterialTheme.colorScheme.onSurface
            },
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = if (icon != null) MineRowIconInset else 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(MineRowIconInset))
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                TokiText(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer else Color.Unspecified,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) BetaBadge(Modifier.padding(start = 8.dp))
            }
            if (showChevron) Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (selected) sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 0.1.13 第 18 项：把图片选择器挑到的头像拷进应用私有目录
 * （Tokinote 的 Attachments.copyImage 做法），返回绝对路径，失败返回 null。
 */
suspend fun saveProfileAvatar(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(context.filesDir, "profile_avatar.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        file.absolutePath
    }.getOrNull()
}

private fun androidx.compose.foundation.lazy.LazyListScope.generalSection(
    vm: AppViewModel,
    dropdownRegion: () -> IntRect?,
    hazeState: HazeState,
) {
    languageSettingsItem(dropdownRegion, hazeState)
    // 0.1.17 第 7 项：通用页备注文本全部移到栏外（音频页范式：卡片外
    // 单独 item 的 bodySmall 说明行）；每行开关一张 Single 卡 + 一条
    // 栏外备注，不再把说明塞进卡片里。
    // 本轮（0127）第 8 条：「直连 NeteaseMusic」整行删除——它是从
    // 自建服务时代留下的连通性自测（测试连接按钮 + apiHealth 探针 +
    // 已连通/连不上状态行）；Android 自原生直连后没有服务端可选，
    // 探针与 VM 的 testConnection / health 流、NeteaseApi.apiHealth
    // 与 ApiHealth 类型一并删除（见 NOTES 第 8 条）。
    // 本轮（0128）第 19 条：原「实时通知」开关整行删除——媒体通知
    // 恒开（PlayerController 的 onUpdateNotification 门控已拆），
    // 通用页此处不补任何行。
    // 本轮（0127）第 7 条：实时歌词开关已移到设置 > 歌词（见
    // lyricsSection），通用页不再有这一行；偏好 key 不变。
    // 0.1.17 第 13 项：听歌记录上报开关（默认开，用户 2026-11-25 定）。
    item {
        var scrobble by remember { mutableStateOf(vm.store.scrobbleEnabled) }
        SettingsSubCard(onClick = { val nv = !scrobble; scrobble = nv; vm.store.scrobbleEnabled = nv }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.settings_scrobble), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = scrobble,
                    onCheckedChange = { scrobble = it; vm.store.scrobbleEnabled = it },
                )
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_scrobble_desc),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // 算法推荐开关（0.1.18 引入；0.1.21 热修一度撤除后恢复）：切换两种
    // 推荐形式——关 = 源默认推送，开 = 自制画像推送。本轮（0124）第 13
    // 项起置灰不可操作、默认开（见下方 item 的注释）。
    // 本轮（0124）第 13 项：算法推荐开关置灰不可操作——默认开（见
    // SettingsStore 默认值改 true），整行与开关呈禁用态，点击提示
    // 「不可用」；口味训练在后台照常进行（画像构建/重排不受影响）。
    item {
        val context = LocalContext.current
        // 本轮（0128）第 17 条：点按（提示「不可用」）从卡内 Row 移到
        // 卡片层，按压指示覆盖整卡（与开关行同款）。
        SettingsSubCard(onClick = {
            Toast.makeText(context, context.getString(R.string.settings_algo_unavailable), Toast.LENGTH_SHORT).show()
        }) {
            Row(
                Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TokiText(
                    stringResource(R.string.settings_algo),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
                TokiSwitch(
                    checked = vm.store.algorithmRecommendEnabled,
                    onCheckedChange = null,
                    enabled = false,
                )
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_algo_desc),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // 本轮（0127）第 8 条：原健康状态行（已连通/连不上）随直连自测
    // 一并删除，health 流已不存在。
    // The launch preference stays in General; manual actions live under About.
    item {
        // 第五轮第 15 项：启动时检查更新（默认开）；关掉后只在设置里手动检查。
        var checkOnLaunch by remember { mutableStateOf(vm.store.checkUpdateOnLaunch) }
        SettingsSubCard(onClick = { val nv = !checkOnLaunch; checkOnLaunch = nv; vm.store.checkUpdateOnLaunch = nv }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.settings_check_update_on_start), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = checkOnLaunch,
                    onCheckedChange = { checkOnLaunch = it; vm.store.checkUpdateOnLaunch = it },
                )
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_check_update_on_start_desc),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The Codesign material mark is exclusive to this Material 3 Expressive app. */
@Composable
private fun CodesignMaterialMark() {
    Surface(
        color = Color.Black,
        contentColor = Color.White,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(color = Color.White, fontWeight = FontWeight.Bold))
                append("Codesign")
                pop()
                append(" ")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFC9F3FA), fontWeight = FontWeight.Light))
                append("material")
                pop()
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

private fun LazyListScope.aboutSection(vm: AppViewModel) {
    item(key = "about-info") {
        AboutInfoCard {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.settings_about_version, vm.versionName))
            CodesignMaterialMark()
            TokiText(
                "versionCode ${BuildConfig.VERSION_CODE}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    item(key = "about-update") {
        val scope = rememberCoroutineScope()
        var expanded by remember { mutableStateOf(false) }
        var checking by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<UpdateCheckResult?>(null) }
        AboutInfoCard {
            TokiText(stringResource(R.string.settings_update_title), style = MaterialTheme.typography.titleLarge)
            Button(
                enabled = !checking && result !is UpdateCheckResult.UpdateAvailable,
                onClick = {
                    expanded = true
                    checking = true
                    scope.launch {
                        try {
                            result = UpdateChecker.checkForUpdate(vm.versionName, BuildConfig.APPLICATION_ID)
                        } finally {
                            checking = false
                        }
                    }
                },
            ) { TokiText(stringResource(R.string.settings_check_update)) }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (checking) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    when (val state = result) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            UpdatePrompt(state.release, currentVersion = vm.versionName, embedded = true) {
                                expanded = false
                                result = null
                            }
                        }
                        UpdateCheckResult.UpToDate -> TokiText(stringResource(R.string.settings_update_latest))
                        UpdateCheckResult.Failed -> TokiText(
                            stringResource(R.string.settings_update_check_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                        null -> Unit
                    }
                }
            }
        }
    }
    item(key = "about-crash-log") {
        val context = LocalContext.current
        val crashCount = remember { CrashLog.listCrashFiles(context).size }
        SettingsSubCard(
            onClick = {
                if (!CrashLog.shareLatestCrash(context)) {
                    Toast.makeText(context, context.getString(R.string.settings_no_crash_log), Toast.LENGTH_SHORT).show()
                }
            },
        ) {
            SettingsRow(
                stringResource(R.string.settings_export_crash_log),
                if (crashCount > 0) stringResource(R.string.settings_crash_count, crashCount) else stringResource(R.string.settings_no_crash_records),
                horizontalPadding = 0.dp,
            )
        }
    }
}

@Composable
private fun AboutInfoCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.personalizeSection(
    theme: ThemePreferences,
    onTheme: (ThemePreferences) -> Unit,
    onOpenPlayerLayouts: () -> Unit,
) {
    item {
        SubRow(stringResource(R.string.player_layout_page_title), onClick = onOpenPlayerLayouts,
            position = SegmentPosition.Single)
    }
    item { DesignHeading(stringResource(R.string.design_theme_group)) }
    item {
        var picker by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DesignSwitchRow(stringResource(R.string.settings_light_mode), theme.lightMode, SegmentPosition.First) {
                onTheme(theme.copy(lightMode = it))
            }
            val openPicker: (() -> Unit)? = if (theme.dynamicColor) null else ({ picker = true })
            SettingsSubCard(SegmentPosition.Middle, onClick = openPicker) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText(
                        stringResource(R.string.design_accent),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (theme.dynamicColor) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                    )
                    DesignSwatch(MaterialTheme.colorScheme.primary, Modifier.size(34.dp))
                }
            }
            DesignSwitchRow(stringResource(R.string.design_wallpaper_color), theme.dynamicColor, SegmentPosition.Last) {
                onTheme(theme.copy(dynamicColor = it))
            }
        }
        if (picker && !theme.dynamicColor) {
            DesignAccentPicker(theme.accentArgb, onDismiss = { picker = false }) {
                onTheme(theme.copy(accentArgb = it))
                picker = false
            }
        }
    }
    item { DesignHint(stringResource(R.string.design_wallpaper_color_hint)) }
    item { DesignHeading(stringResource(R.string.design_effects_group)) }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DesignSwitchRow(stringResource(R.string.design_shared_transition), theme.sharedPageMotion, SegmentPosition.First) {
                onTheme(theme.copy(sharedPageMotion = it))
            }
            DesignSwitchRow(stringResource(R.string.settings_reduce_motion), theme.reduceMotion, SegmentPosition.Last) {
                onTheme(theme.copy(reduceMotion = it))
            }
        }
    }
    item { DesignHint(stringResource(R.string.design_shared_transition_hint)) }
}

private fun LazyListScope.languageSettingsItem(dropdownRegion: () -> IntRect?, hazeState: HazeState) {
    item {
        val context = LocalContext.current
        var language by remember { mutableStateOf(AppLocale.currentTag(context)) }
        var languageMenuOpen by remember { mutableStateOf(false) }
        val currentLabel = AppLocale.OPTIONS.firstOrNull { it.first == language }?.second
            ?: AppLocale.OPTIONS.first().second
        SettingsSubCard(SegmentPosition.Single) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).clickable { languageMenuOpen = true },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TokiText(stringResource(R.string.settings_language), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Box {
                    Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        TokiText(currentLabel, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TokiGlassDropdown(
                        expanded = languageMenuOpen,
                        onDismiss = { languageMenuOpen = false },
                        options = AppLocale.OPTIONS,
                        selected = AppLocale.OPTIONS.firstOrNull { it.first == language } ?: AppLocale.OPTIONS.first(),
                        optionLabel = { it.second },
                        region = dropdownRegion(),
                        hazeState = hazeState,
                        expandFromValue = true,
                        onSelect = { (tag, _) ->
                            language = tag
                            AppLocale.set(context, tag)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignHeading(label: String) {
    TokiText(label, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun DesignHint(label: String) {
    TokiText(
        label,
        Modifier.padding(horizontal = 12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DesignSwitchRow(
    label: String,
    checked: Boolean,
    position: SegmentPosition = SegmentPosition.Single,
    onChange: (Boolean) -> Unit,
) {
    SettingsSubCard(position, onClick = { onChange(!checked) }) {
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TokiText(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            TokiSwitch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun DesignSwatch(color: Color, modifier: Modifier) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    Box(modifier.border(1.dp, borderColor, CircleShape).padding(4.dp).background(color, CircleShape))
}

private val DesignAccentPresets = listOf(
    0xFFFF3B50, 0xFFFF8EBA, 0xFF8C66DA,
    0xFF3C82D4, 0xFF369D8A, 0xFFCE8036,
).map(Long::toInt)

private fun designAccentHex(argb: Int): String =
    "#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

private fun parseDesignAccentHex(text: String): Int? {
    val value = text.trim().removePrefix("#")
    if (value.length != 6 || value.any { it !in '0'..'9' && it.lowercaseChar() !in 'a'..'f' }) return null
    return value.toInt(16) or 0xFF000000.toInt()
}

@Composable
private fun DesignAccentPicker(
    current: Int?,
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit,
) {
    var hex by remember(current) { mutableStateOf(designAccentHex(current ?: TokiPlayKey.toArgb())) }
    val candidate = parseDesignAccentHex(hex)
    TokiDialog(
        icon = Icons.Rounded.Edit,
        title = stringResource(R.string.design_accent),
        onDismiss = onDismiss,
        confirmText = stringResource(R.string.common_confirm),
        onConfirm = { candidate?.let(onSelect) },
        confirmEnabled = candidate != null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DesignAccentPresets.chunked(3).forEach { colors ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    colors.forEach { argb ->
                        val label = designAccentHex(argb)
                        DesignSwatch(
                            Color(argb),
                            Modifier.size(48.dp).clip(CircleShape).semantics { contentDescription = label }
                                .clickable { hex = label },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = hex,
                onValueChange = { hex = it.take(12) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.design_accent_hex)) },
                trailingIcon = {
                    candidate?.let { DesignSwatch(Color(it), Modifier.size(28.dp)) }
                },
            )
            TextButton(onClick = { onSelect(null) }) {
                Text(stringResource(R.string.design_accent_default))
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.audioSection(
    vm: AppViewModel,
    quality: String,
    onQualityChange: (String) -> Unit,
) {
    // 0127 第 9 条：选项标签改资源（本函数不是组合作用域，
    // 标签在 item 内按 key 解析，见下方 labelFor）。
    val options = listOf("standard", "higher", "exhigh", "lossless")
    item {
        // 0.1.16 第 2 条：标题不再自带上下边距——组间 12dp 由 spacedBy 给。
        TokiText(
            stringResource(R.string.settings_play_quality),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleLarge,
        )
    }
    // 0.1.15 第 21 项：音质四选项同组分段圆角（按下标算位置）。
    // 0.1.16 第 2 条：四选项是一组，组内 4dp 细缝。
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, key ->
                val label = when (key) {
                    "standard" -> stringResource(R.string.settings_quality_standard)
                    "higher" -> stringResource(R.string.settings_quality_higher)
                    "exhigh" -> stringResource(R.string.settings_quality_exhigh)
                    else -> stringResource(R.string.settings_quality_lossless)
                }
                // 0.1.13 第 20 项：二级页每行都有底色（SettingsSubCard）。
                // 0.1.17 第 7 项：整卡可点——涟漪由卡片给，撑满整个栏位。
                SettingsSubCard(positionOf(index, options.size), onClick = { onQualityChange(key) }) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = quality == key, onClick = { onQualityChange(key) })
                        Spacer(Modifier.width(8.dp))
                        TokiText(label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_quality_lossless_note),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    item {
        // 第二轮第 6 项 B：杜比 spike 未证实第三方可取杜比流（见 spike 报告），
        // 做空间音频开关——不依赖服务端杜比档位，对立体声内容做系统级空间化。
        var spatialAudio by remember { mutableStateOf(vm.store.spatialAudioEnabled) }
        SettingsSubCard(onClick = {
            val nv = !spatialAudio
            spatialAudio = nv
            vm.store.spatialAudioEnabled = nv
            vm.player.setSpatialAudio(nv)
        }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.settings_spatial_audio), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = spatialAudio,
                    onCheckedChange = {
                        spatialAudio = it
                        vm.store.spatialAudioEnabled = it
                        vm.player.setSpatialAudio(it)
                    },
                )
            }
        }
    }
    // 0.1.15 第 19 项：空间音频介绍移到卡片外（与无损说明同款式）。
    item {
        TokiText(
            stringResource(R.string.settings_spatial_audio_note),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 存储页（0.1.21 追加，入口在设置主页「通用」下方）：总占用、缓存
 * （可清理）、本地歌曲三桶占用——全部真实统计（见 VM 的
 * computeStorageStats：文件系统实际字节，统计不到按 0），进页时
 * 统计一次，清理缓存后自动重统计。
 */
private fun androidx.compose.foundation.lazy.LazyListScope.storageSection(vm: AppViewModel) {
    item {
        LaunchedEffect(Unit) { vm.loadStorageStats() }
        val stats by vm.storageStats.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingsSubCard(SegmentPosition.First) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText(stringResource(R.string.settings_storage_total), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiText(
                        stats?.let { formatFileSize(it.totalBytes) } ?: stringResource(R.string.settings_computing),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            SettingsSubCard(SegmentPosition.Middle) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText(stringResource(R.string.settings_cache), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiText(
                        stats?.let { formatFileSize(it.cacheBytes) } ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            for (bucket in LocalBucket.entries) {
                val bucketStats = stats?.buckets?.firstOrNull { it.bucket == bucket }
                SettingsSubCard(
                    if (bucket == LocalBucket.DOWNLOAD) SegmentPosition.Last else SegmentPosition.Middle,
                ) {
                    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                        TokiText(bucket.displayName(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TokiText(
                            bucketStats?.let { stringResource(R.string.settings_storage_bucket, it.count, formatFileSize(it.bytes)) } ?: stringResource(R.string.settings_computing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    item {
        SettingsSubCard(onClick = vm::clearCache) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                TokiText(stringResource(R.string.settings_clear_cache), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_storage_note),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.lyricsSection(vm: AppViewModel, onOpenStatusBarLyrics: () -> Unit) {
    // 逐字高亮开关已删（第二轮第 15 项）：逐字显示固定开启，无开关。
    // 大排查 S4：翻译 / 罗马音两个开关直接读 SharedPreferences 直值
    // 当 checked，点按只写偏好不触发重组——开关看起来没动（与音频页
    // 音质单选同款问题）。改成本地 state 驱动。
    // 0.1.16 第 2 条：两张卡是一组，组内 4dp 细缝。
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            var showTranslation by remember { mutableStateOf(vm.store.showTranslation) }
            // 0.1.13 第 20 项：二级页每行都有底色（SettingsSubCard）。
            // 0.1.15 第 21 项：与罗马音显示同组（首项）。
            // 0.1.17 第 8 项：歌词字体入口已删（歌词默认 Inter），本组只剩两张卡。
            SettingsSubCard(SegmentPosition.First, onClick = { val nv = !showTranslation; showTranslation = nv; vm.store.showTranslation = nv }) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText(stringResource(R.string.settings_lyric_translation), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiSwitch(
                        checked = showTranslation,
                        onCheckedChange = { showTranslation = it; vm.store.showTranslation = it },
                    )
                }
            }
            // 第五轮第 26 项：罗马音显示（默认关；日语歌有服务端 romalrc 才显示，
            // 无数据不显示），与“翻译显示”同款 64dp 开关行。
            var showRomaji by remember { mutableStateOf(vm.store.showRomaji) }
            // 0.1.15 第 21 项：歌词组末项。
            SettingsSubCard(SegmentPosition.Last, onClick = { val nv = !showRomaji; showRomaji = nv; vm.store.showRomaji = nv }) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText(stringResource(R.string.settings_lyric_romaji), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiSwitch(
                        checked = showRomaji,
                        onCheckedChange = { showRomaji = it; vm.store.showRomaji = it },
                    )
                }
            }
        }
    }
    item { DesignHeading(stringResource(R.string.settings_system_lyrics_group)) }
    // Media playback itself needs no permission prompt; ask only when enabling lyric notifications.
    item {
        val context = LocalContext.current
        var liveLyrics by remember { mutableStateOf(vm.store.liveLyricsEnabled) }
        val requestNotifications = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }
        val setLiveLyrics: (Boolean) -> Unit = { enable ->
            liveLyrics = enable
            vm.store.liveLyricsEnabled = enable
            if (enable && android.os.Build.VERSION.SDK_INT >= 33 &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS,
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        DisposableEffect(vm.store) {
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == com.tokimusic.app.data.SettingsStore.LIVE_LYRICS_KEY) liveLyrics = vm.store.liveLyricsEnabled
            }
            vm.store.registerLiveLyricsListener(listener)
            onDispose { vm.store.unregisterLiveLyricsListener(listener) }
        }
        SettingsSubCard(onClick = { setLiveLyrics(!liveLyrics) }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.settings_live_lyrics), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = liveLyrics,
                    onCheckedChange = setLiveLyrics,
                )
            }
        }
    }
    item {
        TokiText(
            stringResource(R.string.settings_live_lyrics_desc),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    item {
        var systemMediaLyrics by remember { mutableStateOf(vm.store.systemMediaLyricsEnabled) }
        val setSystemMediaLyrics: (Boolean) -> Unit = { enabled ->
            vm.store.systemMediaLyricsEnabled = enabled
            systemMediaLyrics = enabled
        }
        SettingsSubCard(onClick = { setSystemMediaLyrics(!systemMediaLyrics) }) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TokiText(
                            stringResource(R.string.settings_system_media_lyrics), Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        BetaBadge(Modifier.padding(start = 8.dp))
                    }
                    TokiText(
                        stringResource(R.string.settings_system_media_lyrics_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TokiSwitch(checked = systemMediaLyrics, onCheckedChange = setSystemMediaLyrics)
            }
        }
    }
    // 状态栏歌词开启后才显示设置入口。
    item {
        StatusBarLyricsEntry(vm, onOpenStatusBarLyrics)
    }
}

@Composable
private fun StatusBarLyricsEntry(vm: AppViewModel, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var enabled by remember { mutableStateOf(vm.store.floatingLyricsEnabled) }
    var permHint by remember { mutableStateOf(false) }
    var pendingEnable by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    fun canDraw() = android.provider.Settings.canDrawOverlays(context)

    // 从系统权限页回来（或权限被撤销）时对账：待开启的拿到权限才落开，
    // 没拿到保持关闭并提示；已开启但权限没了的同样关掉并提示。
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (pendingEnable) {
                    pendingEnable = false
                    if (canDraw()) {
                        vm.store.floatingLyricsEnabled = true
                        enabled = true
                        permHint = false
                    } else {
                        permHint = true
                    }
                } else if (enabled && !canDraw()) {
                    vm.store.floatingLyricsEnabled = false
                    enabled = false
                    permHint = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 本轮（0128）第 17 条：开关逻辑抽成本地函数，卡片层 onClick 与
    // Switch 共用（整行可点、按压指示覆盖整卡）。
    fun onToggleFloating(want: Boolean) {
        if (!want) {
            vm.store.floatingLyricsEnabled = false
            enabled = false
            permHint = false
        } else if (canDraw()) {
            vm.store.floatingLyricsEnabled = true
            enabled = true
            permHint = false
        } else {
            pendingEnable = true
            runCatching {
                context.startActivity(
                    Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + context.packageName),
                    ),
                )
            }.onFailure {
                pendingEnable = false
                permHint = true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // 开启时与下面的控制卡连成一个分组板块（First + Last）。
        SettingsSubCard(
            if (enabled) SegmentPosition.First else SegmentPosition.Single,
            onClick = { onToggleFloating(!enabled) },
        ) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.settings_floating_lyrics), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = enabled,
                    onCheckedChange = { want -> onToggleFloating(want) },
                )
            }
        }
        if (permHint) {
            TokiText(
                stringResource(R.string.settings_floating_no_permission),
                Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (enabled) {
            SubRow(
                stringResource(R.string.settings_floating_customize),
                onClick = { if (canDraw() && vm.store.floatingLyricsEnabled) onOpenSettings() },
                position = SegmentPosition.Last,
            )
        }
    }
}

@Composable
private fun StatusBarLyricsControls(vm: AppViewModel, onUnavailable: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val onUnavailableLatest by androidx.compose.runtime.rememberUpdatedState(onUnavailable)
    DisposableEffect(lifecycleOwner, vm) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                (!vm.store.floatingLyricsEnabled || !android.provider.Settings.canDrawOverlays(context))
            ) {
                vm.store.floatingLyricsEnabled = false
                onUnavailableLatest()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var black by remember { mutableStateOf(vm.store.floatingLyricsBlack) }
    var sizeSp by remember { mutableStateOf(clampFloatingTextSizeSp(vm.store.floatingLyricsTextSizeSp)) }
    var topFraction by remember { mutableStateOf(clampFloatingTopFraction(vm.store.floatingLyricsTopFraction)) }
    var horizontalFraction by remember { mutableStateOf(clampFloatingHorizontalFraction(vm.store.floatingLyricsHorizontalFraction)) }
    var opacity by remember { mutableStateOf(clampFloatingOpacity(vm.store.floatingLyricsOpacity)) }

    SettingsSubCard {
        TokiText(
            stringResource(R.string.settings_floating_status_bar_desc),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // 颜色：白 / 黑两档。
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            TokiText(stringResource(R.string.settings_floating_color), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            FilterChip(
                selected = !black,
                onClick = { black = false; vm.store.floatingLyricsBlack = false },
                label = { TokiText(stringResource(R.string.settings_color_white)) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = black,
                onClick = { black = true; vm.store.floatingLyricsBlack = true },
                label = { TokiText(stringResource(R.string.settings_color_black)) },
            )
        }
        // 大小：滑杆 12–28sp，松手落盘（预览实时跟随本地状态）。
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TokiText(stringResource(R.string.settings_floating_size), style = MaterialTheme.typography.bodyLarge)
            TokiSlider(
                value = sizeSp,
                onValueChange = { sizeSp = it },
                onValueChangeFinished = { vm.store.floatingLyricsTextSizeSp = clampFloatingTextSizeSp(sizeSp) },
                valueRange = FLOATING_LYRICS_MIN_TEXT_SP..FLOATING_LYRICS_MAX_TEXT_SP,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            TokiText(
                "${sizeSp.toInt()}sp",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TokiText(stringResource(R.string.settings_floating_opacity), style = MaterialTheme.typography.bodyLarge)
            TokiSlider(
                value = opacity,
                onValueChange = { opacity = it },
                onValueChangeFinished = { vm.store.floatingLyricsOpacity = clampFloatingOpacity(opacity) },
                valueRange = FLOATING_LYRICS_MIN_OPACITY..1f,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            TokiText(
                "${kotlin.math.round(opacity * 100f).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TokiText(
            stringResource(R.string.settings_floating_position_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        // Pair the grayscale preview backdrop with its chosen lyric ink.
        val previewBackdrop = if (black) {
            listOf(Color(0xFFC6C6CA), Color(0xFFE4E4E8))
        } else {
            listOf(Color(0xFF36363B), Color(0xFF65656B))
        }
        // 歌词行按位置
        // 比例摆放；在画布上拖动即改上下/左右位置并落盘——
        // 横向与真实窗口同几何：文字以画布中心为原点，按
        // 比例 × 画布宽 / 2 偏移。
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(previewBackdrop))
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val f = clampFloatingTopFraction(change.position.y / size.height)
                        topFraction = f
                        vm.store.floatingLyricsTopFraction = f
                        val hf = clampFloatingHorizontalFraction((change.position.x / size.width) * 2f - 1f)
                        horizontalFraction = hf
                        vm.store.floatingLyricsHorizontalFraction = hf
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            TokiText(
                stringResource(R.string.settings_floating_preview),
                Modifier.offset(x = maxWidth / 2 * horizontalFraction, y = 140.dp * topFraction),
                color = (if (black) Color.Black else Color.White).copy(alpha = opacity),
                fontSize = sizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun LoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val qr by vm.qrState.collectAsState(); val img by vm.qrImage.collectAsState(); val qrError by vm.qrError.collectAsState()
    LaunchedEffect(Unit) { vm.startQrLogin() }
    // 0.1.13 第 4 项：登录成功自动关闭并 toast（之前只显示“登录成功”不动）。
    val context = LocalContext.current
    LaunchedEffect(qr?.code) {
        if (qr?.code == 803) {
            Toast.makeText(context, context.getString(R.string.settings_login_success), Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }
    // Closing the dialog cancels the poll; reopening starts a fresh one.
    // 0.1.21：迁统一弹窗 TokiDialog（单按钮弹窗同视觉语言）。
    TokiDialog(
        icon = Icons.Rounded.QrCode2,
        title = stringResource(R.string.settings_qr_login_netease),
        onDismiss = { vm.cancelQrLogin(); onDismiss() },
        dismissText = stringResource(R.string.settings_close),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val bitmap = remember(img) { runCatching { val raw = img.substringAfter("base64,", img); if (raw.isBlank()) null else Base64.decode(raw, Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }.getOrNull() }
            if (bitmap != null) androidx.compose.foundation.Image(bitmap, stringResource(R.string.settings_qr_code), Modifier.size(200.dp)) else TokiText(stringResource(R.string.settings_qr_generating))
            if (qrError != null) {
                TokiText(qrError!!, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                FilledTonalButton(onClick = { vm.startQrLogin() }, Modifier.height(56.dp).padding(top = 12.dp)) { TokiText(stringResource(R.string.settings_qr_regenerate)) }
            } else {
                TokiText(when (qr?.code) { 801 -> stringResource(R.string.settings_qr_waiting); 802 -> stringResource(R.string.settings_qr_scanned); 803 -> stringResource(R.string.settings_login_success); 800 -> stringResource(R.string.settings_qr_expired_regenerating); else -> stringResource(R.string.settings_qr_use_app) }, Modifier.padding(top = 12.dp))
            }
        }
    }
}

/**
 * 源 logo 行（第六轮第 19 项）：28dp surface 底卡；左侧源专属图标圆底
 * （0.1.13 第 1 / 2 项的 mingcute 矢量，品牌色 tint），中间源名 + 账号
 * （未登录显示“未登录”），右侧开关 + 登录/退出按钮；未登录时开关置灰不可点。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceRow(
    name: String,
    iconRes: Int,
    iconTint: Color,
    accountText: String?,
    loggedIn: Boolean,
    expired: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onLogin: () -> Unit,
) {
    MusicSourceCard(
        title = name,
        enabled = enabled,
        canToggle = loggedIn && !expired,
        onToggle = onToggle,
        icon = {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
        },
    ) {
        TokiText(
            stringResource(when {
                expired -> R.string.settings_source_login_expired
                loggedIn -> R.string.settings_logged_in
                else -> R.string.settings_not_logged_in
            }),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (!expired) accountText?.takeIf(String::isNotBlank)?.let {
            TokiText(it, style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!loggedIn || expired) TextButton(onClick = onLogin) {
                SourceActionIcon(Icons.AutoMirrored.Rounded.Login)
                TokiText(stringResource(R.string.settings_login))
            }
            if (loggedIn) TextButton(onClick = onLogout) {
                SourceActionIcon(Icons.AutoMirrored.Rounded.Logout)
                TokiText(stringResource(R.string.settings_logout))
            }
        }
    }
}

/** 第六轮第 19 项：源开关 / 退出登录的二次确认弹窗（AlertDialog）。 */
@Composable
private fun SourceConfirmDialog(confirm: SourceConfirm, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    // 0.1.13 第 18 项：源名改名（网易云音乐 → NeteaseMusic、
    // QQ音乐 → QQMusic）。
    val sourceName = when (val s = when (confirm) {
        is SourceConfirm.Toggle -> confirm.source
        is SourceConfirm.Logout -> confirm.source
    }) {
        MusicSource.NETEASE -> "NeteaseMusic"
        MusicSource.QQ -> "QQMusic"
        MusicSource.YOUTUBEMUSIC -> "YouTubeMusic"
        MusicSource.LOCAL -> "Device"
    }
    val (title, text, isLogout) = when (confirm) {
        is SourceConfirm.Toggle -> if (confirm.enable) {
            Triple(stringResource(R.string.settings_enable_source_title, sourceName), stringResource(R.string.settings_enable_source_desc, sourceName), false)
        } else {
            Triple(stringResource(R.string.settings_disable_source_title, sourceName), stringResource(R.string.settings_disable_source_desc), false)
        }
        is SourceConfirm.Logout -> Triple(
            stringResource(R.string.settings_logout_source_title, sourceName),
            stringResource(R.string.settings_logout_source_desc),
            true,
        )
    }
    // 0.1.21：迁统一弹窗 TokiDialog（退出确认的确认钮走危险色）。
    TokiDialog(
        icon = if (isLogout) Icons.AutoMirrored.Rounded.Logout else Icons.Rounded.SwapHoriz,
        title = title,
        onDismiss = onDismiss,
        confirmText = stringResource(R.string.common_confirm),
        onConfirm = onConfirm,
        confirmDestructive = isLogout,
    ) {
        TokiText(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 0.1.12：手机号短信登录弹窗——手机号 + 发送验证码 + 验证码输入；
 * CAPTCHA 事件时弹 WebView 打开 securityURL 做人机验证，验证完返回重新发送。 */
@Composable
private fun QqSmsLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val phone by vm.qqSmsPhone.collectAsState()
    val code by vm.qqSmsCode.collectAsState()
    val sent by vm.qqSmsSent.collectAsState()
    val countdown by vm.qqSmsCountdown.collectAsState()
    val smsError by vm.qqSmsError.collectAsState()
    val captchaUrl by vm.qqSmsCaptchaUrl.collectAsState()
    val smsSuccess by vm.qqSmsSuccess.collectAsState()
    // 0.1.13 第 4 项：登录成功自动关闭并 toast（之前没有成功态）。
    // 先 cancelQqSmsLogin 再关闭：只清短信弹窗状态（不碰登录凭证），
    // 避免重开弹窗时残留的 success 立即又触发一次关闭。
    val context = LocalContext.current
    LaunchedEffect(smsSuccess) {
        if (smsSuccess) {
            Toast.makeText(context, context.getString(R.string.settings_qq_login_success), Toast.LENGTH_SHORT).show()
            vm.cancelQqSmsLogin()
            onDismiss()
        }
    }
    // 0.1.21：迁统一弹窗 TokiDialog（带输入的弹窗同视觉语言；原
    // 「返回」与「关闭」在唯一调用点行为等价，合并为「关闭」）。
    TokiDialog(
        icon = Icons.Rounded.Sms,
        title = stringResource(R.string.settings_qq_sms_login),
        onDismiss = { vm.cancelQqSmsLogin(); onDismiss() },
        dismissText = stringResource(R.string.settings_close),
        confirmText = stringResource(R.string.settings_login),
        onConfirm = { vm.verifyQqSmsCode() },
        confirmEnabled = sent && code.isNotBlank(),
    ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { vm.qqSmsPhone.value = it.filter { c -> c.isDigit() }.take(11) },
                    label = { TokiText(stringResource(R.string.settings_phone)) },
                    placeholder = { TokiText(stringResource(R.string.settings_phone_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { vm.qqSmsCode.value = it.filter { c -> c.isDigit() }.take(6) },
                        label = { TokiText(stringResource(R.string.settings_sms_code)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = sent,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = { vm.sendQqSmsCode() },
                        enabled = countdown == 0,
                        modifier = Modifier.height(56.dp),
                    ) { TokiText(if (countdown > 0) stringResource(R.string.settings_sms_resend_after, countdown) else if (sent) stringResource(R.string.settings_sms_resend) else stringResource(R.string.settings_sms_send)) }
                }
                TokiText(stringResource(R.string.settings_sms_phone_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (smsError != null) TokiText(smsError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
    }
    if (captchaUrl != null) CaptchaWebViewDialog(captchaUrl!!, onDismiss = { vm.qqSmsCaptchaUrl.value = null })
}

/** 人机验证页（L-1124 send_authcode 的 CAPTCHA 事件带 securityURL）：
 * 应用内 WebView 打开，验证完点关闭，返回重新发送验证码。 */
@Composable
private fun CaptchaWebViewDialog(url: String, onDismiss: () -> Unit) {
    // 0.1.21：迁统一弹窗 TokiDialog。
    TokiDialog(
        icon = Icons.Rounded.Security,
        title = stringResource(R.string.settings_captcha),
        onDismiss = onDismiss,
        dismissText = stringResource(R.string.settings_close),
    ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TokiText(stringResource(R.string.settings_captcha_hint), style = MaterialTheme.typography.bodyMedium)
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            webViewClient = WebViewClient()
                            loadUrl(url)
                        }
                    },
                    // 大排查 S12：弹窗关闭时销毁 WebView——之前不销毁，
                    // 反复打开人机验证会泄漏 WebView（进程内持渲染器）。
                    onRelease = { it.destroy() },
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                )
            }
    }
}
