package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.studiowardrobe.closet.R

class OutfitEditorFragment :
    BaseScreen(R.layout.fragment_outfit_editor) {

    private val selectedIds = mutableSetOf<Long>()

    companion object {

        fun newInstance(
            outfitId: Long
        ): OutfitEditorFragment {

            return OutfitEditorFragment().apply {

                arguments = Bundle().apply {

                    putLong("outfit_id", outfitId)
                }
            }
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val outfitId = arguments
            ?.getLong("outfit_id", -1L)
            ?: -1L

        val existingOutfit =
            if (outfitId != -1L) {
                db.getOutfit(userId, outfitId)
            } else {
                null
            }

        if (outfitId != -1L && existingOutfit == null) {

            message("Образ не найден")

            parentFragmentManager.popBackStack()

            return
        }

        val outfitName =
            v<EditText>(R.id.et_outfit_name)

        v<TextView>(R.id.tv_title).text =
            if (existingOutfit == null) {
                "Создание образа"
            } else {
                "Редактирование образа"
            }

        selectedIds.clear()

        // Восстановление выбора при повороте экрана
        val restoredIds = savedInstanceState
            ?.getLongArray("selected_ids")

        if (restoredIds != null) {

            selectedIds.addAll(
                restoredIds.toList()
            )

        } else {

            existingOutfit?.clothes?.forEach {
                selectedIds.add(it.id)
            }
        }

        if (savedInstanceState == null) {

            outfitName.setText(
                existingOutfit?.name ?: ""
            )
        }

        val adapter = initCards()

        fun renderPreview() {

            val selected = selectedIds.mapNotNull {
                db.getClothing(it)
            }

            val cards = selected.map { clothing ->

                clothingCard(clothing) {

                    // Нажатие на карточку позволяет
                    // убрать вещь из текущего образа
                    AlertDialog.Builder(requireContext())
                        .setTitle("Убрать вещь?")
                        .setMessage(clothing.name)
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Убрать") { _, _ ->

                            selectedIds.remove(clothing.id)

                            renderPreview()
                        }
                        .show()
                }
            }

            v<TextView>(R.id.tv_selected_count).text =
                "Выбрано вещей: ${selected.size}"

            display(
                adapter,
                cards,
                "Выберите вещи из своего гардероба"
            )
        }

        // Выбор одежды с помощью диалога
        click(R.id.btn_select_clothes) {

            val wardrobe = db.getWardrobe(userId)

            if (wardrobe.isEmpty()) {

                message(
                    "Сначала добавьте вещи в гардероб"
                )

                return@click
            }

            val names = wardrobe.map {

                "${it.name} — ${it.category}"

            }.toTypedArray()

            val draft = selectedIds.toMutableSet()

            val checked = BooleanArray(
                wardrobe.size
            ) { index ->

                wardrobe[index].id in draft
            }

            AlertDialog.Builder(requireContext())
                .setTitle("Выберите одежду")
                .setMultiChoiceItems(
                    names,
                    checked
                ) { _, which, isChecked ->

                    val id = wardrobe[which].id

                    if (isChecked) {
                        draft.add(id)
                    } else {
                        draft.remove(id)
                    }
                }
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Готово") { _, _ ->

                    selectedIds.clear()
                    selectedIds.addAll(draft)

                    renderPreview()
                }
                .show()
        }

        // Сохранение образа
        click(R.id.btn_save_outfit) {

            val name = outfitName.text
                .toString().trim()

            if (name.isBlank()) {

                message("Введите название образа")

                return@click
            }

            if (selectedIds.size < 2) {

                message("Выберите минимум две вещи")

                return@click
            }

            val result = runCatching {

                db.saveOutfit(
                    userId = userId,
                    outfitId =
                        if (outfitId == -1L) {
                            null
                        } else {
                            outfitId
                        },
                    name = name,
                    clothingIds = selectedIds.toList()
                )
            }

            result.onSuccess {

                message("Образ сохранён")

                app.showRoot(OutfitsFragment())
            }

            result.onFailure { error ->

                message(
                    if (error is IllegalArgumentException) {
                        error.message ?: "Ошибка сохранения"
                    } else {
                        "Не удалось сохранить образ"
                    }
                )
            }
        }

        val deleteButton =
            v<Button>(R.id.btn_delete_outfit)

        val favoriteButton =
            v<Button>(R.id.btn_outfit_favorite)

        // Удаление и избранное доступны
        // только для уже сохранённого образа
        if (existingOutfit == null) {

            deleteButton.visibility = View.GONE
            favoriteButton.visibility = View.GONE

        } else {

            fun refreshFavorite() {

                val favorite = db.getOutfit(
                    userId,
                    outfitId
                )?.isFavorite == true

                favoriteButton.text =
                    if (favorite) {
                        "♥ Убрать из избранного"
                    } else {
                        "♡ Добавить в избранное"
                    }
            }

            favoriteButton.setOnClickListener {

                db.toggleOutfitFavorite(
                    userId,
                    outfitId
                )

                refreshFavorite()
            }

            deleteButton.setOnClickListener {

                AlertDialog.Builder(requireContext())
                    .setTitle("Удалить образ?")
                    .setMessage(
                        "Образ также будет удалён из календаря"
                    )
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить") { _, _ ->

                        db.deleteOutfit(
                            userId,
                            outfitId
                        )

                        message("Образ удалён")

                        app.showRoot(OutfitsFragment())
                    }
                    .show()
            }

            refreshFavorite()
        }

        click(R.id.btn_back) {

            parentFragmentManager.popBackStack()
        }

        renderPreview()
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        super.onSaveInstanceState(outState)

        outState.putLongArray(
            "selected_ids",
            selectedIds.toLongArray()
        )
    }
}