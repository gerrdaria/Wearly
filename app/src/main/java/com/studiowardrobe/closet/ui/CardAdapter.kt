package com.studiowardrobe.closet.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.data.Clothing
import com.studiowardrobe.closet.data.Outfit
import com.studiowardrobe.closet.util.ClothingArt

// Универсальная модель карточки
data class CardData(
    val title: String,
    val subtitle: String,
    val images: List<Clothing> = emptyList(),
    val action: () -> Unit = {}
)

class CardAdapter :
    RecyclerView.Adapter<CardAdapter.CardHolder>() {

    private var items = emptyList<CardData>()

    class CardHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val title: TextView =
            view.findViewById(R.id.card_title)

        val subtitle: TextView =
            view.findViewById(R.id.card_subtitle)

        val imageRow: View =
            view.findViewById(R.id.card_images)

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

        val view = LayoutInflater.from(
            parent.context
        ).inflate(
            R.layout.item_card,
            parent,
            false
        )

        return CardHolder(view)
    }

    override fun getItemCount(): Int {
        return items.size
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

        holder.itemView.setOnClickListener {
            item.action()
        }
    }
}

// Преобразование одежды в карточку
fun clothingCard(
    clothing: Clothing,
    action: () -> Unit
): CardData {

    return CardData(
        title = clothing.name,
        subtitle = "${clothing.category} • ${clothing.color}",
        images = listOf(clothing),
        action = action
    )
}

// Преобразование образа в карточку
fun outfitCard(
    outfit: Outfit,
    action: () -> Unit
): CardData {

    return CardData(
        title = if (outfit.isFavorite) {
            "♥ ${outfit.name}"
        } else {
            outfit.name
        },
        subtitle = "Количество вещей: ${outfit.clothes.size}",
        images = outfit.clothes.take(4),
        action = action
    )
}