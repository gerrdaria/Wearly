package com.studiowardrobe.closet

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.studiowardrobe.closet.data.Session
import com.studiowardrobe.closet.data.WardrobeDb
import com.studiowardrobe.closet.ui.*

class MainActivity : AppCompatActivity() {

    // Доступ к базе данных и текущей сессии
    val db by lazy {
        WardrobeDb.getInstance(applicationContext)
    }

    val session by lazy {
        Session(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(
            window,
            false
        )

        setContentView(R.layout.activity_main)

        // Учитываем системные панели и клавиатуру
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main_root)
        ) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            val keyboard = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, keyboard.bottom)
            )

            insets
        }

        setupNavigation()

        // Проверяем, существует ли сохранённый аккаунт
        if (
            session.userId != -1L &&
            db.getUser(session.userId) == null
        ) {
            session.logout()
        }

        updateNavigation()

        // При повороте экрана фрагмент восстанавливается
        // автоматически, поэтому повторно его не создаём
        if (savedInstanceState == null) {

            if (session.userId == -1L) {
                showRoot(LoginFragment())
            } else {
                showRoot(HomeFragment())
            }
        }
    }

    // Основные кнопки нижней панели
    // Основные кнопки нижней панели
    private fun setupNavigation() {

        findViewById<Button>(R.id.nav_home)
            .setOnClickListener {
                showRoot(HomeFragment())
            }

        findViewById<Button>(R.id.nav_wardrobe)
            .setOnClickListener {
                showRoot(WardrobeFragment())
            }

        findViewById<Button>(R.id.nav_favorites)
            .setOnClickListener {
                showRoot(FavoritesFragment())
            }

        findViewById<Button>(R.id.nav_profile)
            .setOnClickListener {
                showRoot(ProfileFragment())
            }
    }

    // Переход к основному разделу
    fun showRoot(fragment: Fragment) {

        supportFragmentManager.popBackStack(
            null,
            FragmentManager.POP_BACK_STACK_INCLUSIVE
        )

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.main_container, fragment)
            .commit()

        updateNavigation()
    }

    // Открытие вложенной страницы с возвратом назад
    fun open(fragment: Fragment) {

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.main_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    // Успешная авторизация
    fun signIn(userId: Long) {

        session.login(userId)

        showRoot(HomeFragment())
    }

    // Выход из аккаунта
    fun signOut() {

        session.logout()

        showRoot(LoginFragment())
    }

    // Нижняя панель доступна только после входа
    private fun updateNavigation() {

        findViewById<View>(R.id.nav_bar).visibility =
            if (session.userId == -1L) {
                View.GONE
            } else {
                View.VISIBLE
            }
    }
}