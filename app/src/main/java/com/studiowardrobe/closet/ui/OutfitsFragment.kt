package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import com.studiowardrobe.closet.R

class OutfitsFragment :
    BaseScreen(R.layout.fragment_outfits) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val adapter = initCards()

        val outfits = db.getOutfits(userId)

        val cards = outfits.map { outfit ->

            outfitCard(outfit) {

                open(
                    OutfitEditorFragment.newInstance(
                        outfit.id
                    )
                )
            }
        }

        display(
            adapter,
            cards,
            "Вы ещё не создали ни одного образа"
        )

        click(R.id.btn_create_outfit) {
            open(OutfitEditorFragment())
        }

        click(R.id.btn_open_favorites) {
            open(FavoritesFragment())
        }
    }
}