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

    protected fun <T : View> v(id: Int): T {
        return requireNotNull(
            requireView().findViewById<T>(id)
        )
    }

    protected fun click(
        id: Int,
        action: () -> Unit
    ) {
        v<View>(id).setOnClickListener {
            action()
        }
    }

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

    protected fun initCards(
        columns: Int = 2
    ): CardAdapter {

        val currentUserId = userId
        val database = db

        val adapter = CardAdapter(

            isFavorite = { clothingId ->
                database.isFavorite(
                    currentUserId,
                    clothingId
                )
            },

            toggleFavorite = { clothingId ->
                database.toggleFavorite(
                    currentUserId,
                    clothingId
                )
            },

            isOutfitFavorite = { outfitId ->
                database.getOutfit(
                    currentUserId,
                    outfitId
                )?.isFavorite == true
            },

            toggleOutfitFavorite = { outfitId ->
                database.toggleOutfitFavorite(
                    currentUserId,
                    outfitId
                )
            }
        )

        v<RecyclerView>(R.id.rv_cards).apply {

            layoutManager = GridLayoutManager(
                requireContext(),
                columns
            )

            this.adapter = adapter
        }

        return adapter
    }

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

                if (isAdded && view === currentView) {

                    button.isEnabled = true

                    callback(result)
                }
            }

        }.start()
    }
}