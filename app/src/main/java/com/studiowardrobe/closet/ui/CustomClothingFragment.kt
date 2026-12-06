package com.studiowardrobe.closet.ui

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.data.CloudWardrobe
import com.studiowardrobe.closet.util.PhotoUtils

class CustomClothingFragment :
    BaseScreen(R.layout.fragment_custom_clothing) {

    private var photoBytes: ByteArray? = null

    private val colors = linkedMapOf(
        "Белый" to "#FFFFFF",
        "Чёрный" to "#292929",
        "Серый" to "#999999",
        "Бежевый" to "#D7C1A5",
        "Коричневый" to "#936C50",
        "Синий" to "#527DA8",
        "Голубой" to "#A6C8E5",
        "Розовый" to "#E9A6BA",
        "Фиолетовый" to "#A88ACC",
        "Зелёный" to "#7FA58A",
        "Красный" to "#B33B40",
        "Жёлтый" to "#E7C65F",
        "Оранжевый" to "#D98A50",
        "Разноцветный" to "#BFA0A0"
    )

    private val photoPicker =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->

            if (uri != null && view != null) {

                val context =
                    requireContext().applicationContext

                val saveButton =
                    v<Button>(R.id.btn_save_custom)

                saveButton.isEnabled = false

                v<TextView>(R.id.tv_photo_status).text =
                    "Обработка фотографии..."

                authJob(
                    button = v(R.id.btn_pick_photo),
                    task = {
                        PhotoUtils.compress(
                            context,
                            uri
                        )
                    }
                ) { result ->

                    result.onSuccess {

                        photoBytes = it

                        renderPhoto()
                    }

                    result.onFailure {

                        message(
                            "Не удалось обработать фотографию"
                        )

                        renderPhoto()
                    }

                    saveButton.isEnabled = true
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(
            view,
            savedInstanceState
        )

        photoBytes = savedInstanceState
            ?.getByteArray("custom_photo")
            ?: photoBytes

        val name =
            v<EditText>(R.id.et_custom_name)

        val category =
            v<Spinner>(R.id.sp_custom_category)

        val color =
            v<Spinner>(R.id.sp_custom_color)

        val season =
            v<Spinner>(R.id.sp_custom_season)

        val saveButton =
            v<Button>(R.id.btn_save_custom)

        val photoButton =
            v<Button>(R.id.btn_pick_photo)

        setupSpinner(
            category,
            db.getCatalog()
                .map { it.category }
                .distinct()
        )

        setupSpinner(
            color,
            colors.keys.toList()
        )

        setupSpinner(
            season,
            listOf(
                "Всесезонный",
                "Лето",
                "Демисезон",
                "Зима"
            )
        )

        val count = db.getCustomCount(userId)

        v<TextView>(R.id.tv_custom_limit).text =
            "Собственные вещи: $count из " +
                    CloudWardrobe.MAX_CUSTOM_ITEMS

        renderPhoto()

        photoButton.setOnClickListener {
            photoPicker.launch(arrayOf("image/*"))
        }

        click(R.id.btn_back) {

            if (saveButton.isEnabled) {
                parentFragmentManager.popBackStack()
            }
        }

        saveButton.setOnClickListener {

            val photo = photoBytes

            val enteredName =
                name.text.toString().trim()

            if (photo == null) {

                message("Выберите фотографию")

                return@setOnClickListener
            }

            if (enteredName.length !in 2..60) {

                message(
                    "Введите название от 2 до 60 символов"
                )

                return@setOnClickListener
            }

            if (
                db.getCustomCount(userId) >=
                CloudWardrobe.MAX_CUSTOM_ITEMS
            ) {

                message(
                    "Достигнут лимит собственных вещей"
                )

                return@setOnClickListener
            }

            val selectedCategory =
                category.selectedItem.toString()

            val selectedColor =
                color.selectedItem.toString()

            val selectedSeason =
                season.selectedItem.toString()

            val colorHex = colors.getValue(
                selectedColor
            )

            val database = db
            val currentUser = userId

            photoButton.isEnabled = false

            saveButton.text = "Сохранение..."

            authJob(
                button = saveButton,
                task = {

                    database.addCustomClothing(
                        userId = currentUser,
                        name = enteredName,
                        category = selectedCategory,
                        color = selectedColor,
                        season = selectedSeason,
                        colorHex = colorHex,
                        photo = photo
                    )
                }
            ) { result ->

                photoButton.isEnabled = true

                saveButton.text =
                    "Сохранить в гардероб"

                result.onSuccess {

                    message("Вещь добавлена в гардероб")

                    app.showRoot(WardrobeFragment())
                }

                result.onFailure {

                    message(
                        "Не удалось сохранить вещь. " +
                                "Проверьте интернет и лимит"
                    )
                }
            }
        }
    }

    private fun renderPhoto() {

        val photo = photoBytes

        if (photo != null) {

            val bitmap = BitmapFactory.decodeByteArray(
                photo,
                0,
                photo.size
            )

            v<ImageView>(R.id.iv_custom_photo)
                .setImageBitmap(bitmap)

            val sizeKb = (photo.size + 1023) / 1024

            v<TextView>(R.id.tv_photo_status).text =
                "Фото готово: $sizeKb КБ"

        } else {

            v<TextView>(R.id.tv_photo_status).text =
                "Фотография будет автоматически сжата"
        }
    }

    private fun setupSpinner(
        spinner: Spinner,
        values: List<String>
    ) {

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            values
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        super.onSaveInstanceState(outState)

        outState.putByteArray(
            "custom_photo",
            photoBytes
        )
    }
}