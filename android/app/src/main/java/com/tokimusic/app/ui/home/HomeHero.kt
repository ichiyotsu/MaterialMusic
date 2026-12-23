package com.tokimusic.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.SuccessResult
import com.tokimusic.app.ui.components.ExpressiveActionHeight
import com.tokimusic.app.ui.components.ExpressiveActionWidth
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import com.tokimusic.app.ui.theme.loadedArtworkColors

private val HeroActionRadius = 24.dp
private val HeroActionShape = RoundedCornerShape(HeroActionRadius)
private val HeroActionGutter = 6.dp

internal enum class HomeHeroMode { None, GrantAudio, ScanLocal, OpenLibrary, Search }

internal fun homeHeroMode(
    localMode: Boolean,
    hasLocalPermission: Boolean,
    hasLocalSongs: Boolean,
    hasHomeContent: Boolean,
): HomeHeroMode = when {
    !localMode && hasHomeContent -> HomeHeroMode.None
    !localMode -> HomeHeroMode.Search
    hasLocalSongs -> HomeHeroMode.OpenLibrary
    !hasLocalPermission -> HomeHeroMode.GrantAudio
    else -> HomeHeroMode.ScanLocal
}

/**
 * The artwork is clipped with an open cut-away for the separate playback
 * control. The control's hit area stays still: only its face and the cut-away
 * respond to a press, never the layout, text metrics or LazyColumn.
 */
