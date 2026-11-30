package com.kitalonlabs.neogold.engine.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.kitalonlabs.neogold.engine.vision.ImageFrame
import java.io.IOException
import java.io.InputStream

/**
 * Turns a photo the health worker picked from the phone into the frame the screening pipeline reads.
 *
 * The photo is read straight from the system picker's stream, downsampled to the same long edge as a camera photo and
 * turned upright from its EXIF orientation. Nothing is written to disk: the pixels live in an [ImageFrame] in memory for
 * as long as the analysis needs them (doc 8 Section 2: screening images are never written to disk).
 *
 * The stream is opened more than once (bounds, pixels, orientation); a content URI from the picker allows that.
 */
@Suppress("DEPRECATION") // android.media.ExifInterface: the androidx one is a new dependency, which the project avoids
object GalleryPhotoLoader {

    /** The long edge a camera photo has after decoding (`DownsampledImageDecoder`), so both photos match. */
    const val TARGET_LONG_EDGE = 1600

    private const val DEGREES_90 = 90f
    private const val DEGREES_180 = 180f
    private const val DEGREES_270 = 270f

    /**
     * Reads [openStream] into an [ImageFrame], or null when the file is not an image the phone can read. A corrupt or
     * unsupported file is "this photo cannot be used", never a crash.
     */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    fun load(openStream: () -> InputStream?): ImageFrame? = try {
        val size = bounds(openStream)
        val photo = size?.let { decode(openStream, it.first, it.second) }
        if (photo == null) {
            null
        } else {
            val upright = upright(photo, openStream)
            if (upright !== photo) photo.recycle()
            val scaled = scaledToLongEdge(upright)
            if (scaled !== upright) upright.recycle()
            val frame = frameOf(scaled)
            scaled.recycle()
            frame
        }
    } catch (_: Exception) {
        null
    }

    /**
     * The stored pixel size, read without decoding the pixels. A bounds-only decode returns no bitmap by design, so only
     * the options can say whether the stream was an image at all.
     */
    private fun bounds(openStream: () -> InputStream?): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = openStream() ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, options) }
        return if (options.outWidth > 0 && options.outHeight > 0) {
            options.outWidth to options.outHeight
        } else {
            null
        }
    }

    /** The photo at the smallest power-of-two sample that still leaves at least [TARGET_LONG_EDGE] pixels. */
    private fun decode(openStream: () -> InputStream?, width: Int, height: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(width, height)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return openStream()?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun sampleSize(width: Int, height: Int): Int {
        val longEdge = if (width > height) width else height
        var sample = 1
        while (longEdge / (sample * 2) >= TARGET_LONG_EDGE) sample *= 2
        return sample
    }

    /** The photo turned the way the phone showed it when it was taken. */
    private fun upright(bitmap: Bitmap, openStream: () -> InputStream?): Bitmap {
        val matrix = Matrix()
        when (orientation(openStream)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(DEGREES_90)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(DEGREES_180)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(DEGREES_270)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(DEGREES_90)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(DEGREES_270)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    @Suppress("SwallowedException") // no readable orientation means the photo is already upright, which is the default
    private fun orientation(openStream: () -> InputStream?): Int = try {
        openStream()?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    } catch (_: RuntimeException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun scaledToLongEdge(bitmap: Bitmap): Bitmap {
        val longEdge = if (bitmap.width > bitmap.height) bitmap.width else bitmap.height
        if (longEdge <= TARGET_LONG_EDGE) return bitmap
        val ratio = TARGET_LONG_EDGE / longEdge.toFloat()
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun frameOf(bitmap: Bitmap): ImageFrame {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return ImageFrame(bitmap.width, bitmap.height, pixels)
    }
}
