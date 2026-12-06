package com.studiowardrobe.closet.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.data.Clothing
import com.studiowardrobe.closet.data.Outfit
import com.studiowardrobe.closet.util.ClothingArt

data class CardData(
    val title: String,
    val subtitle: String,
    val images: List<Clothing> = emptyList(),
    val clothingId: Long? = null,
    val outfitId: Long? = null,
    val action: () -> Unit = {}
)

class CardAdapter(
    private val isFavorite: (Long) -> Boolean = { false },
    private val toggleFavorite: ((Long) -> Unit)? = null,
    private val isOutfitFavorite: (Long) -> Boolean = { false },
    private val toggleOutfitFavorite: ((Long) -> Unit)? = null
) : RecyclerView.Adapter<CardAdapter.CardHolder>() {

    private var items = emptyList<CardData>()

    var onFavoriteChanged: (() -> Unit)? = null

    class CardHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val title: TextView =
            view.findViewById(R.id.card_title)

        val subtitle: TextView =
            view.findViewById(R.id.card_subtitle)

        val imageRow: View =
            view.findViewById(R.id.card_images)

        val bottomRow: View =
            view.findViewById(R.id.card_bottom_row)

        val favorite: ImageButton =
            view.findViewById(R.id.card_favorite)

        val images = listOf<ImageView>(
            view.findViewById(R.id.card_image_1),
            view.findViewById(R.id.card_image_2),
            view.findViewById(R.id.card_image_3),
            view.findViewById(R.id.card_image_4)
        )
    }

    fun submit(newItems: List<CardData>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CardHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_card, parent, false)

        return CardHolder(view)
    }

    override fun getItemCount(): Int {
        return items.size
    }

    private fun updateFavorite(
        holder: CardHolder,
        item: CardData
    ) {
        val favorite = when {

            item.clothingId != null ->
                isFavorite(item.clothingId)

            item.outfitId != null ->
                isOutfitFavorite(item.outfitId)

            else -> false
        }

        holder.favorite.setImageResource(
            if (favorite) {
                R.drawable.wearly_ic_heart_filled
            } else {
                R.drawable.wearly_ic_heart
            }
        )

        holder.favorite.imageTintList = null

        holder.favorite.contentDescription =
            if (favorite) {
                "Удалить из избранного"
            } else {
                "Добавить в избранное"
            }
    }

    override fun onBindViewHolder(
        holder: CardHolder,
        position: Int
    ) {
        val item = items[position]

        holder.title.text = item.title
        holder.subtitle.text = item.subtitle

        holder.imageRow.visibility =
            if (item.images.isEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }

        holder.bottomRow.visibility =
            if (item.images.size > 2) {
                View.VISIBLE
            } else {
                View.GONE
            }

        holder.images.forEachIndexed { index, image ->

            val clothing = item.images.getOrNull(index)

            if (clothing == null) {
                image.setImageDrawable(null)
                image.visibility = View.GONE
            } else {
                image.visibility = View.VISIBLE
                ClothingArt.show(image, clothing)
            }
        }

        holder.favorite.setOnClickListener(null)

        val canFavorite =
            (item.clothingId != null && toggleFavorite != null) ||
                    (item.outfitId != null && toggleOutfitFavorite != null)

        if (canFavorite) {

            holder.favorite.visibility = View.VISIBLE

            updateFavorite(holder, item)

            holder.favorite.setOnClickListener {

                if (
                    holder.bindingAdapterPosition !=
                    RecyclerView.NO_POSITION
                ) {

                    when {

                        item.clothingId != null ->
                            toggleFavorite?.invoke(
                                item.clothingId
                            )

                        item.outfitId != null ->
                            toggleOutfitFavorite?.invoke(
                                item.outfitId
                            )
                    }

                    updateFavorite(holder, item)

                    onFavoriteChanged?.invoke()
                }
            }

        } else {
            holder.favorite.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            item.action()
        }
    }
}

fun clothingCard(
    clothing: Clothing,
    action: () -> Unit
): CardData {

    return CardData(
        title = clothing.name,
        subtitle = "${clothing.category} • ${clothing.color}",
        images = listOf(clothing),
        clothingId = clothing.id,
        action = action
    )
}

fun outfitCard(
    outfit: Outfit,
    action: () -> Unit
): CardData {

    return CardData(
        title = outfit.name,
        subtitle = "Количество вещей: ${outfit.clothes.size}",
        images = outfit.clothes.take(4),
        outfitId = outfit.id,
        action = action
    )
}