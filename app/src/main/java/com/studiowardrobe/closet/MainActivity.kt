package com.studiowardrobe.closet

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.firebase.auth.FirebaseAuth
import com.studiowardrobe.closet.data.CloudAccount
import com.studiowardrobe.closet.data.CloudWardrobe
import com.studiowardrobe.closet.data.Session
import com.studiowardrobe.closet.ui.*

class MainActivity : AppCompatActivity() {

    val db by lazy {
        CloudWardrobe.getInstance(applicationContext)
    }

    val session by lazy {
        Session(applicationContext)
    }

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        val uid = auth.currentUser?.uid

        val readyId = db.readyUserId(uid)

        val canRestore =
            readyId != null ||
                    (
                            uid == null &&
                                    session.userId == -1L
                            )

        super.onCreate(
            if (canRestore) {
                savedInstanceState
            } else {
                null
            }
        )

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

        when {

            uid == null -> {

                db.clear()
                session.logout()

                if (
                    savedInstanceState == null ||
                    !canRestore
                ) {

                    showRoot(LoginFragment())

                } else {

                    updateNavigation()
                }
            }

            readyId != null -> {

                session.login(readyId)

                if (savedInstanceState == null) {

                    showRoot(HomeFragment())

                } else {

                    updateNavigation()
                }
            }

            else -> {

                session.logout()

                showRoot(CloudLoadingFragment())

                restoreAccount()
            }
        }
    }

    private fun restoreAccount() {

        Thread {

            val result = runCatching {

                CloudAccount(db).restore()
            }

            runOnUiThread {

                if (isDestroyed || isFinishing) {
                    return@runOnUiThread
                }

                result.onSuccess { id ->

                    signIn(id)
                }

                result.onFailure { error ->

                    signOut()

                    Toast.makeText(
                        this,
                        CloudAccount.errorMessage(error),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

        }.start()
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
            .replace(
                R.id.main_container,
                fragment
            )
            .commit()

        updateNavigation()
    }

    fun open(fragment: Fragment) {

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(
                R.id.main_container,
                fragment
            )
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

        db.clear()

        session.logout()

        showRoot(LoginFragment())
    }

    private fun updateNavigation() {

        findViewById<View>(
            R.id.nav_bar
        ).visibility =

            if (session.userId == -1L) {

                View.GONE

            } else {

                View.VISIBLE
            }
    }
}

class CloudLoadingFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        return FrameLayout(
            requireContext()
        ).apply {

            addView(
                ProgressBar(requireContext()),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }
    }
}