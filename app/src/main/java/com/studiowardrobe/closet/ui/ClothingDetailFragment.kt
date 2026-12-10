package com.studiowardrobe.closet.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.data.ClothingLinks
import com.studiowardrobe.closet.util.ClothingArt

class ClothingDetailFragment :
    BaseScreen(R.layout.fragment_clothing_detail) {

    companion object {

        fun newInstance(
            clothingId: Long
        ): ClothingDetailFragment {

            return ClothingDetailFragment().apply {

                arguments = Bundle().apply {
                    putLong(
                        "clothing_id",
                        clothingId
                    )
                }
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

        val clothingId = requireArguments()
            .getLong("clothing_id")

        val clothing =
            db.getClothing(clothingId)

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

        v<TextView>(R.id.tv_clothing_source).text =
            if (clothing.isCustom) {
                "MY PERSONAL COLLECTION"
            } else {
                "WEARLY COLLECTION"
            }

        v<TextView>(R.id.tv_details).text =
            "Категория: ${clothing.category}\n" +
                    "Цвет: ${clothing.color}\n" +
                    "Сезон: ${clothing.season}"

        val wardrobeButton =
            v<MaterialButton>(R.id.btn_wardrobe)

        val favoriteButton =
            v<MaterialButton>(R.id.btn_favorite)

        val buyButton =
            v<MaterialButton>(R.id.btn_buy)

        val buyNote =
            v<TextView>(R.id.tv_buy_note)

        fun color(id: Int): Int {
            return ContextCompat.getColor(
                requireContext(),
                id
            )
        }

        fun refreshButtons() {

            val inWardrobe =
                db.isInWardrobe(
                    userId,
                    clothingId
                )

            wardrobeButton.text = when {

                clothing.isCustom ->
                    "Удалить свою вещь"

                inWardrobe ->
                    "Удалить из гардероба"

                else ->
                    "Добавить в гардероб"
            }

            val removing =
                inWardrobe || clothing.isCustom

            val background =
                if (removing) {
                    color(R.color.wearly_danger_bg)
                } else {
                    color(R.color.wearly_cocoa_primary)
                }

            val textColor =
                if (removing) {
                    color(R.color.wearly_danger_text)
                } else {
                    color(R.color.wearly_card)
                }

            wardrobeButton.backgroundTintList =
                ColorStateList.valueOf(background)

            wardrobeButton.setTextColor(
                textColor
            )

            wardrobeButton.iconTint =
                ColorStateList.valueOf(textColor)

            val favorite = db.isFavorite(
                userId,
                clothingId
            )

            favoriteButton.text =
                if (favorite) {
                    "Убрать из избранного"
                } else {
                    "Добавить в избранное"
                }

            favoriteButton.setIconResource(
                if (favorite) {
                    R.drawable.wearly_ic_heart_filled
                } else {
                    R.drawable.wearly_ic_heart
                }
            )

            favoriteButton.iconTint = null
        }

        wardrobeButton.setOnClickListener {

            if (clothing.isCustom) {

                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.WearlyChoiceDialog)

                    .setTitle("Удаление своей вещи")

                    .setMessage(
                        "Вещь и её фотография будут " +
                                "удалены из аккаунта. Продолжить?"
                    )

                    .setNegativeButton(
                        "Отмена",
                        null
                    )

                    .setPositiveButton("Удалить") { _, _ ->

                        val database = db
                        val currentUser = userId

                        favoriteButton.isEnabled = false

                        authJob(
                            button = wardrobeButton,
                            task = {

                                database.deleteCustomClothing(
                                    currentUser,
                                    clothingId
                                )
                            }
                        ) { result ->

                            favoriteButton.isEnabled = true

                            result.onSuccess { deleted ->

                                if (deleted) {

                                    message("Вещь удалена")

                                    app.showRoot(
                                        WardrobeFragment()
                                    )

                                } else {

                                    message(
                                        "Сначала удалите вещь " +
                                                "из сохранённых образов " +
                                                "или обновите гардероб"
                                    )
                                }
                            }

                            result.onFailure {

                                message(
                                    "Не удалось удалить вещь. " +
                                            "Проверьте интернет"
                                )
                            }
                        }
                    }
                    .show()

            } else if (
                db.isInWardrobe(
                    userId,
                    clothingId
                )
            ) {

                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.WearlyChoiceDialog)

                    .setTitle("Удаление вещи")

                    .setMessage(
                        "Удалить вещь из гардероба?"
                    )

                    .setNegativeButton(
                        "Отмена",
                        null
                    )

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
                                "Сначала удалите вещь " +
                                        "из сохранённых образов"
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

                message(
                    "Вещь добавлена в гардероб"
                )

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

        if (!clothing.isCustom) {

            buyButton.visibility = View.VISIBLE
            buyNote.visibility = View.VISIBLE

            val directLink =
                ClothingLinks.getDirectLink(
                    clothingId
                )

            buyButton.text =
                if (directLink != null) {
                    "Где купить ↗"
                } else {
                    "Найти похожую вещь ↗"
                }

            buyButton.setOnClickListener {

                val uri = directLink
                    ?: ClothingLinks.getSearchLink(
                        clothing
                    )

                runCatching {

                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            uri
                        )
                    )

                }.onFailure {

                    message(
                        "Не удалось открыть ссылку"
                    )
                }
            }
        }

        click(R.id.btn_back) {

            if (wardrobeButton.isEnabled) {

                parentFragmentManager.popBackStack()
            }
        }

        refreshButtons()
    }
}