package com.studiowardrobe.closet.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.studiowardrobe.closet.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CalendarFragment :
    BaseScreen(R.layout.fragment_calendar) {

    private var selectedDate = LocalDate.now()

    private val formatter =
        DateTimeFormatter.ofPattern("dd.MM.yyyy")

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        savedInstanceState
            ?.getString("selected_date")
            ?.let {
                selectedDate = LocalDate.parse(it)
            }

        val adapter = initCards(columns = 1)

        fun render() {

            v<Button>(R.id.btn_date).text =
                "Дата: ${selectedDate.format(formatter)}"

            val plans = db.getPlans(userId)

            val currentPlan = plans.firstOrNull {
                it.date == selectedDate.toString()
            }

            v<TextView>(R.id.tv_plan).text =
                if (currentPlan != null) {
                    "Запланировано: ${currentPlan.outfitName}"
                } else {
                    "На эту дату нет образа"
                }

            v<Button>(R.id.btn_clear_plan).isEnabled =
                currentPlan != null

            val cards = plans.map { plan ->

                val outfit = db.getOutfit(
                    userId,
                    plan.outfitId
                )

                CardData(
                    title = LocalDate.parse(
                        plan.date
                    ).format(formatter),

                    subtitle = plan.outfitName,

                    images = outfit?.clothes
                        ?.take(4)
                        ?: emptyList(),
                    outfitId = outfit?.id,
                    action = {

                        selectedDate =
                            LocalDate.parse(plan.date)

                        render()
                    }
                )
            }

            display(
                adapter,
                cards,
                "Запланированных образов пока нет"
            )
        }

        // Открытие календаря выбора даты
        click(R.id.btn_date) {

            DatePickerDialog(
                requireContext(),

                { _, year, month, day ->

                    selectedDate = LocalDate.of(
                        year,
                        month + 1,
                        day
                    )

                    render()
                },

                selectedDate.year,
                selectedDate.monthValue - 1,
                selectedDate.dayOfMonth

            ).show()
        }

        // Назначение образа на дату
        click(R.id.btn_assign_plan) {

            val outfits = db.getOutfits(userId)

            if (outfits.isEmpty()) {

                message("Сначала создайте образ")

                return@click
            }

            val names = outfits.map {
                it.name
            }.toTypedArray()

            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.WearlyChoiceDialog)
                .setTitle("Выберите образ")
                .setItems(names) { _, position ->

                    db.assignPlan(
                        userId,
                        selectedDate.toString(),
                        outfits[position].id
                    )

                    message("Образ запланирован")

                    render()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        click(R.id.btn_clear_plan) {

            db.deletePlan(
                userId,
                selectedDate.toString()
            )

            message("Запись удалена")

            render()
        }

        render()
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        super.onSaveInstanceState(outState)

        outState.putString(
            "selected_date",
            selectedDate.toString()
        )
    }
}