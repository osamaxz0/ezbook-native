package io.github.osamaxz0.ezbooknative.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Fire the system share sheet with a plain-text report. */
fun shareText(ctx: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        ctx.startActivity(
            Intent.createChooser(intent, subject)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * Share [text] as a real `.txt` attachment instead of an `EXTRA_TEXT` blob.
 *
 * The text share works, but some targets truncate long strings — a 2,000-line
 * app log is routinely cut. Writing it to `cacheDir/shared/` and handing out a
 * `FileProvider` URI keeps the whole file intact (Gmail attaches it, Drive
 * uploads it, and so on). Returns false when the file could not be written, so
 * the caller can fall back to [shareText].
 */
fun shareTextFile(ctx: Context, subject: String, fileName: String, text: String): Boolean = runCatching {
    val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, fileName)
    file.writeText(text)
    val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_STREAM, uri)
        // The receiving app runs under a different uid: without this it cannot
        // read the URI and attaches nothing.
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri(fileName, uri)
    }
    ctx.startActivity(
        Intent.createChooser(intent, subject)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
}.getOrDefault(false)

/** Open a web link in the system browser. No-op when nothing handles it. */
fun openUrl(ctx: Context, url: String) {
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Copy to the system clipboard. Returns false when the clipboard is unavailable. */
fun copyText(ctx: Context, label: String, text: String): Boolean = runCatching {
    val cm = ctx.getSystemService(ClipboardManager::class.java)
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    true
}.getOrDefault(false)

/* ---------------------------------------------------------------- photos --- */

/** What the photo viewer is showing. Only one kind exists today; the type is
 *  kept narrow so a viewer opened from something other than a URL has a
 *  single place to extend. */
sealed interface PhotoTarget {
    data class Url(val url: String) : PhotoTarget
    /** Disk-cached picture (0.90.48) — viewer/save read it with no network. */
    data class File(val file: java.io.File) : PhotoTarget

    fun tag(): String = when (this) {
        is Url -> url
        is File -> file.absolutePath
    }

    /** The model Coil should load (signed URL string, or the cached file). */
    fun model(): Any = when (this) {
        is Url -> url
        is File -> file
    }
}

/**
 * One page of a presented photo gallery. [PhotoTarget] itself carries no
 * thumbnail frame or id (inspected: only the URL/file), so the flight's
 * source id rides alongside — the thumbnail registers its live rect in
 * `PhotoZoomSources` under this id, which is how a close from a paged-to
 * page can land on that page's thumbnail instead of the opened one.
 */
data class PhotoPage(
    val target: PhotoTarget,
    val sourceId: String,
)

/**
 * Fetch a picture through the *same* Coil loader that draws it, so an image
 * already on screen is served from memory rather than re-downloaded.
 *
 * Decoding goes through Coil too: a 12 MP camera JPEG at full size is ~48 MB
 * as an ARGB_8888 bitmap, which is a real OOM candidate on a 2 GB phone. Coil
 * down-samples to its default limit (~4096 px), which is plenty for a receipt.
 *
 * Returns null when the load fails — the caller reports that to the user rather
 * than writing a zero-byte file.
 */
suspend fun loadPhotoBytes(ctx: Context, model: Any): ByteArray? = runCatching {
    withContext(Dispatchers.IO) {
        val request = ImageRequest.Builder(ctx).data(model).build()
        val result = ctx.imageLoader.execute(request)
        if (result !is SuccessResult) return@withContext null
        val bitmap = result.image.toBitmap()
        val out = java.io.ByteArrayOutputStream()
        // PNG only when the source has alpha; JPEG keeps a receipt under ~1 MB
        // instead of the ~8 MB a lossless re-encode would cost.
        val png = bitmap.hasAlpha()
        bitmap.compress(
            if (png) android.graphics.Bitmap.CompressFormat.PNG
            else android.graphics.Bitmap.CompressFormat.JPEG,
            92,
            out,
        )
        out.toByteArray()
    }
}.getOrNull()

/**
 * Save photo bytes into the shared gallery.
 *
 * API 29+ goes through MediaStore, which needs no permission at all and puts
 * the file in `Pictures/ezBookkeeping/`. API 26–28 has no scoped-storage
 * MediaStore path and this app deliberately does not hold
 * WRITE_EXTERNAL_STORAGE, so that route is served by [writePhotoToUri] after an
 * `ACTION_CREATE_DOCUMENT` pick instead of reaching this function.
 *
 * Returns the display name that was written, or null on failure.
 */
@RequiresApi(Build.VERSION_CODES.Q)
suspend fun savePhoto(
    ctx: Context,
    @Suppress("UNUSED_PARAMETER") target: PhotoTarget,
    bytes: ByteArray,
    fileName: String,
): String? = runCatching {
    withContext(Dispatchers.IO) {
        val resolver = ctx.contentResolver
        val mime = mimeFor(fileName)
        val name = uniqueName(ctx, fileName)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ezBookkeeping")
            // Hidden until the bytes are fully written, so the gallery never
            // shows a half-saved receipt.
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext null
        val ok = runCatching {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } != null
        }.getOrDefault(false)
        if (!ok) {
            runCatching { resolver.delete(uri, null, null) }
            return@withContext null
        }
        runCatching {
            resolver.update(uri, ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }, null, null)
        }
        name
    }
}.getOrNull()

/**
 * Write photo bytes to a document URI the user picked via
 * `ACTION_CREATE_DOCUMENT` (the API 26–28 save path).
 *
 * The URI must come from a document provider — a plain `file://` or an
 * unrelated tree URI is not writable here, and `openOutputStream` then fails
 * rather than truncating anything.
 */
suspend fun writePhotoToUri(ctx: Context, uri: Uri, bytes: ByteArray): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
        }.getOrDefault(false)
    }

/** Hand a photo to the share sheet as a real image attachment. */
suspend fun sharePhoto(ctx: Context, bytes: ByteArray, fileName: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val mime = mimeFor(fileName)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri(fileName, uri)
            }
            ctx.startActivity(
                Intent.createChooser(intent, "Share photo")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
    }

/** A save-file name no existing picture in Pictures/ezBookkeeping is called. */
@RequiresApi(Build.VERSION_CODES.Q)
private fun uniqueName(ctx: Context, fileName: String): String {
    val stem = fileName.substringBeforeLast('.', fileName)
    val ext = fileName.substringAfterLast('.', "jpg")
    var candidate = fileName
    var n = 1
    // Bounded: MediaStore accepts a duplicate DISPLAY_NAME by appending its own
    // suffix, so an unbounded loop would only ever be a spin risk.
    while (n < 100 && photoExists(ctx, candidate)) {
        candidate = "$stem ($n).$ext"
        n++
    }
    return candidate
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun photoExists(ctx: Context, name: String): Boolean = runCatching {
    ctx.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        arrayOf(MediaStore.Images.Media._ID),
        "${MediaStore.Images.Media.RELATIVE_PATH}=? AND ${MediaStore.Images.Media.DISPLAY_NAME}=?",
        arrayOf("${Environment.DIRECTORY_PICTURES}/ezBookkeeping/", name),
        null,
    )?.use { it.count > 0 } ?: false
}.getOrDefault(false)

private fun mimeFor(fileName: String): String =
    when (fileName.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic" -> "image/heic"
        else -> "image/jpeg"
    }
