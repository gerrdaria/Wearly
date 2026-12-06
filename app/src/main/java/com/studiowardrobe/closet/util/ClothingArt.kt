package com.studiowardrobe.closet.util

import android.graphics.*
import android.graphics.drawable.Drawable
import android.widget.ImageView
import com.studiowardrobe.closet.data.Clothing

object ClothingArt {

    fun show(imageView: ImageView, clothing: Clothing) {

        val photo = clothing.photoBytes

        if (photo != null) {

            val bitmap = BitmapFactory.decodeByteArray(
                photo,
                0,
                photo.size
            )

            if (bitmap != null) {

                imageView.setImageBitmap(bitmap)
                imageView.contentDescription = clothing.name

                return
            }
        }

        val resourceId = imageView.resources.getIdentifier(
            "clothing_${clothing.id}",
            "drawable",
            imageView.context.packageName
        )

        if (resourceId != 0) {

            imageView.setImageResource(resourceId)

        } else {

            imageView.setImageDrawable(
                ClothingDrawable(clothing)
            )
        }

        imageView.contentDescription = clothing.name
    }
}

private class ClothingDrawable(
    private val clothing: Clothing
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var opacity = 255

    private val clothingColor =
        Color.parseColor(clothing.colorHex)

    override fun draw(canvas: Canvas) {

        val size = minOf(
            bounds.width(),
            bounds.height()
        ).toFloat()

        if (size <= 0f) return

        canvas.save()

        canvas.translate(
            bounds.left + (bounds.width() - size) / 2f,
            bounds.top + (bounds.height() - size) / 2f
        )

        canvas.scale(size / 100f, size / 100f)

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F2EAFB")
        paint.alpha = opacity

        canvas.drawRoundRect(
            2f, 2f, 98f, 98f,
            10f, 10f, paint
        )

        when (clothing.category) {

            "Верх" -> drawTop(canvas)

            "Низ" -> {
                if (clothing.id in 15L..16L) {
                    drawSkirt(canvas)
                } else {
                    drawPants(canvas)
                }
            }

            "Платья" -> drawDress(canvas)

            "Верхняя одежда" -> drawCoat(canvas)

            "Обувь" -> drawShoes(canvas)

            "Аксессуары" -> {
                when (clothing.id) {
                    29L -> drawScarf(canvas)
                    30L -> drawGlasses(canvas)
                    else -> drawBag(canvas)
                }
            }
        }

        canvas.restore()
    }

    // Рисование многоугольника с контуром
    private fun shape(
        canvas: Canvas,
        vararg points: Float
    ) {

        val path = Path()

        path.moveTo(points[0], points[1])

        for (i in 2 until points.size step 2) {
            path.lineTo(points[i], points[i + 1])
        }

        path.close()

        paint.style = Paint.Style.FILL
        paint.color = clothingColor
        paint.alpha = opacity

        canvas.drawPath(path, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.parseColor("#62566F")
        paint.alpha = opacity

        canvas.drawPath(path, paint)

        paint.style = Paint.Style.FILL
    }

    private fun drawTop(canvas: Canvas) {

        val longSleeves = clothing.id in 7L..10L ||
                clothing.id in 3L..4L

        val sleeveBottom =
            if (longSleeves) 68f else 43f

        shape(
            canvas,
            35f, 20f, 43f, 20f,
            50f, 28f, 57f, 20f,
            65f, 20f, 86f, 35f,
            78f, sleeveBottom,
            67f, 45f, 67f, 83f,
            33f, 83f, 33f, 45f,
            22f, sleeveBottom, 14f, 35f
        )
    }

    private fun drawPants(canvas: Canvas) {

        shape(
            canvas,
            29f, 15f, 71f, 15f,
            76f, 87f, 55f, 87f,
            50f, 44f, 45f, 87f,
            24f, 87f
        )
    }

    private fun drawSkirt(canvas: Canvas) {

        shape(
            canvas,
            36f, 20f, 64f, 20f,
            82f, 83f, 18f, 83f
        )
    }

    private fun drawDress(canvas: Canvas) {

        shape(
            canvas,
            37f, 13f, 45f, 13f,
            50f, 24f, 55f, 13f,
            63f, 13f, 66f, 34f,
            59f, 44f, 82f, 88f,
            18f, 88f, 41f, 44f,
            34f, 34f
        )
    }

    private fun drawCoat(canvas: Canvas) {

        shape(
            canvas,
            35f, 12f, 65f, 12f,
            82f, 24f, 88f, 70f,
            72f, 72f, 65f, 40f,
            70f, 89f, 30f, 89f,
            35f, 40f, 28f, 72f,
            12f, 70f, 18f, 24f
        )

        paint.color = Color.parseColor("#62566F")
        paint.strokeWidth = 1.5f

        canvas.drawLine(
            50f, 18f, 50f, 86f, paint
        )
    }

    private fun drawShoes(canvas: Canvas) {

        shape(
            canvas,
            20f, 39f, 43f, 39f,
            48f, 55f, 76f, 62f,
            84f, 72f, 84f, 80f,
            17f, 80f, 15f, 65f
        )

        paint.color = Color.parseColor("#62566F")
        paint.strokeWidth = 2f

        canvas.drawLine(
            18f, 73f, 82f, 73f, paint
        )
    }

    private fun drawBag(canvas: Canvas) {

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = clothingColor

        canvas.drawOval(
            35f, 13f, 65f, 57f, paint
        )

        shape(
            canvas,
            24f, 38f, 76f, 38f,
            83f, 84f, 17f, 84f
        )
    }

    private fun drawScarf(canvas: Canvas) {

        shape(
            canvas,
            30f, 17f, 70f, 17f,
            75f, 34f, 57f, 42f,
            70f, 86f, 54f, 90f,
            42f, 48f, 25f, 70f,
            14f, 57f, 38f, 33f
        )
    }

    private fun drawGlasses(canvas: Canvas) {

        paint.style = Paint.Style.FILL
        paint.color = clothingColor

        canvas.drawRoundRect(
            12f, 36f, 45f, 62f,
            7f, 7f, paint
        )

        canvas.drawRoundRect(
            55f, 36f, 88f, 62f,
            7f, 7f, paint
        )

        paint.strokeWidth = 4f

        canvas.drawLine(
            45f, 44f, 55f, 44f, paint
        )
    }

    override fun setAlpha(alpha: Int) {
        opacity = alpha
        invalidateSelf()
    }

    override fun setColorFilter(
        colorFilter: ColorFilter?
    ) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int {
        return PixelFormat.TRANSLUCENT
    }
}