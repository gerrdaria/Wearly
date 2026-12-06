package com.studiowardrobe.closet.data

import android.content.Context
import android.widget.Toast
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.TimeUnit

class CloudWardrobe private constructor(
    private val context: Context
) {

    companion object {

        const val MAX_CUSTOM_ITEMS = 20
        const val MAX_PHOTO_BYTES = 102400

        @Volatile
        private var instance: CloudWardrobe? = null

        fun getInstance(context: Context): CloudWardrobe {
            return instance ?: synchronized(this) {
                instance ?: CloudWardrobe(
                    context.applicationContext
                ).also {
                    instance = it
                }
            }
        }
    }

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private data class StoredOutfit(
        val id: Long,
        val name: String,
        val isFavorite: Boolean,
        val clothingIds: List<Long>
    )

    private data class StoredPlan(
        val date: String,
        val outfitId: Long
    )

    private data class State(
        val uid: String,
        val user: User,
        val wardrobe: List<Long>,
        val favorites: List<Long>,
        val outfits: List<StoredOutfit>,
        val plans: List<StoredPlan>,
        val custom: Map<String, Clothing>
    )

    @Volatile
    private var active: State? = null

    private fun reference(uid: String) =
        firestore.collection("users")
            .document(uid)
            .collection("wardrobe_state")
            .document("main")

    private fun customReference(uid: String) =
        firestore.collection("users")
            .document(uid)
            .collection("custom_clothing")

    private fun localId(uid: String): Long {
        return uid.fold(0L) { result, char ->
            result * 31L + char.code.toLong()
        } and Long.MAX_VALUE
    }

    private fun current(userId: Long): State? {
        return active?.takeIf {
            it.user.id == userId &&
                    it.uid == auth.currentUser?.uid
        }
    }

    private fun requireState(userId: Long): State {
        return requireNotNull(current(userId)) {
            "Необходимо войти в аккаунт"
        }
    }

    fun readyUserId(uid: String?): Long? {
        return active?.takeIf {
            it.uid == uid &&
                    uid == auth.currentUser?.uid
        }?.user?.id
    }

    @Synchronized
    fun clear() {
        active = null
    }

    private fun rawIds(value: Any?): List<Long> {
        return (value as? List<*>)
            .orEmpty()
            .mapNotNull {
                (it as? Number)?.toLong()
            }
            .distinct()
    }

    private fun parseIds(
        value: Any?,
        knownIds: Set<Long>
    ): List<Long> {
        return rawIds(value).filter {
            it in knownIds
        }
    }

    private fun parseOutfits(
        value: Any?,
        knownIds: Set<Long>
    ): List<StoredOutfit> {

        return (value as? List<*>)
            .orEmpty()
            .mapNotNull { item ->

                val map = item as? Map<*, *>
                    ?: return@mapNotNull null

                val id = (map["id"] as? Number)
                    ?.toLong()
                    ?: return@mapNotNull null

                val name = map["name"] as? String
                    ?: return@mapNotNull null

                StoredOutfit(
                    id = id,
                    name = name,
                    isFavorite =
                        map["isFavorite"] as? Boolean
                            ?: false,
                    clothingIds = parseIds(
                        map["clothingIds"],
                        knownIds
                    )
                )
            }
            .distinctBy { it.id }
    }

    private fun parsePlans(
        value: Any?
    ): List<StoredPlan> {

        return (value as? List<*>)
            .orEmpty()
            .mapNotNull { item ->

                val map = item as? Map<*, *>
                    ?: return@mapNotNull null

                val date = map["date"] as? String
                    ?: return@mapNotNull null

                val outfitId =
                    (map["outfitId"] as? Number)
                        ?.toLong()
                        ?: return@mapNotNull null

                if (
                    runCatching {
                        LocalDate.parse(date)
                    }.isFailure
                ) {
                    return@mapNotNull null
                }

                StoredPlan(date, outfitId)
            }
            .distinctBy { it.date }
    }

    @Synchronized
    fun saveFirebaseUser(
        uid: String,
        name: String,
        email: String
    ): Long {

        require(auth.currentUser?.uid == uid)

        val snapshot = Tasks.await(
            reference(uid).get(Source.DEFAULT),
            30,
            TimeUnit.SECONDS
        )

        if (
            snapshot.metadata.isFromCache &&
            !snapshot.exists()
        ) {
            error("Не удалось загрузить данные аккаунта")
        }

        val customSnapshot = Tasks.await(
            customReference(uid).get(Source.DEFAULT),
            30,
            TimeUnit.SECONDS
        )

        val custom = customSnapshot.documents
            .mapNotNull { document ->

                val id = document.getLong("id")
                    ?: return@mapNotNull null

                val photo = document.getBlob("photo")
                    ?.toBytes()
                    ?: return@mapNotNull null

                if (
                    id <= 30L ||
                    photo.isEmpty() ||
                    photo.size > MAX_PHOTO_BYTES
                ) {
                    return@mapNotNull null
                }

                val clothing = Clothing(
                    id = id,
                    name = document.getString("name")
                        ?: "Моя вещь",
                    category = document.getString("category")
                        ?: "Верх",
                    color = document.getString("color")
                        ?: "Белый",
                    season = document.getString("season")
                        ?: "Всесезонный",
                    colorHex = document.getString("colorHex")
                        ?.takeIf {
                            it.matches(
                                Regex("^#[0-9A-Fa-f]{6}$")
                            )
                        } ?: "#D7C1A5",
                    photoBytes = photo,
                    isCustom = true
                )

                document.id to clothing
            }
            .toMap()

        val knownIds = (
                CatalogSeed.items.map { it.id } +
                        custom.values.map { it.id }
                ).toSet()

        val referencedIds =
            rawIds(snapshot.get("wardrobe")) +
                    rawIds(snapshot.get("favorites")) +
                    (snapshot.get("outfits") as? List<*>)
                        .orEmpty()
                        .flatMap {
                            rawIds(
                                (it as? Map<*, *>)
                                    ?.get("clothingIds")
                            )
                        }

        if (
            customSnapshot.metadata.isFromCache &&
            referencedIds.any { it !in knownIds }
        ) {
            error("Не удалось загрузить собственную одежду")
        }

        require(auth.currentUser?.uid == uid)

        val id = localId(uid)

        active = State(
            uid = uid,
            user = User(
                id,
                name.trim(),
                email.trim()
            ),
            wardrobe = (
                    parseIds(
                        snapshot.get("wardrobe"),
                        knownIds
                    ) + custom.values.map { it.id }
                    ).distinct(),
            favorites = parseIds(
                snapshot.get("favorites"),
                knownIds
            ),
            outfits = parseOutfits(
                snapshot.get("outfits"),
                knownIds
            ),
            plans = parsePlans(
                snapshot.get("plans")
            ),
            custom = custom
        )

        return id
    }

    fun getFirebaseUid(userId: Long): String? {
        return current(userId)?.uid
    }

    fun getUser(userId: Long): User? {
        return current(userId)?.user
    }

    @Synchronized
    fun updateName(
        userId: Long,
        name: String
    ) {
        val state = requireState(userId)

        active = state.copy(
            user = state.user.copy(
                name = name.trim()
            )
        )
    }

    private fun outfitData(
        outfits: List<StoredOutfit>
    ): List<Map<String, Any>> {
        return outfits.map {
            mapOf(
                "id" to it.id,
                "name" to it.name,
                "isFavorite" to it.isFavorite,
                "clothingIds" to it.clothingIds
            )
        }
    }

    private fun planData(
        plans: List<StoredPlan>
    ): List<Map<String, Any>> {
        return plans.map {
            mapOf(
                "date" to it.date,
                "outfitId" to it.outfitId
            )
        }
    }

    private fun commit(
        next: State,
        fields: Map<String, Any>
    ) {

        require(
            auth.currentUser?.uid == next.uid
        )

        val previous = active

        val task = reference(next.uid).set(
            fields,
            SetOptions.merge()
        )

        active = next

        task.addOnFailureListener {

            synchronized(this) {
                if (
                    active === next &&
                    auth.currentUser?.uid == next.uid
                ) {
                    active = previous
                }
            }

            if (auth.currentUser?.uid == next.uid) {
                Toast.makeText(
                    context,
                    "Ошибка синхронизации. " +
                            "Войдите в аккаунт повторно",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun getCatalog(): List<Clothing> {
        return CatalogSeed.items
    }

    fun getClothing(id: Long): Clothing? {

        val catalogItem =
            CatalogSeed.items.firstOrNull {
                it.id == id
            }

        if (catalogItem != null) {
            return catalogItem
        }

        val state = active?.takeIf {
            it.uid == auth.currentUser?.uid
        }

        return state?.custom?.values
            ?.firstOrNull {
                it.id == id
            }
    }

    fun getCustomCount(userId: Long): Int {
        return current(userId)?.custom?.size ?: 0
    }

    fun addCustomClothing(
        userId: Long,
        name: String,
        category: String,
        color: String,
        season: String,
        colorHex: String,
        photo: ByteArray
    ): Long {

        val state = requireState(userId)

        require(name.trim().length in 2..60) {
            "Введите название от 2 до 60 символов"
        }

        require(photo.size in 1..MAX_PHOTO_BYTES) {
            "Фотография слишком большая"
        }

        require(state.custom.size < MAX_CUSTOM_ITEMS) {
            "Достигнут лимит собственных вещей"
        }

        require(
            colorHex.matches(
                Regex("^#[0-9A-Fa-f]{6}$")
            )
        )

        var id: Long

        do {
            id = UUID.randomUUID()
                .mostSignificantBits and Long.MAX_VALUE

        } while (
            id <= 30L ||
            getClothing(id) != null
        )

        val clothing = Clothing(
            id = id,
            name = name.trim(),
            category = category,
            color = color,
            season = season,
            colorHex = colorHex,
            photoBytes = photo,
            isCustom = true
        )

        val data = mapOf(
            "id" to id,
            "name" to clothing.name,
            "category" to category,
            "color" to color,
            "season" to season,
            "colorHex" to colorHex,
            "photo" to Blob.fromBytes(photo)
        )

        val slot = Tasks.await(
            firestore.runTransaction { transaction ->

                require(
                    auth.currentUser?.uid == state.uid
                )

                var available: String? = null

                for (number in 1..MAX_CUSTOM_ITEMS) {

                    val candidate = number.toString()

                    val document = customReference(
                        state.uid
                    ).document(candidate)

                    if (!transaction.get(document).exists()) {
                        available = candidate
                        break
                    }
                }

                val selected = requireNotNull(available) {
                    "Достигнут лимит собственных вещей"
                }

                transaction.set(
                    customReference(state.uid)
                        .document(selected),
                    data
                )

                transaction.set(
                    reference(state.uid),
                    mapOf(
                        "wardrobe" to
                                FieldValue.arrayUnion(id)
                    ),
                    SetOptions.merge()
                )

                selected
            },
            30,
            TimeUnit.SECONDS
        )

        synchronized(this) {

            val latest = current(userId)

            if (latest != null &&
                latest.uid == state.uid
            ) {

                active = latest.copy(
                    custom = latest.custom +
                            (slot to clothing),
                    wardrobe = (
                            listOf(id) + latest.wardrobe
                            ).distinct()
                )
            }
        }

        return id
    }

    fun deleteCustomClothing(
        userId: Long,
        clothingId: Long
    ): Boolean {

        val state = requireState(userId)

        val entry = state.custom.entries
            .firstOrNull {
                it.value.id == clothingId
            } ?: return false

        if (
            state.outfits.any {
                clothingId in it.clothingIds
            }
        ) {
            return false
        }

        val document = customReference(state.uid)
            .document(entry.key)

        val deleted = Tasks.await(
            firestore.runTransaction { transaction ->

                require(
                    auth.currentUser?.uid == state.uid
                )

                val item = transaction.get(document)

                val wardrobeState =
                    transaction.get(reference(state.uid))

                if (item.getLong("id") != clothingId) {

                    false

                } else {

                    val outfits = wardrobeState
                        .get("outfits") as? List<*>

                    val used = outfits.orEmpty().any {
                        val map = it as? Map<*, *>

                        clothingId in rawIds(
                            map?.get("clothingIds")
                        )
                    }

                    if (used) {

                        false

                    } else {

                        transaction.delete(document)

                        transaction.set(
                            reference(state.uid),
                            mapOf(
                                "wardrobe" to
                                        FieldValue.arrayRemove(
                                            clothingId
                                        ),
                                "favorites" to
                                        FieldValue.arrayRemove(
                                            clothingId
                                        )
                            ),
                            SetOptions.merge()
                        )

                        true
                    }
                }
            },
            30,
            TimeUnit.SECONDS
        )

        if (deleted) {

            synchronized(this) {

                val latest = current(userId)

                if (
                    latest != null &&
                    latest.uid == state.uid
                ) {

                    active = latest.copy(
                        custom = latest.custom - entry.key,
                        wardrobe = latest.wardrobe.filter {
                            it != clothingId
                        },
                        favorites = latest.favorites.filter {
                            it != clothingId
                        }
                    )
                }
            }
        }

        return deleted
    }

    fun getWardrobe(
        userId: Long
    ): List<Clothing> {

        return current(userId)?.wardrobe
            .orEmpty()
            .mapNotNull {
                getClothing(it)
            }
    }

    fun isInWardrobe(
        userId: Long,
        clothingId: Long
    ): Boolean {

        return clothingId in
                current(userId)?.wardrobe.orEmpty()
    }

    @Synchronized
    fun addToWardrobe(
        userId: Long,
        clothingId: Long
    ) {

        val state = requireState(userId)

        require(getClothing(clothingId) != null)

        if (clothingId in state.wardrobe) {
            return
        }

        val updated =
            listOf(clothingId) + state.wardrobe

        commit(
            state.copy(wardrobe = updated),
            mapOf("wardrobe" to updated)
        )
    }

    @Synchronized
    fun removeFromWardrobe(
        userId: Long,
        clothingId: Long
    ): Boolean {

        val state = requireState(userId)

        if (
            state.custom.values.any {
                it.id == clothingId
            }
        ) {
            return false
        }

        if (
            state.outfits.any {
                clothingId in it.clothingIds
            }
        ) {
            return false
        }

        val updated = state.wardrobe.filter {
            it != clothingId
        }

        commit(
            state.copy(wardrobe = updated),
            mapOf("wardrobe" to updated)
        )

        return true
    }

    fun getFavorites(
        userId: Long
    ): List<Clothing> {

        return current(userId)?.favorites
            .orEmpty()
            .sorted()
            .mapNotNull {
                getClothing(it)
            }
    }

    fun isFavorite(
        userId: Long,
        clothingId: Long
    ): Boolean {

        return clothingId in
                current(userId)?.favorites.orEmpty()
    }

    @Synchronized
    fun toggleFavorite(
        userId: Long,
        clothingId: Long
    ) {

        val state = requireState(userId)

        require(getClothing(clothingId) != null)

        val updated =
            if (clothingId in state.favorites) {
                state.favorites.filter {
                    it != clothingId
                }
            } else {
                state.favorites + clothingId
            }

        commit(
            state.copy(favorites = updated),
            mapOf("favorites" to updated)
        )
    }

    private fun toOutfit(
        outfit: StoredOutfit
    ): Outfit {

        return Outfit(
            id = outfit.id,
            name = outfit.name,
            isFavorite = outfit.isFavorite,
            clothes = outfit.clothingIds
                .sorted()
                .mapNotNull {
                    getClothing(it)
                }
        )
    }

    fun getOutfits(
        userId: Long
    ): List<Outfit> {

        return current(userId)?.outfits
            .orEmpty()
            .map {
                toOutfit(it)
            }
    }

    fun getOutfit(
        userId: Long,
        outfitId: Long
    ): Outfit? {

        return current(userId)?.outfits
            ?.firstOrNull {
                it.id == outfitId
            }
            ?.let {
                toOutfit(it)
            }
    }

    @Synchronized
    fun saveOutfit(
        userId: Long,
        outfitId: Long?,
        name: String,
        clothingIds: List<Long>
    ): Long {

        val state = requireState(userId)

        val selectedIds = clothingIds.distinct()

        require(name.isNotBlank()) {
            "Введите название образа"
        }

        require(selectedIds.size >= 2) {
            "Выберите минимум две вещи"
        }

        require(
            selectedIds.all {
                it in state.wardrobe &&
                        getClothing(it) != null
            }
        ) {
            "Выбранная одежда отсутствует в гардеробе"
        }

        val id: Long
        val updated: List<StoredOutfit>

        if (outfitId == null) {

            var generatedId: Long

            do {
                generatedId = UUID.randomUUID()
                    .mostSignificantBits and Long.MAX_VALUE
            } while (
                generatedId == 0L ||
                state.outfits.any {
                    it.id == generatedId
                }
            )

            id = generatedId

            updated = listOf(
                StoredOutfit(
                    id,
                    name.trim(),
                    false,
                    selectedIds
                )
            ) + state.outfits

        } else {

            require(
                state.outfits.any {
                    it.id == outfitId
                }
            ) {
                "Образ не найден"
            }

            id = outfitId

            updated = state.outfits.map {

                if (it.id == outfitId) {
                    it.copy(
                        name = name.trim(),
                        clothingIds = selectedIds
                    )
                } else {
                    it
                }
            }
        }

        commit(
            state.copy(outfits = updated),
            mapOf(
                "outfits" to outfitData(updated)
            )
        )

        return id
    }

    @Synchronized
    fun deleteOutfit(
        userId: Long,
        outfitId: Long
    ) {

        val state = requireState(userId)

        val outfits = state.outfits.filter {
            it.id != outfitId
        }

        val plans = state.plans.filter {
            it.outfitId != outfitId
        }

        commit(
            state.copy(
                outfits = outfits,
                plans = plans
            ),
            mapOf(
                "outfits" to outfitData(outfits),
                "plans" to planData(plans)
            )
        )
    }

    @Synchronized
    fun toggleOutfitFavorite(
        userId: Long,
        outfitId: Long
    ) {

        val state = requireState(userId)

        val updated = state.outfits.map {
            if (it.id == outfitId) {
                it.copy(
                    isFavorite = !it.isFavorite
                )
            } else {
                it
            }
        }

        commit(
            state.copy(outfits = updated),
            mapOf(
                "outfits" to outfitData(updated)
            )
        )
    }

    fun getPlans(
        userId: Long
    ): List<OutfitPlan> {

        val state = current(userId)
            ?: return emptyList()

        return state.plans
            .sortedBy { it.date }
            .mapNotNull { plan ->

                val outfit = state.outfits
                    .firstOrNull {
                        it.id == plan.outfitId
                    }

                outfit?.let {
                    OutfitPlan(
                        date = plan.date,
                        outfitId = it.id,
                        outfitName = it.name
                    )
                }
            }
    }

    @Synchronized
    fun assignPlan(
        userId: Long,
        date: String,
        outfitId: Long
    ) {

        val state = requireState(userId)

        require(
            state.outfits.any {
                it.id == outfitId
            }
        ) {
            "Образ не найден"
        }

        LocalDate.parse(date)

        val updated = state.plans.filter {
            it.date != date
        } + StoredPlan(date, outfitId)

        commit(
            state.copy(plans = updated),
            mapOf(
                "plans" to planData(updated)
            )
        )
    }

    @Synchronized
    fun deletePlan(
        userId: Long,
        date: String
    ) {

        val state = requireState(userId)

        val updated = state.plans.filter {
            it.date != date
        }

        commit(
            state.copy(plans = updated),
            mapOf(
                "plans" to planData(updated)
            )
        )
    }
}