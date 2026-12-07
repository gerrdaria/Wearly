package com.studiowardrobe.closet.data

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class CloudAccount(private val db: CloudWardrobe) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun <T> await(task: Task<T>): T {

        return Tasks.await(
            task,
            30,
            TimeUnit.SECONDS
        )
    }

    fun register(
        name: String,
        email: String,
        password: String
    ): Long {

        try {

            val result = await(
                auth.createUserWithEmailAndPassword(
                    email.trim(),
                    password
                )
            )

            val user = requireNotNull(result.user)

            val profile = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .build()

            await(user.updateProfile(profile))

            return saveProfile(user, name.trim())

        } catch (error: Exception) {

            auth.signOut()
            throw error
        }
    }

    fun login(
        email: String,
        password: String
    ): Long {

        try {

            val result = await(
                auth.signInWithEmailAndPassword(
                    email.trim(),
                    password
                )
            )

            val user = requireNotNull(result.user)

            return saveProfile(user)

        } catch (error: Exception) {

            auth.signOut()
            throw error
        }
    }

    private fun saveProfile(
        user: FirebaseUser,
        preferredName: String? = null,
        source: Source = Source.SERVER
    ): Long {

        val email = requireNotNull(user.email)

        val reference = firestore
            .collection("users")
            .document(user.uid)

        val snapshot = await(
            reference.get(source)
        )

        if (
            snapshot.metadata.isFromCache &&
            !snapshot.exists()
        ) {
            error("Не удалось загрузить профиль")
        }

        val savedName = snapshot.getString("name")
            ?.takeIf { it.isNotBlank() }

        val name = savedName
            ?: preferredName
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").take(60)

        if (!snapshot.exists() || savedName == null) {

            await(
                reference.set(
                    mapOf(
                        "uid" to user.uid,
                        "name" to name,
                        "email" to email
                    ),
                    SetOptions.merge()
                )
            )
        }

        return db.saveFirebaseUser(
            uid = user.uid,
            name = name,
            email = email
        )
    }
    fun restore(): Long {

        val user = requireNotNull(auth.currentUser)

        return saveProfile(
            user,
            source = Source.DEFAULT
        )
    }
    fun changeName(
        userId: Long,
        name: String
    ) {

        val user = requireNotNull(auth.currentUser)

        require(db.getFirebaseUid(userId) == user.uid)

        await(
            firestore.collection("users")
                .document(user.uid)
                .update("name", name.trim())
        )

        db.updateName(userId, name)
    }

    companion object {

        fun errorMessage(error: Throwable): String {

            var cause = error

            while (
                cause is ExecutionException &&
                cause.cause != null
            ) {
                cause = cause.cause!!
            }

            return when (cause) {

                is FirebaseAuthUserCollisionException ->
                    "Аккаунт с такой почтой уже существует"

                is FirebaseAuthWeakPasswordException ->
                    "Слишком простой пароль"

                is FirebaseAuthInvalidCredentialsException,
                is FirebaseAuthInvalidUserException ->
                    "Неверная почта или пароль"

                is FirebaseNetworkException,
                is TimeoutException ->
                    "Проверьте подключение к интернету"

                is FirebaseFirestoreException ->
                    when (cause.code) {

                        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                            "Нет доступа к серверной базе данных"

                        FirebaseFirestoreException.Code.UNAVAILABLE ->
                            "Сервер временно недоступен"

                        else ->
                            "Ошибка серверной базы данных"
                    }

                else ->
                    "Не удалось выполнить операцию"
            }
        }
    }
}