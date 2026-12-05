package com.studiowardrobe.closet.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.studiowardrobe.closet.util.PasswordUtils
import java.util.Locale

class WardrobeDb private constructor(context: Context) :
    SQLiteOpenHelper(
        context.applicationContext,
        "wearly.db",
        null,
        1
    ) {

    // Один экземпляр базы для всего приложения
    companion object {

        @Volatile
        private var instance: WardrobeDb? = null

        fun getInstance(context: Context): WardrobeDb {
            return instance ?: synchronized(this) {
                instance ?: WardrobeDb(context).also {
                    instance = it
                }
            }
        }
    }

    // Включаем поддержку внешних ключей
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    // Создание таблиц при первом запуске
    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password_hash TEXT NOT NULL,
                salt TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE catalog (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                color TEXT NOT NULL,
                season TEXT NOT NULL,
                color_hex TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE wardrobe (
                user_id INTEGER NOT NULL,
                clothing_id INTEGER NOT NULL,
                PRIMARY KEY (user_id, clothing_id),
                FOREIGN KEY (user_id)
                    REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (clothing_id)
                    REFERENCES catalog(id)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE favorites (
                user_id INTEGER NOT NULL,
                clothing_id INTEGER NOT NULL,
                PRIMARY KEY (user_id, clothing_id),
                FOREIGN KEY (user_id)
                    REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (clothing_id)
                    REFERENCES catalog(id)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE outfits (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (user_id)
                    REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE outfit_items (
                outfit_id INTEGER NOT NULL,
                clothing_id INTEGER NOT NULL,
                PRIMARY KEY (outfit_id, clothing_id),
                FOREIGN KEY (outfit_id)
                    REFERENCES outfits(id) ON DELETE CASCADE,
                FOREIGN KEY (clothing_id)
                    REFERENCES catalog(id)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE plans (
                user_id INTEGER NOT NULL,
                day TEXT NOT NULL,
                outfit_id INTEGER NOT NULL,
                PRIMARY KEY (user_id, day),
                FOREIGN KEY (user_id)
                    REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (outfit_id)
                    REFERENCES outfits(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        // Заполняем каталог готовыми вещами
        CatalogSeed.items.forEach { item ->

            db.insertOrThrow(
                "catalog",
                null,
                values(
                    "id" to item.id,
                    "name" to item.name,
                    "category" to item.category,
                    "color" to item.color,
                    "season" to item.season,
                    "color_hex" to item.colorHex
                )
            )
        }
    }

    // Для первой версии миграции ещё не требуются
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        throw IllegalStateException(
            "Необходима миграция базы данных"
        )
    }

    // Вспомогательное создание ContentValues
    private fun values(
        vararg entries: Pair<String, Any>
    ): ContentValues {

        return ContentValues().apply {

            entries.forEach { (key, value) ->

                when (value) {
                    is String -> put(key, value)
                    is Int -> put(key, value)
                    is Long -> put(key, value)

                    else -> error(
                        "Неподдерживаемый тип данных"
                    )
                }
            }
        }
    }

    // Универсальное чтение записей из SQLite
    private fun <T> read(
        sql: String,
        args: Array<String> = emptyArray(),
        mapper: (Cursor) -> T
    ): List<T> {

        val result = mutableListOf<T>()

        readableDatabase.rawQuery(sql, args).use { cursor ->

            while (cursor.moveToNext()) {
                result.add(mapper(cursor))
            }
        }

        return result
    }

    private fun exists(
        sql: String,
        args: Array<String>
    ): Boolean {

        return readableDatabase.rawQuery(
            sql,
            args
        ).use { cursor ->
            cursor.moveToFirst()
        }
    }

    private fun Cursor.string(column: String): String {
        return getString(getColumnIndexOrThrow(column))
    }

    private fun Cursor.long(column: String): Long {
        return getLong(getColumnIndexOrThrow(column))
    }

    private fun Cursor.int(column: String): Int {
        return getInt(getColumnIndexOrThrow(column))
    }

    private fun toClothing(cursor: Cursor): Clothing {

        return Clothing(
            id = cursor.long("id"),
            name = cursor.string("name"),
            category = cursor.string("category"),
            color = cursor.string("color"),
            season = cursor.string("season"),
            colorHex = cursor.string("color_hex")
        )
    }

    // ==============================
    // РЕГИСТРАЦИЯ И АВТОРИЗАЦИЯ
    // ==============================

    fun register(
        name: String,
        email: String,
        password: String
    ): Long {

        val normalizedEmail =
            email.trim().lowercase(Locale.ROOT)

        val salt = PasswordUtils.createSalt()

        val hash = PasswordUtils.hash(
            password,
            salt
        )

        try {
            return writableDatabase.insertOrThrow(
                "users",
                null,
                values(
                    "name" to name.trim(),
                    "email" to normalizedEmail,
                    "password_hash" to hash,
                    "salt" to salt
                )
            )

        } catch (e: SQLiteConstraintException) {
            throw IllegalArgumentException(
                "Аккаунт с такой почтой уже существует"
            )
        }
    }

    fun login(
        email: String,
        password: String
    ): User? {

        val normalizedEmail =
            email.trim().lowercase(Locale.ROOT)

        return readableDatabase.rawQuery(
            """
            SELECT * FROM users
            WHERE email = ?
            """.trimIndent(),
            arrayOf(normalizedEmail)
        ).use { cursor ->

            if (!cursor.moveToFirst()) {
                return@use null
            }

            val isCorrect = PasswordUtils.verify(
                password,
                cursor.string("salt"),
                cursor.string("password_hash")
            )

            if (!isCorrect) {
                return@use null
            }

            User(
                cursor.long("id"),
                cursor.string("name"),
                cursor.string("email")
            )
        }
    }

    fun getUser(userId: Long): User? {

        return read(
            "SELECT * FROM users WHERE id = ?",
            arrayOf(userId.toString())
        ) { cursor ->

            User(
                cursor.long("id"),
                cursor.string("name"),
                cursor.string("email")
            )

        }.firstOrNull()
    }

    fun updateName(
        userId: Long,
        name: String
    ) {
        writableDatabase.update(
            "users",
            values("name" to name.trim()),
            "id = ?",
            arrayOf(userId.toString())
        )
    }

    // ==============================
    // КАТАЛОГ ОДЕЖДЫ
    // ==============================

    fun getCatalog(): List<Clothing> {

        return read(
            "SELECT * FROM catalog ORDER BY id",
            mapper = ::toClothing
        )
    }

    fun getClothing(id: Long): Clothing? {

        return read(
            "SELECT * FROM catalog WHERE id = ?",
            arrayOf(id.toString()),
            ::toClothing
        ).firstOrNull()
    }

    // ==============================
    // ЛИЧНЫЙ ГАРДЕРОБ
    // ==============================

    fun getWardrobe(userId: Long): List<Clothing> {

        return read(
            """
            SELECT c.*
            FROM catalog c
            JOIN wardrobe w ON c.id = w.clothing_id
            WHERE w.user_id = ?
            ORDER BY w.rowid DESC
            """.trimIndent(),
            arrayOf(userId.toString()),
            ::toClothing
        )
    }

    fun isInWardrobe(
        userId: Long,
        clothingId: Long
    ): Boolean {

        return exists(
            """
            SELECT 1 FROM wardrobe
            WHERE user_id = ? AND clothing_id = ?
            """.trimIndent(),
            arrayOf(
                userId.toString(),
                clothingId.toString()
            )
        )
    }

    fun addToWardrobe(
        userId: Long,
        clothingId: Long
    ) {

        writableDatabase.insertWithOnConflict(
            "wardrobe",
            null,
            values(
                "user_id" to userId,
                "clothing_id" to clothingId
            ),
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    // Не разрешаем удалить вещь, если она входит в образ
    fun removeFromWardrobe(
        userId: Long,
        clothingId: Long
    ): Boolean {

        val usedInOutfit = exists(
            """
            SELECT 1
            FROM outfit_items oi
            JOIN outfits o ON oi.outfit_id = o.id
            WHERE o.user_id = ?
              AND oi.clothing_id = ?
            """.trimIndent(),
            arrayOf(
                userId.toString(),
                clothingId.toString()
            )
        )

        if (usedInOutfit) {
            return false
        }

        writableDatabase.delete(
            "wardrobe",
            "user_id = ? AND clothing_id = ?",
            arrayOf(
                userId.toString(),
                clothingId.toString()
            )
        )

        return true
    }

    // ==============================
    // ИЗБРАННОЕ
    // ==============================

    fun getFavorites(userId: Long): List<Clothing> {

        return read(
            """
            SELECT c.*
            FROM catalog c
            JOIN favorites f ON c.id = f.clothing_id
            WHERE f.user_id = ?
            ORDER BY c.id
            """.trimIndent(),
            arrayOf(userId.toString()),
            ::toClothing
        )
    }

    fun isFavorite(
        userId: Long,
        clothingId: Long
    ): Boolean {

        return exists(
            """
            SELECT 1 FROM favorites
            WHERE user_id = ? AND clothing_id = ?
            """.trimIndent(),
            arrayOf(
                userId.toString(),
                clothingId.toString()
            )
        )
    }

    fun toggleFavorite(
        userId: Long,
        clothingId: Long
    ) {

        if (isFavorite(userId, clothingId)) {

            writableDatabase.delete(
                "favorites",
                "user_id = ? AND clothing_id = ?",
                arrayOf(
                    userId.toString(),
                    clothingId.toString()
                )
            )

        } else {

            writableDatabase.insertWithOnConflict(
                "favorites",
                null,
                values(
                    "user_id" to userId,
                    "clothing_id" to clothingId
                ),
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    // ==============================
    // ОБРАЗЫ
    // ==============================

    private fun getOutfitClothes(
        outfitId: Long
    ): List<Clothing> {

        return read(
            """
            SELECT c.*
            FROM catalog c
            JOIN outfit_items oi ON c.id = oi.clothing_id
            WHERE oi.outfit_id = ?
            ORDER BY c.id
            """.trimIndent(),
            arrayOf(outfitId.toString()),
            ::toClothing
        )
    }

    fun getOutfits(userId: Long): List<Outfit> {

        return read(
            """
            SELECT * FROM outfits
            WHERE user_id = ?
            ORDER BY id DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        ) { cursor ->

            val id = cursor.long("id")

            Outfit(
                id = id,
                name = cursor.string("name"),
                isFavorite = cursor.int("is_favorite") == 1,
                clothes = getOutfitClothes(id)
            )
        }
    }

    fun getOutfit(
        userId: Long,
        outfitId: Long
    ): Outfit? {

        return getOutfits(userId).firstOrNull {
            it.id == outfitId
        }
    }

    // Создание нового или редактирование существующего образа
    fun saveOutfit(
        userId: Long,
        outfitId: Long?,
        name: String,
        clothingIds: List<Long>
    ): Long {

        val selectedIds = clothingIds.distinct()

        require(name.isNotBlank()) {
            "Введите название образа"
        }

        require(selectedIds.size >= 2) {
            "Выберите минимум две вещи"
        }

        val db = writableDatabase

        // Транзакция: либо сохраняется весь образ,
        // либо изменения отменяются при ошибке
        db.beginTransaction()

        try {

            require(
                selectedIds.all {
                    isInWardrobe(userId, it)
                }
            ) {
                "Выбранная одежда отсутствует в гардеробе"
            }

            val id: Long

            if (outfitId == null) {

                id = db.insertOrThrow(
                    "outfits",
                    null,
                    values(
                        "user_id" to userId,
                        "name" to name.trim(),
                        "is_favorite" to 0
                    )
                )

            } else {

                val updated = db.update(
                    "outfits",
                    values("name" to name.trim()),
                    "id = ? AND user_id = ?",
                    arrayOf(
                        outfitId.toString(),
                        userId.toString()
                    )
                )

                require(updated == 1) {
                    "Образ не найден"
                }

                id = outfitId

                db.delete(
                    "outfit_items",
                    "outfit_id = ?",
                    arrayOf(id.toString())
                )
            }

            selectedIds.forEach { clothingId ->

                db.insertOrThrow(
                    "outfit_items",
                    null,
                    values(
                        "outfit_id" to id,
                        "clothing_id" to clothingId
                    )
                )
            }

            db.setTransactionSuccessful()

            return id

        } finally {
            db.endTransaction()
        }
    }

    fun deleteOutfit(
        userId: Long,
        outfitId: Long
    ) {

        writableDatabase.delete(
            "outfits",
            "id = ? AND user_id = ?",
            arrayOf(
                outfitId.toString(),
                userId.toString()
            )
        )
    }

    fun toggleOutfitFavorite(
        userId: Long,
        outfitId: Long
    ) {

        val outfit = getOutfit(userId, outfitId)
            ?: return

        writableDatabase.update(
            "outfits",
            values(
                "is_favorite" to
                        if (outfit.isFavorite) 0 else 1
            ),
            "id = ? AND user_id = ?",
            arrayOf(
                outfitId.toString(),
                userId.toString()
            )
        )
    }

    // ==============================
    // КАЛЕНДАРЬ ОБРАЗОВ
    // ==============================

    fun getPlans(userId: Long): List<OutfitPlan> {

        return read(
            """
            SELECT p.day, p.outfit_id, o.name
            FROM plans p
            JOIN outfits o ON p.outfit_id = o.id
            WHERE p.user_id = ?
              AND o.user_id = p.user_id
            ORDER BY p.day
            """.trimIndent(),
            arrayOf(userId.toString())
        ) { cursor ->

            OutfitPlan(
                date = cursor.string("day"),
                outfitId = cursor.long("outfit_id"),
                outfitName = cursor.string("name")
            )
        }
    }

    fun assignPlan(
        userId: Long,
        date: String,
        outfitId: Long
    ) {

        require(
            getOutfit(userId, outfitId) != null
        ) {
            "Образ не найден"
        }

        // На одну дату приходится один образ.
        // Повторный выбор заменяет предыдущий образ.
        writableDatabase.insertWithOnConflict(
            "plans",
            null,
            values(
                "user_id" to userId,
                "day" to date,
                "outfit_id" to outfitId
            ),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deletePlan(
        userId: Long,
        date: String
    ) {

        writableDatabase.delete(
            "plans",
            "user_id = ? AND day = ?",
            arrayOf(
                userId.toString(),
                date
            )
        )
    }
}