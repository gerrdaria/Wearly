package com.studiowardrobe.closet.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object PhotoUtils {

    private const val MAX_SIDE = 500
    private const val MAX_BYTES = 102400

    fun compress(
        context: Context,
        uri: Uri
    ): ByteArray {

        val resolver = context.contentResolver

        val original = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {

            ImageDecoder.decodeBitmap(
                ImageDecoder.createSource(resolver, uri)
            ) { decoder, info, _ ->

                val width = info.size.width
                val height = info.size.height

                val scale = minOf(
                    1f,
                    MAX_SIDE.toFloat() /
                            maxOf(width, height)
                )

                decoder.setTargetSize(
                    (width * scale)
                        .roundToInt()
                        .coerceAtLeast(1),
                    (height * scale)
                        .roundToInt()
                        .coerceAtLeast(1)
                )

                decoder.allocator =
                    ImageDecoder.ALLOCATOR_SOFTWARE
            }

        } else {

            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    bounds
                )
            }

            require(
                bounds.outWidth > 0 &&
                        bounds.outHeight > 0
            ) {
                "Не удалось прочитать фотографию"
            }

            var sample = 1

            while (
                maxOf(
                    bounds.outWidth,
                    bounds.outHeight
                ) / sample > 1000
            ) {
                sample *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
            }

            requireNotNull(
                resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(
                        it,
                        null,
                        options
                    )
                }
            ) {
                "Не удалось открыть фотографию"
            }
        }

        val scale = minOf(
            1f,
            MAX_SIDE.toFloat() /
                    maxOf(original.width, original.height)
        )

        var bitmap = Bitmap.createScaledBitmap(
            original,
            (original.width * scale)
                .roundToInt()
                .coerceAtLeast(1),
            (original.height * scale)
                .roundToInt()
                .coerceAtLeast(1),
            true
        )

        if (bitmap !== original) {
            original.recycle()
        }

        try {

            while (true) {

                for (quality in 90 downTo 35 step 5) {

                    val bytes = ByteArrayOutputStream().use {
                            stream ->

                        check(
                            bitmap.compress(
                                Bitmap.CompressFormat.JPEG,
                                quality,
                                stream
                            )
                        )

                        stream.toByteArray()
                    }

                    if (bytes.size <= MAX_BYTES) {
                        return bytes
                    }
                }

                if (
                    maxOf(bitmap.width, bitmap.height) <= 120
                ) {
                    error("Не удалось сжать фотографию")
                }

                val smaller = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * 0.8f)
                        .roundToInt()
                        .coerceAtLeast(1),
                    (bitmap.height * 0.8f)
                        .roundToInt()
                        .coerceAtLeast(1),
                    true
                )

                if (smaller !== bitmap) {
                    bitmap.recycle()
                }

                bitmap = smaller
            }

        } finally {
            bitmap.recycle()
        }
    }
}