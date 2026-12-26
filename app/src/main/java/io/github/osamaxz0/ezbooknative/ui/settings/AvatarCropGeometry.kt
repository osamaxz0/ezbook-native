package io.github.osamaxz0.ezbooknative.ui.settings

import kotlin.math.max

internal data class AvatarCropTransform(
    val viewportPx: Int = 0,
    val scale: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
)

internal fun resizeAvatarCropTransform(
    bitmapWidth: Int,
    bitmapHeight: Int,
    previous: AvatarCropTransform,
    viewportPx: Int,
): AvatarCropTransform {
    if (bitmapWidth <= 0 || bitmapHeight <= 0 || viewportPx <= 0) return previous
    if (viewportPx == previous.viewportPx) return previous

    val viewport = viewportPx.toFloat()
    val cover = max(viewport / bitmapWidth, viewport / bitmapHeight)
    if (previous.viewportPx <= 0 || previous.scale <= 0f) {
        return AvatarCropTransform(
            viewportPx = viewportPx,
            scale = cover,
            offsetX = (viewport - bitmapWidth * cover) / 2f,
            offsetY = (viewport - bitmapHeight * cover) / 2f,
        )
    }

    val oldViewport = previous.viewportPx.toFloat()
    val oldCover = max(oldViewport / bitmapWidth, oldViewport / bitmapHeight)
    val zoom = (previous.scale / oldCover).coerceIn(1f, 5f)
    val centerX = ((oldViewport / 2f - previous.offsetX) / previous.scale)
        .coerceIn(0f, bitmapWidth.toFloat())
    val centerY = ((oldViewport / 2f - previous.offsetY) / previous.scale)
        .coerceIn(0f, bitmapHeight.toFloat())
    val newScale = cover * zoom

    return AvatarCropTransform(
        viewportPx = viewportPx,
        scale = newScale,
        offsetX = (viewport / 2f - centerX * newScale)
            .coerceIn(viewport - bitmapWidth * newScale, 0f),
        offsetY = (viewport / 2f - centerY * newScale)
            .coerceIn(viewport - bitmapHeight * newScale, 0f),
    )
}
