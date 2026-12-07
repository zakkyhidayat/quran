package io.zakkyhidayat.quran.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

/** Engsel vertikal yang buram: area ini tidak bisa digambar, jadi dua panel dipisah tepat di tepinya. */
data class VerticalHinge(val leftSegment: Dp, val hingeWidth: Dp)

/**
 * Hitung engsel yang memisahkan layar, tanpa tipe Android (bisa diuji di JVM).
 * Null bila lipatan horizontal (posisi meja), bukan buram (lipatan biasa), menyentuh tepi, atau salah satu sisinya
 * lebih sempit dari [minPanePx] sehingga satu panel tidak muat.
 */
fun verticalHingeOrNull(
    vertical: Boolean,
    opaque: Boolean,
    leftPx: Int,
    rightPx: Int,
    screenWidthPx: Int,
    minPanePx: Int,
): Pair<Int, Int>? {
    if (!vertical || !opaque) return null
    if (leftPx < minPanePx || screenWidthPx - rightPx < minPanePx) return null
    if (rightPx <= leftPx) return null
    return leftPx to rightPx
}

/**
 * Lipatan vertikal dari sistem (buku atau datar), dalam dp. Pembaruan mengikuti lipat dan buka otomatis, karena
 * WindowInfoTracker memberi tahu setiap perubahan posisi. Null di ponsel biasa dan saat tertutup.
 */
@Composable
fun rememberVerticalHinge(minPaneDp: Dp = 280.dp): VerticalHinge? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = context.findActivity() ?: return null
    val info by produceState<WindowLayoutInfo?>(null, activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { value = it }
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val feature = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull() ?: return null
    val pair = verticalHingeOrNull(
        vertical = feature.orientation == FoldingFeature.Orientation.VERTICAL,
        opaque = feature.occlusionType == FoldingFeature.OcclusionType.FULL,
        leftPx = feature.bounds.left,
        rightPx = feature.bounds.right,
        screenWidthPx = with(density) { screenWidthDp.dp.roundToPx() },
        minPanePx = with(density) { minPaneDp.roundToPx() },
    ) ?: return null
    return with(density) {
        VerticalHinge(leftSegment = pair.first.toDp(), hingeWidth = (pair.second - pair.first).toDp())
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
