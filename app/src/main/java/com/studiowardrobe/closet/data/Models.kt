package com.studiowardrobe.closet.data

data class User(
    val id: Long,
    val name: String,
    val email: String
)

data class Clothing(
    val id: Long,
    val name: String,
    val category: String,
    val color: String,
    val season: String,
    val colorHex: String,
    val photoBytes: ByteArray? = null,
    val isCustom: Boolean = false
)

data class Outfit(
    val id: Long,
    val name: String,
    val isFavorite: Boolean,
    val clothes: List<Clothing>
)

data class OutfitPlan(
    val date: String,
    val outfitId: Long,
    val outfitName: String
)