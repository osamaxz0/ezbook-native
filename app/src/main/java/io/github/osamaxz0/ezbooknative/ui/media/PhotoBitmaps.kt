// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Sources: MediaPresentation.kt MediaDismissDrag/MediaBackPreview; MediaReferenceClient.kt pixelSize
// (CachedImage.pixelSize header-bounds idea); FullscreenViewer.kt previewStandIn/controlsAreVisible;
// ZoomableImagePage.kt MediaZoomGeometry.fittedSize (slice-1 subset).
package io.github.osamaxz0.ezbooknative.ui.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.exifinterface.media.ExifInterface
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * The Photos drag: how media shrinks, rounds, and lets the session show through as it's pulled
 * down, and when letting go puts it away. Distances in one unit; [dismisses] takes dp and dp/s.
 */
data class MediaDismissDrag(val screenHeight: Float) {
    /** How far down the media is at its smallest and the session fully shows. */
    val range: Float = max(screenHeight * 0.5f, 1f)

    /** 0 at rest, 1 at the bottom of the range. */
    fun progress(distance: Float): Float = min(max(distance / range, 0f), 1f)

    fun scale(distance: Float): Float = 1 - (1 - minimumScale) * progress(distance)

    /** The drag distance a scale corresponds to, to pick up a spring-back. */
    fun distance(atScale: Float): Float = min(max((1 - atScale) / (1 - minimumScale), 0f), 1f) * range

    fun backdropAlpha(distance: Float): Float = 1 - progress(distance)

    /** Square at full screen, rounding toward the thumbnail's corners with the scale, so a release flies home already the thumbnail's shape. */
    fun cornerRadius(distance: Float, toward: Float): Float = toward * progress(distance)

    companion object {
        const val minimumScale: Float = 0.6f
        const val dismissDistance: Float = 120f
        const val dismissVelocity: Float = 900f

        /** Far enough, or flicked down; a flick back up keeps it. */
        fun dismisses(distance: Float, velocity: Float): Boolean =
            (distance > dismissDistance && velocity > -300f) || velocity > dismissVelocity
    }
}

/**
 * Android only: how far a predictive back gesture pulls the media at full progress, as
 * fractions of the pull-down's range ([MediaDismissDrag.range]) and of the screen's width.
 * At full progress the media is at about 88% of its size, as Android's own back preview.
 */
internal object MediaBackPreview {
    const val DOWN = 0.3f
    const val SIDEWAYS = 0.04f
}

/** Whether the viewer's controls show: shown by the user, or forced by TalkBack, unless a drag hid them. */
fun controlsAreVisible(isShowingControls: Boolean, voiceOver: Boolean, chromeHidden: Boolean): Boolean =
    (isShowingControls || voiceOver) && !chromeHidden

/** The rule the host applies: a still photo viewer always runs in the dark room. */
fun photoViewerIsDarkRoom(): Boolean = true

/** The image fitted inside the page, whole. */
internal fun fittedSize(image: Size, bounds: Size): Size {
    if (image.width <= 0 || image.height <= 0 || bounds.width <= 0 || bounds.height <= 0) return Size.Zero
    val scale = min(bounds.width / image.width, bounds.height / image.height)
    return Size(image.width * scale, image.height * scale)
}

/**
 * The resting frame for [pixelSize] in [bounds]: fitted inside the bounds inset by
 * [insetPx] on every side, centred — the viewer's one fit rule. The controller's
 * [PhotoViewerController.restingFrame] and the paging neighbour both go through here, so a
 * neighbour sliding in is drawn at exactly the frame it will occupy once it becomes the
 * current page (no scale/position jump at the landing flip). Unusable inputs (no bounds,
 * no pixel size) fall back to [bounds], matching the controller's old behaviour.
 */
internal fun restingFrameForSize(pixelSize: Size, bounds: Rect, insetPx: Float): Rect {
    if (bounds.width <= 0f || bounds.height <= 0f || pixelSize.width <= 0f || pixelSize.height <= 0f) {
        return bounds
    }
    val fitted = fittedSize(pixelSize, Size(bounds.width - insetPx * 2, bounds.height - insetPx * 2))
    return Rect(
        Offset(bounds.center.x - fitted.width / 2, bounds.center.y - fitted.height / 2),
        fitted,
    )
}

/**
 * The encoded image's pixel size, read from its header alone, orientation-adjusted so it matches
 * the post-EXIF bitmap Coil decodes (a rotated phone photo must not change fit when the full
 * bitmap replaces the stand-in). Null when the header cannot be read (e.g. a remote URL with no
 * local bytes) — callers then fall back to the stand-in bitmap's own size.
 */
suspend fun photoPixelSize(model: Any): Size? = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val swapped: Boolean
    when (model) {
        is File -> {
            BitmapFactory.decodeFile(model.absolutePath, bounds)
            swapped = exifSwapsDimensions(model.absolutePath)
        }
        is ByteArray -> {
            if (model.isEmpty()) return@withContext null
            BitmapFactory.decodeByteArray(model, 0, model.size, bounds)
            // Byte-array EXIF needs a stream; bounds-only reads here are for disk files in this
            // app (ByteArray is kept for parity with the source helper).
            swapped = false
        }
        else -> return@withContext null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
    if (swapped) Size(bounds.outHeight.toFloat(), bounds.outWidth.toFloat())
    else Size(bounds.outWidth.toFloat(), bounds.outHeight.toFloat())
}

private fun exifSwapsDimensions(path: String): Boolean = runCatching {
    when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_ROTATE_270,
        ExifInterface.ORIENTATION_TRANSPOSE, ExifInterface.ORIENTATION_TRANSVERSE -> true
        else -> false
    }
}.getOrDefault(false)

/**
 * Decode [model] (cached file or signed URL) through Coil — EXIF-aware, unlike BitmapFactory —
 * down-sampled so its long edge is at most [maxLongEdge] px. `allowHardware(false)`: the bitmap is
 * drawn/morphed by the flight, not handed to a hardware layer. Null on any load failure.
 */
suspend fun loadPhotoBitmap(ctx: Context, model: Any, maxLongEdge: Int): Bitmap? {
    // Cancellation is control flow, not a load failure: a cancelled caller (a page
    // flip relaunches the bitmap effect) must stop here, never resume and write the
    // old page's bitmap/state over the new page's first frames.
    try {
        return withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(ctx)
                .data(model)
                .size(maxLongEdge, maxLongEdge)
                .allowHardware(false)
                .build()
            val result = ctx.imageLoader.execute(request)
            if (result !is SuccessResult) return@withContext null
            result.image.toBitmap()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        return null
    }
}
