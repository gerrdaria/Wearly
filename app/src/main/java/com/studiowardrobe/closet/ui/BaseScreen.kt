package com.studiowardrobe.closet.ui

import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.studiowardrobe.closet.MainActivity
import com.studiowardrobe.closet.R

abstract class BaseScreen(layoutId: Int) :
    Fragment(layoutId) {

    protected val app: MainActivity
        get() = requireActivity() as MainActivity

    protected val db
        get() = app.db

    protected val userId
        get() = app.session.userId

    // Получение элемента из XML по его ID
    protected fun <T : View> v(id: Int): T {

        return requireNotNull(
            requireView().findViewById<T>(id)
        )
    }

    // Обработка нажатия кнопки
    protected fun click(
        id: Int,
        action: () -> Unit
    ) {

        v<View>(id).setOnClickListener {
            action()
        }
    }

    // Короткое сообщение пользователю
    protected fun message(text: String) {

        Toast.makeText(
            requireContext(),
            text,
            Toast.LENGTH_SHORT
        ).show()
    }

    protected fun open(fragment: Fragment) {
        app.open(fragment)
    }

    // Подготовка списка карточек
    protected fun initCards(
        columns: Int = 2
    ): CardAdapter {

        val adapter = CardAdapter()

        v<RecyclerView>(R.id.rv_cards).apply {

            layoutManager = GridLayoutManager(
                requireContext(),
                columns
            )

            this.adapter = adapter
        }

        return adapter
    }

    // Отображение карточек или сообщения о пустом списке
    protected fun display(
        adapter: CardAdapter,
        cards: List<CardData>,
        emptyMessage: String
    ) {

        adapter.submit(cards)

        v<TextView>(R.id.tv_empty).apply {

            text = emptyMessage

            visibility =
                if (cards.isEmpty()) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }
    }

    // Регистрация и хэширование выполняются
    // в отдельном потоке, чтобы не зависал интерфейс
    protected fun <T> authJob(
        button: Button,
        task: () -> T,
        callback: (Result<T>) -> Unit
    ) {

        val currentView = requireView()

        button.isEnabled = false

        Thread {

            val result = runCatching(task)

            Handler(Looper.getMainLooper()).post {

                // Проверяем, что экран ещё существует
                if (isAdded && view === currentView) {

                    button.isEnabled = true

                    callback(result)
                }
            }

        }.start()
    }
}