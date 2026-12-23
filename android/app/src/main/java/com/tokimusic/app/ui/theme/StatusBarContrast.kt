package com.tokimusic.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.ln
import kotlin.math.pow

private const val SampleWidth = 48
private const val SampleHeight = 8
private const val SamplePeriodMs = 650L
private const val AfterDrawMs = 48L
private val channelLuminance = DoubleArray(256) {
    val value = it / 255.0
    if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
}

private fun statusBarContrastScore(argb: Int): Double {
    val luminance = 0.2126 * channelLuminance[(argb ushr 16) and 255] +
        0.7152 * channelLuminance[(argb ushr 8) and 255] + 0.0722 * channelLuminance[argb and 255]
    // log(black contrast / white contrast); zero is where both modes tie.
    return 2 * ln(luminance + 0.05) - ln(0.0525)
}

internal fun darkStatusBarIconsForBackdrop(argb: Int): Boolean = statusBarContrastScore(argb) >= 0

/**
 * Sample both glyph-bearing edges, not the center notch. Geometric mean
 * contrast weighs bright/dark patches better than a brightness average.
 * The dead band prevents flicker when both icon colors score nearly equally.
 */
internal fun darkStatusBarIconsForSample(
    pixels: IntArray,
    width: Int,
    previous: Boolean,
): Boolean {
    if (width < 4 || pixels.size < width) return previous
    val edgeWidth = (width * 0.30).toInt().coerceAtLeast(1)
    var score = 0.0
    var samples = 0
    for (index in pixels.indices) {
        val column = index % width
        if (column in edgeWidth until width - edgeWidth) continue
        score += statusBarContrastScore(pixels[index])
        samples++
    }
    val average = score / samples
    return if (average in -0.06..0.06) previous else average > 0
}

/** Copy only the app window's own status strip, not system glyphs or other windows. */
@Composable
internal fun AdaptiveStatusBarIcons(fallback: Color) {
    val view = LocalView.current
    val fallbackDark = darkStatusBarIconsForBackdrop(fallback.toArgb())
    DisposableEffect(view, fallbackDark) {
        val window = view.context.findActivity()?.window
            ?: return@DisposableEffect onDispose { }
        val controller = WindowInsetsControllerCompat(window, view)
        var darkIcons = fallbackDark
        controller.isAppearanceLightStatusBars = darkIcons
        val handler = Handler(Looper.getMainLooper())
        val decor = window.decorView
        val observer = decor.viewTreeObserver
        val pixels = IntArray(SampleWidth * SampleHeight)
        var bitmap: Bitmap? = null
        var active = true
        var waiting = false
        var copying = false
        var lastCopy = -SamplePeriodMs

        val sample = Runnable {
            waiting = false
            if (active && !copying && decor.isAttachedToWindow && decor.hasWindowFocus()) {
                val statusHeight = ViewCompat.getRootWindowInsets(decor)
                    ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
                if (statusHeight > 0 && decor.width > 0 && decor.height >= statusHeight) {
                    val target = bitmap ?: Bitmap.createBitmap(
                        SampleWidth, SampleHeight, Bitmap.Config.ARGB_8888,
                    ).also { bitmap = it }
                    lastCopy = SystemClock.uptimeMillis()
                    copying = true
                    // Avoid the outer cutout/inset pixels while sampling the whole width.
                    val strip = Rect(0, statusHeight / 4, decor.width, statusHeight * 3 / 4 + 1)
                    try {
                        PixelCopy.request(window, strip, target, { result ->
                            copying = false
                            if (!active) {
                                target.recycle()
                            } else if (result == PixelCopy.SUCCESS && decor.hasWindowFocus()) {
                                target.getPixels(pixels, 0, SampleWidth, 0, 0, SampleWidth, SampleHeight)
                                val next = darkStatusBarIconsForSample(pixels, SampleWidth, darkIcons)
                                if (darkIcons != next) {
                                    darkIcons = next
                                    controller.isAppearanceLightStatusBars = next
                                }
                            }
                        }, handler)
                    } catch (_: IllegalArgumentException) {
                        // The window can lose its surface during resize/insets changes.
                        copying = false
                    }
                }
            }
        }
        val drawObserver = ViewTreeObserver.OnDrawListener {
            if (active && !waiting && !copying && decor.hasWindowFocus() &&
                SystemClock.uptimeMillis() - lastCopy >= SamplePeriodMs
            ) {
                waiting = true
                handler.postDelayed(sample, AfterDrawMs)
            }
        }
        if (observer.isAlive) observer.addOnDrawListener(drawObserver)
        waiting = true
        handler.postDelayed(sample, AfterDrawMs)
        onDispose {
            active = false
            handler.removeCallbacks(sample)
            if (observer.isAlive) observer.removeOnDrawListener(drawObserver)
            if (!copying) bitmap?.recycle()
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val next = current.baseContext
        if (next === current) break
        current = next
    }
    return null
}
