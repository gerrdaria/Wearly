package com.studiowardrobe.closet.data

// Зарегистрированный пользователь
data class User(
    val id: Long,
    val name: String,
    val email: String
)

// Один предмет одежды
data class Clothing(
    val id: Long,
    val name: String,
    val category: String,
    val color: String,
    val season: String,
    val colorHex: String
)

// Сохранённый образ
data class Outfit(
    val id: Long,
    val name: String,
    val isFavorite: Boolean,
    val clothes: List<Clothing>
)

// Образ, назначенный на определённую дату
data class OutfitPlan(
    val date: String,
    val outfitId: Long,
    val outfitName: String
)