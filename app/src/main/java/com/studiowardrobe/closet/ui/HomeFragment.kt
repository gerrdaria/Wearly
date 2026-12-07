package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.studiowardrobe.closet.R
import java.time.LocalDate

class HomeFragment :
    BaseScreen(R.layout.fragment_home) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val user = db.getUser(userId) ?: return

        val wardrobe = db.getWardrobe(userId)

        val outfits = db.getOutfits(userId)


        v<TextView>(R.id.tv_greeting).text =
            "Привет, ${user.name}!"


        v<TextView>(R.id.tv_home_stats).text =
            "Вещей: ${wardrobe.size}\n" +
                    "Образов: ${outfits.size}"

        val today = LocalDate.now().toString()

        val todayPlan = db.getPlans(userId)
            .firstOrNull { it.date == today }


        v<TextView>(R.id.tv_today).text =
            if (todayPlan != null) {

                "Образ на сегодня:\n${todayPlan.outfitName}"

            } else {

                "На сегодня образ ещё не запланирован"
            }

        val adapter = initCards()


        val cards = wardrobe.take(4).map { clothing ->

            clothingCard(clothing) {

                open(
                    ClothingDetailFragment.newInstance(
                        clothing.id
                    )
                )
            }
        }

        display(
            adapter,
            cards,
            "Добавьте первые вещи из каталога"
        )


        click(R.id.btn_catalog) {
            open(CatalogFragment())
        }


        click(R.id.btn_create_outfit) {
            open(OutfitEditorFragment())
        }


        click(R.id.btn_today_calendar) {
            open(CalendarFragment())
        }


        click(R.id.btn_my_outfits) {
            open(OutfitsFragment())
        }
    }
}