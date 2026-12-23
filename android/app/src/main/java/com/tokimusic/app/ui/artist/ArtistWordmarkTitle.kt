package com.tokimusic.app.ui.artist

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Scale

private fun Painter.wordmarkAspect(): Float? {
    val size = intrinsicSize
    return (size.width / size.height).takeIf { it.isFinite() && it > 0f }
}

@Composable
internal fun ArtistWordmarkTitle(
    name: String,
    neteaseId: Long,
    qqMid: String?,
    color: Color,
    qqWordmarkUrl: String? = null,
) {
    // Only provider-verified artwork reaches this renderer. Keep the offline
    // title visible until Coil actually decodes the remote artwork.
    val remote = if (qqWordmarkUrl != null) {
        val context = LocalContext.current
        val request = remember(context, qqWordmarkUrl) {
            ImageRequest.Builder(context).data(qqWordmarkUrl).size(864, 168).scale(Scale.FIT).build()
        }
        key(qqWordmarkUrl) {
            rememberAsyncImagePainter(request).let {
                if (it.state is AsyncImagePainter.State.Success && it.wordmarkAspect() != null) it else null
            }
        }
    } else null
    val painter = remote
    val aspect = painter?.wordmarkAspect()
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics(mergeDescendants = true) { heading() },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (painter != null && aspect != null) {
            val width = minOf(maxWidth, 288.dp, 56.dp * aspect)
            Image(
                painter = painter,
                contentDescription = name,
                modifier = Modifier.width(width).height(width / aspect),
                alignment = Alignment.CenterStart,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(color),
            )
        } else {
            // A native text treatment for every artist (including offline).
            // It is not represented as an official/provider-supplied logo.
            val compact = remember(name) { name.codePointCount(0, name.length) > 18 }
            BasicText(
                text = name,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = color,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 32.sp else 42.sp,
                    letterSpacing = (-0.018).em,
                    lineHeight = 1.12.em,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