@Composable
internal fun HomeHero(
    eyebrow: String,
    title: String,
    detail: String,
    cover: String?,
    pad: Boolean,
    coverLabel: String,
    onCoverClick: () -> Unit,
    onArtworkBounds: ((Rect) -> Unit)? = null,
    playIcon: ImageVector? = null,
    playLabel: String? = null,
    onPlayClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = LocalReduceMotion.current
    val bodySource = remember { MutableInteractionSource() }
    val playSource = remember { MutableInteractionSource() }
    val bodyPressed by bodySource.collectIsPressedAsState()
    val playPressed by playSource.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (!reduceMotion && (bodyPressed || playPressed)) 1f else 0f,
        if (reduceMotion) snap() else TokiMotion.standard(),
        label = "homeHeroPress",
    )
    val hasPlay = playIcon != null && onPlayClick != null
    val imageLoader = LocalContext.current.imageLoader
    val lightMode = !LocalDarkTheme.current
    var loadedArtwork by remember(imageLoader, cover) { mutableStateOf<SuccessResult?>(null) }
    var coverColors by remember(imageLoader, cover) { mutableStateOf<CoverColors?>(null) }
    LaunchedEffect(imageLoader, cover, loadedArtwork, hasPlay) {
        val result = loadedArtwork
        if (hasPlay && !cover.isNullOrBlank() && result != null) {
            coverColors = loadedArtworkColors(imageLoader, cover, result)
        }
    }
    val playColors = remember(coverColors, lightMode) {
        coverColors?.let { detailCoverThemeFor(it, lightMode) }
    }
    val px = with(LocalDensity.current) { 1.dp.toPx() }
    val shape = remember(px, rtl, press, hasPlay) { heroSilhouette(px, rtl, hasPlay, press.coerceIn(0f, 1f)) }
    val textInk = colors.onSurface
    val paper = colors.surfaceContainerHigh
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.widthIn(max = if (pad) 768.dp else 600.dp).fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(min = if (pad) 224.dp else 188.dp)
                    .clip(shape)
                    .background(paper)
                    .clickable(
                        interactionSource = bodySource,
                        indication = null,
                        onClickLabel = coverLabel,
                        role = Role.Button,
                        onClick = onCoverClick,
                    ),
            ) {
                Box(Modifier.matchParentSize()) {
                    val geometryColor = colors.primary.copy(alpha = .14f)
                    if (cover.isNullOrBlank()) {
                        // Oversized, off-axis groove marks are decorative, not fake artwork.
                        Canvas(Modifier.fillMaxSize()) {
                            val cx = size.width * if (rtl) .17f else .83f
                            val cy = size.height * .36f
                            drawCircle(geometryColor, radius = size.height * .57f, center = Offset(cx, cy))
                            drawCircle(geometryColor, radius = size.height * .43f, center = Offset(cx, cy))
                            drawCircle(geometryColor, radius = size.height * .24f, center = Offset(cx, cy))
                        }
                        if (hasPlay) {
                            Icon(
                                Icons.Rounded.MusicNote, null,
                                Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 24.dp).size(58.dp),
                                tint = colors.primary.copy(alpha = .55f),
                            )
                        }
                    } else {
                        Row(Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(.28f))
                            AsyncImage(
                                model = cover,
                                imageLoader = imageLoader,
                                onSuccess = { if (hasPlay) loadedArtwork = it.result },
                                contentDescription = null,
                                modifier = Modifier.weight(.72f).fillMaxHeight().then(
                                    if (onArtworkBounds != null) {
                                        Modifier.onGloballyPositioned { onArtworkBounds(it.boundsInRoot()) }
                                    } else Modifier,
                                ),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    // The title stays on a dependable surface, even with a white
                    // cover in a light theme or very dark colors in dark mode.
                    val veil = arrayOf(
                        0f to paper,
                        .26f to paper,
                        .48f to paper.copy(alpha = .92f),
                        .68f to paper.copy(alpha = .28f),
                        1f to Color.Transparent,
                    )
                    val brush = if (rtl) {
                        Brush.horizontalGradient(*veil.map { (p, color) -> (1f - p) to color }.asReversed().toTypedArray())
                    } else Brush.horizontalGradient(*veil)
                    Box(Modifier.matchParentSize().background(brush))
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(54.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, paper.copy(alpha = .34f)))))
                }
                Column(
                    Modifier.align(Alignment.CenterStart)
                        .fillMaxWidth(if (pad) .61f else if (hasPlay) .68f else .75f)
                        .padding(start = 22.dp, end = 8.dp, top = 22.dp, bottom = 32.dp),
                ) {
                    TokiText(
                        eyebrow, style = MaterialTheme.typography.labelLarge, color = colors.primary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(7.dp))
                    TokiText(
                        title,
                        style = (if (pad) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall)
                            .copy(fontWeight = FontWeight.Bold),
                        color = textInk, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (detail.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        TokiText(
                            detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!hasPlay) {
                    Icon(
                        Icons.Rounded.ArrowForward, null,
                        Modifier.align(Alignment.BottomEnd).padding(18.dp).size(26.dp)
                            .graphicsLayer { if (rtl) scaleX = -1f },
                        tint = colors.primary,
                    )
                }
            }
            if (hasPlay && playIcon != null && onPlayClick != null) {
                Box(
                    Modifier.align(Alignment.BottomEnd)
                        .size(width = ExpressiveActionWidth, height = ExpressiveActionHeight)
                        .clip(HeroActionShape)
                        .clickable(
                            interactionSource = playSource,
                            indication = null,
                            onClickLabel = playLabel,
                            role = Role.Button,
                            onClick = onPlayClick,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            val scale = 1f - .10f * press.coerceIn(0f, 1f)
                            scaleX = scale
                            scaleY = scale
                        }.background(playColors?.accent ?: colors.primary, HeroActionShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(playIcon, playLabel, Modifier.size(27.dp), tint = playColors?.accentOn ?: colors.onPrimary)
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION") // quadraticBezierTo is supported by the project's Compose baseline.
private fun heroSilhouette(px: Float, rtl: Boolean, notch: Boolean, press: Float): Shape =
    GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val sm = minOf(24f * px, w * .10f, h * .18f)
        val lg = minOf((58f - 5f * press) * px, w * .24f, h * .40f)
        val actionGap = HeroActionGutter.value * px
        val actionRadius = HeroActionRadius.value * px
        val notchTop = h - ExpressiveActionHeight.value * px - actionGap
        val notchStart = w - ExpressiveActionWidth.value * px - actionGap
        val notchRadius = actionRadius + actionGap
        val direction = if (rtl) -1f else 1f
        val origin = if (rtl) w else 0f
        fun x(value: Float) = origin + direction * value
        moveTo(x(sm), 0f)
        lineTo(x(w - lg), 0f)
        quadraticBezierTo(x(w), 0f, x(w), lg)
        if (notch && h > 117f * px && notchStart > 100f * px) {
            // An outward offset of the action's rounded corner keeps the gap
            // identical above, on the start edge, and around their shared bend.
            val edgeRadius = 9f * px
            val arcX = notchStart + notchRadius
            val arcY = notchTop + notchRadius
            val tangent = notchRadius * 0.55228475f
            lineTo(x(w), notchTop - edgeRadius)
            quadraticBezierTo(x(w), notchTop, x(w - edgeRadius), notchTop)
            lineTo(x(arcX), notchTop)
            cubicTo(x(arcX - tangent), notchTop, x(notchStart), arcY - tangent, x(notchStart), arcY)
            lineTo(x(notchStart), h - edgeRadius)
            quadraticBezierTo(x(notchStart), h, x(notchStart - edgeRadius), h)
        } else {
            lineTo(x(w), h - sm)
            quadraticBezierTo(x(w), h, x(w - sm), h)
        }
        lineTo(x(sm), h)
        quadraticBezierTo(x(0f), h, x(0f), h - sm)
        lineTo(x(0f), sm)
        quadraticBezierTo(x(0f), 0f, x(sm), 0f)
        close()
    }
