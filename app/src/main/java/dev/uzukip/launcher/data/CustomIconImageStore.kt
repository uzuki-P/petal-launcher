package dev.uzukip.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import dev.uzukip.launcher.diagnostics.CrashLogStore
import java.util.UUID

/**
 * Pictures chosen as custom app icons. Each import is center-cropped to a square, scaled down and
 * saved as a PNG in app storage; overrides refer to it by file name.
 */
object CustomIconImageStore {
    private const val DIR = "custom_icons"
    private const val SIZE_PX = 256

    private val cache = object : LruCache<String, ImageBitmap>(24) {}

    private fun dir(context: Context) = File(context.filesDir, DIR).apply { mkdirs() }

    /** Copies the picked image into app storage. Returns the stored file name, or null if unreadable. */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val source = decode(context, uri) ?: return null
        val side = minOf(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        val scaled = if (side > SIZE_PX) Bitmap.createScaledBitmap(square, SIZE_PX, SIZE_PX, true) else square
        val name = "icon_${UUID.randomUUID().toString().take(12)}.png"
        File(dir(context), name).outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
        name
    }.onFailure { CrashLogStore.log("Icons", "Failed to import custom icon image", it) }.getOrNull()

    fun cachedOrNull(name: String): ImageBitmap? = cache.get(name)

    /** Loads a stored image; null when the file is gone (for example after restoring a backup elsewhere). */
    fun load(context: Context, name: String): ImageBitmap? {
        cache.get(name)?.let { return it }
        val file = File(dir(context), name)
        if (!file.isFile) return null
        val bitmap = BitmapFactory.decodeFile(file.path)?.asImageBitmap() ?: return null
        cache.put(name, bitmap)
        return bitmap
    }

    /** Deletes stored images that no override refers to any more (replaced or abandoned picks). */
    fun prune(context: Context, keep: Set<String>) {
        dir(context).listFiles()?.forEach { file ->
            if (file.name !in keep) {
                cache.remove(file.name)
                file.delete()
            }
        }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder applies EXIF rotation; sample large photos down while decoding.
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val shortest = minOf(info.size.width, info.size.height)
                if (shortest > SIZE_PX * 2) {
                    val ratio = shortest / (SIZE_PX * 2)
                    decoder.setTargetSize(info.size.width / ratio, info.size.height / ratio)
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE_PX) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
