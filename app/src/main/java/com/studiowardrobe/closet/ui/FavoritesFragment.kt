package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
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

        fun render() {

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
                "В этом разделе пока ничего нет"
            )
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

            if (parentFragmentManager.backStackEntryCount > 0) {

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