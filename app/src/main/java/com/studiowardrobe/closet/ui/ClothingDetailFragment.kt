package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.util.ClothingArt

class ClothingDetailFragment :
    BaseScreen(R.layout.fragment_clothing_detail) {

    companion object {

        fun newInstance(
            clothingId: Long
        ): ClothingDetailFragment {

            return ClothingDetailFragment().apply {

                arguments = Bundle().apply {

                    putLong("clothing_id", clothingId)
                }
            }
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val clothingId = requireArguments()
            .getLong("clothing_id")

        val clothing = db.getClothing(clothingId)

        if (clothing == null) {
            message("Вещь не найдена")
            parentFragmentManager.popBackStack()
            return
        }

        ClothingArt.show(
            v<ImageView>(R.id.iv_clothing),
            clothing
        )

        v<TextView>(R.id.tv_clothing_name).text =
            clothing.name

        v<TextView>(R.id.tv_details).text =
            "Категория: ${clothing.category}\n" +
                    "Цвет: ${clothing.color}\n" +
                    "Сезон: ${clothing.season}"

        val wardrobeButton =
            v<Button>(R.id.btn_wardrobe)

        val favoriteButton =
            v<Button>(R.id.btn_favorite)

        fun refreshButtons() {

            wardrobeButton.text =
                if (
                    db.isInWardrobe(
                        userId,
                        clothingId
                    )
                ) {
                    "Удалить из гардероба"
                } else {
                    "Добавить в гардероб"
                }

            favoriteButton.text =
                if (
                    db.isFavorite(
                        userId,
                        clothingId
                    )
                ) {
                    "♥ Убрать из избранного"
                } else {
                    "♡ Добавить в избранное"
                }
        }

        wardrobeButton.setOnClickListener {

            if (
                db.isInWardrobe(
                    userId,
                    clothingId
                )
            ) {

                AlertDialog.Builder(requireContext())
                    .setTitle("Удаление вещи")
                    .setMessage("Удалить вещь из гардероба?")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить") { _, _ ->

                        val removed =
                            db.removeFromWardrobe(
                                userId,
                                clothingId
                            )

                        if (removed) {

                            message("Вещь удалена")

                        } else {

                            message(
                                "Сначала удалите вещь из сохранённых образов"
                            )
                        }

                        refreshButtons()
                    }
                    .show()

            } else {

                db.addToWardrobe(
                    userId,
                    clothingId
                )

                message("Вещь добавлена в гардероб")

                refreshButtons()
            }
        }

        favoriteButton.setOnClickListener {

            db.toggleFavorite(
                userId,
                clothingId
            )

            refreshButtons()
        }

        click(R.id.btn_back) {

            parentFragmentManager.popBackStack()
        }

        refreshButtons()
    }
}