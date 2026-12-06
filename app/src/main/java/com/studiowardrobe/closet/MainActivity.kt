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
import com.google.firebase.auth.FirebaseAuth
import com.studiowardrobe.closet.data.Session
import com.studiowardrobe.closet.data.WardrobeDb
import com.studiowardrobe.closet.ui.*

class MainActivity : AppCompatActivity() {

    val db by lazy {
        WardrobeDb.getInstance(applicationContext)
    }

    val session by lazy {
        Session(applicationContext)
    }

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(
            window,
            false
        )

        setContentView(R.layout.activity_main)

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

        val localUid =
            if (session.userId != -1L) {
                db.getFirebaseUid(session.userId)
            } else {
                null
            }

        val invalidSession =
            session.userId != -1L &&
                    (
                            localUid == null ||
                                    localUid != auth.currentUser?.uid
                            )

        if (invalidSession) {

            session.logout()
            auth.signOut()
        }

        updateNavigation()

        if (
            savedInstanceState == null ||
            invalidSession
        ) {

            if (session.userId == -1L) {

                showRoot(LoginFragment())

            } else {

                showRoot(HomeFragment())
            }
        }
    }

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

    fun open(fragment: Fragment) {

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.main_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    fun signIn(userId: Long) {

        val currentUid = auth.currentUser?.uid

        if (
            currentUid == null ||
            db.getFirebaseUid(userId) != currentUid
        ) {

            signOut()
            return
        }

        session.login(userId)

        showRoot(HomeFragment())
    }

    fun signOut() {

        auth.signOut()

        session.logout()

        showRoot(LoginFragment())
    }

    private fun updateNavigation() {

        findViewById<View>(R.id.nav_bar).visibility =
            if (session.userId == -1L) {
                View.GONE
            } else {
                View.VISIBLE
            }
    }
}