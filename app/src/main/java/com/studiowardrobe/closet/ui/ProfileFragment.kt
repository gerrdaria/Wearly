package com.studiowardrobe.closet.ui
import android.widget.Button
import com.studiowardrobe.closet.data.CloudAccount
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.studiowardrobe.closet.R

class ProfileFragment :
    BaseScreen(R.layout.fragment_profile) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        fun render() {

            val user = db.getUser(userId) ?: return

            val wardrobe = db.getWardrobe(userId)

            val outfits = db.getOutfits(userId)

            val favorites = db.getFavorites(userId)

            val plans = db.getPlans(userId)

            v<TextView>(R.id.tv_profile_name).text =
                user.name

            v<TextView>(R.id.tv_profile_email).text =
                user.email

            val categories = wardrobe
                .groupingBy { it.category }
                .eachCount()

            val statistics = buildString {

                appendLine("Всего вещей: ${wardrobe.size}")
                appendLine("Создано образов: ${outfits.size}")
                appendLine("Избранных вещей: ${favorites.size}")

                appendLine(
                    "Избранных образов: " +
                            outfits.count { it.isFavorite }
                )

                appendLine(
                    "Записей календаря: ${plans.size}"
                )

                appendLine()
                appendLine("Одежда по категориям:")

                if (categories.isEmpty()) {

                    appendLine("Гардероб пока пуст")

                } else {

                    categories.forEach { (category, count) ->

                        appendLine("$category: $count")
                    }
                }
            }

            v<TextView>(R.id.tv_statistics).text =
                statistics
        }

        click(R.id.btn_edit_name) {

            val input = EditText(requireContext())

            input.setSingleLine(true)

            input.setText(
                db.getUser(userId)?.name ?: ""
            )

            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.WearlyChoiceDialog)
                .setTitle("Изменение имени")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить") { _, _ ->

                    val name = input.text
                        .toString().trim()

                    if (name.length !in 2..60) {

                        message("Введите корректное имя")

                    } else {

                        val cloud = CloudAccount(db)
                        val currentUserId = userId

                        authJob(
                            button = v<Button>(R.id.btn_edit_name),
                            task = {
                                cloud.changeName(currentUserId, name)
                            }
                        ) { result ->

                            result.onSuccess {

                                render()

                                message("Имя изменено")
                            }

                            result.onFailure { error ->

                                message(
                                    CloudAccount.errorMessage(error)
                                )
                            }
                        }
                    }
                }
                .show()
        }

        click(R.id.btn_favorites) {
            open(FavoritesFragment())
        }

        click(R.id.btn_about) {
            open(AboutFragment())
        }

        click(R.id.btn_logout) {

            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.WearlyChoiceDialog)
                .setTitle("Выход из аккаунта")
                .setMessage("Вы действительно хотите выйти?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Выйти") { _, _ ->

                    app.signOut()
                }
                .show()
        }

        render()
    }
}