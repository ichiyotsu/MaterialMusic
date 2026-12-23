package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage

/**
 * 第五轮第 25 项：折叠封面页（歌单详情 / 歌手页）共用的结构——封面是
 * LazyColumn 的第 0 项，随列表一起滑上去，而不是列表外固定高度的 Box。
 * 旧结构用累计滚动量反推封面高度，漏算已完全滚出可视区的行（每行约
 * 68dp），滚动量算少、封面永远收不完（0.1.8 里残留 0–36dp 抖动，
 * G 阶段 1/3 后固定残留约 35–103dp）；新结构把滚动交给 LazyColumn
 * 本身，不再算任何滚动量。
 */

// The header starts before the artwork ends, over the soft lower fade.
internal const val COLLAPSING_COVER_FRACTION = 1f / 2f
internal const val DETAIL_CONTENT_START_FRACTION = 1f / 3f

@Composable
fun CollapsingCover(coverUrl: String, name: String, height: Dp, fadeTo: Color,
    artwork: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    imageAlignment: Alignment = Alignment.Center,
) {
    Box(Modifier.fillMaxWidth().height(height).clipToBounds().background(fadeTo)) {
        if (artwork != null) artwork()
        else AsyncImage(
            coverUrl, name, Modifier.matchParentSize(),
            alignment = imageAlignment, contentScale = ContentScale.Crop,
        )
        // Sample a smoothstep-style transition only at the bottom of the artwork.
        // End before the layout edge so the last rows are exactly the same color
        // as the next list item, including while the artwork is scrolling.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to fadeTo.copy(alpha = 0f),
                    0.48f to fadeTo.copy(alpha = 0f),
                    0.57f to fadeTo.copy(alpha = 0.10f),
                    0.66f to fadeTo.copy(alpha = 0.35f),
                    0.75f to fadeTo.copy(alpha = 0.65f),
                    0.84f to fadeTo.copy(alpha = 0.90f),
                    0.93f to fadeTo,
                    1f to fadeTo,
                ),
            ),
        )
    }
}

/** The artwork and title share item 0, so they scroll out together. */
fun LazyListState.isTitleScrolledOut(): Boolean = firstVisibleItemIndex > 0
