package io.github.nickoh1.droidstation.data.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** The kinds of picture we keep for a game, and how big they're stored. */
enum class ArtworkKind(val fileTag: String, val maxSize: Int) {
    /** Box art for the tiles: shown at about 140 dp, so 512 px is plenty. */
    COVER("cover", 512),
    /**
     * Full-screen background. libretro's screenshots are the game's own
     * resolution (often 320 px wide), so this only shrinks the odd big one.
     */
    BACKGROUND("background", 1280),
}

/**
 * Keeps downloaded artwork as files in the app's private storage
 * (filesDir/artwork). Files there are only removed with the app or by
 * "Clear storage", unlike the cache folder, which Android may empty.
 *
 * Images are shrunk before saving: a box scan straight from a site can be
 * a few megabytes, and a big library would fill the storage.
 */
class ArtworkStore(context: Context) {
    private val folder = File(context.filesDir, "artwork")

    /**
     * Shrinks the downloaded image [bytes] and saves them for the game with
     * [gameUri]. Returns the saved file's path, or null if [bytes] isn't an
     * image or saving failed. Blocks, so call it on a background thread.
     */
    fun save(gameUri: String, kind: ArtworkKind, bytes: ByteArray): String? {
        val bitmap = decodeScaled(bytes, kind.maxSize) ?: return null
        // JPEG is much smaller, but has no transparency, so pictures with
        // transparent parts (some box scans) are kept as PNG.
        val (format, extension) =
            if (bitmap.hasAlpha()) Bitmap.CompressFormat.PNG to "png" else Bitmap.CompressFormat.JPEG to "jpg"

        folder.mkdirs()
        // The time in the name makes every download a new file. Coil keeps
        // images in memory by file name, so reusing a name could show the old picture.
        val file = File(folder, "${fileKey(gameUri)}-${kind.fileTag}-${System.currentTimeMillis()}.$extension")
        return try {
            file.outputStream().use { bitmap.compress(format, 90, it) }
            file.absolutePath
        } catch (e: IOException) {
            file.delete()
            null
        } finally {
            bitmap.recycle() // frees the pixel memory now instead of waiting for the garbage collector
        }
    }

    /** Deletes every artwork file not in [keep], e.g. pictures of removed games. */
    fun deleteAllExcept(keep: Set<String>) {
        folder.listFiles()?.forEach { file ->
            if (file.absolutePath !in keep) file.delete()
        }
    }

    /**
     * Decodes the image at a size close to [maxSize] on its longest side.
     *
     * Decoding a full-size image just to shrink it wastes memory, so
     * BitmapFactory first reads only the size ("bounds"), then decodes at
     * 1/2, 1/4... of it (inSampleSize), and the rest is scaled exactly.
     */
    private fun decodeScaled(bytes: ByteArray, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null // not an image

        var sample = 1
        while (longest / (sample * 2) >= maxSize) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null

        val scale = maxSize.toFloat() / maxOf(decoded.width, decoded.height)
        if (scale >= 1f) return decoded
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true, // smooth scaling
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    /** A short, file-name-safe code for a game's URI (the start of its SHA-1 hash). */
    private fun fileKey(gameUri: String): String =
        MessageDigest.getInstance("SHA-1").digest(gameUri.toByteArray())
            .take(8).joinToString("") { "%02x".format(it) }
}
