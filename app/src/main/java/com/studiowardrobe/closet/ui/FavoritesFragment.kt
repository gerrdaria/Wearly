package com.studiowardrobe.closet.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.studiowardrobe.closet.R

class FavoritesFragment :
    BaseScreen(R.layout.fragment_favorites) {

    private var showOutfits = false

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        showOutfits = savedInstanceState
            ?.getBoolean("show_outfits")
            ?: showOutfits

        val adapter = initCards()

        fun updateTab(
            buttonId: Int,
            selected: Boolean
        ) {
            val button = v<MaterialButton>(buttonId)

            val background = ContextCompat.getColor(
                requireContext(),
                if (selected) {
                    R.color.wearly_cocoa_primary
                } else {
                    R.color.wearly_sand_soft
                }
            )

            val foreground = ContextCompat.getColor(
                requireContext(),
                if (selected) {
                    R.color.wearly_card
                } else {
                    R.color.wearly_cocoa_primary
                }
            )

            button.backgroundTintList =
                ColorStateList.valueOf(background)

            button.setTextColor(foreground)

            button.iconTint =
                ColorStateList.valueOf(foreground)
        }

        fun render() {

            updateTab(
                R.id.btn_favorite_clothes,
                !showOutfits
            )

            updateTab(
                R.id.btn_favorite_outfits,
                showOutfits
            )

            val cards = if (showOutfits) {

                db.getOutfits(userId)
                    .filter { it.isFavorite }
                    .map { outfit ->

                        outfitCard(outfit) {
                            open(
                                OutfitEditorFragment.newInstance(
                                    outfit.id
                                )
                            )
                        }
                    }

            } else {

                db.getFavorites(userId)
                    .map { clothing ->

                        clothingCard(clothing) {
                            open(
                                ClothingDetailFragment.newInstance(
                                    clothing.id
                                )
                            )
                        }
                    }
            }

            display(
                adapter,
                cards,
                if (showOutfits) {
                    "У тебя пока нет избранных образов"
                } else {
                    "У тебя пока нет избранных вещей"
                }
            )
        }

        adapter.onFavoriteChanged = {
            render()
        }

        click(R.id.btn_favorite_clothes) {
            showOutfits = false
            render()
        }

        click(R.id.btn_favorite_outfits) {
            showOutfits = true
            render()
        }

        click(R.id.btn_back) {

            if (
                parentFragmentManager.backStackEntryCount > 0
            ) {
                parentFragmentManager.popBackStack()
            } else {
                app.showRoot(HomeFragment())
            }
        }

        render()
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {
        super.onSaveInstanceState(outState)

        outState.putBoolean(
            "show_outfits",
            showOutfits
        )
    }
}