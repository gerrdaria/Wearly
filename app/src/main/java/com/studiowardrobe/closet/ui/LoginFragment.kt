package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import com.studiowardrobe.closet.R
import com.studiowardrobe.closet.data.CloudAccount

class LoginFragment :
    BaseScreen(R.layout.fragment_login) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val email = v<EditText>(R.id.et_email)
        val password = v<EditText>(R.id.et_password)
        val loginButton = v<Button>(R.id.btn_login)

        val cloud = CloudAccount(db)

        loginButton.setOnClickListener {

            val enteredEmail =
                email.text.toString().trim()

            val enteredPassword =
                password.text.toString()

            if (
                enteredEmail.isBlank() ||
                enteredPassword.isBlank()
            ) {
                message("Заполните все поля")
                return@setOnClickListener
            }

            if (enteredPassword.length > 128) {
                message("Некорректный пароль")
                return@setOnClickListener
            }

            authJob(
                button = loginButton,
                task = {
                    cloud.login(
                        enteredEmail,
                        enteredPassword
                    )
                }
            ) { result ->

                result.onSuccess { id ->

                    app.signIn(id)
                }

                result.onFailure { error ->

                    message(
                        CloudAccount.errorMessage(error)
                    )
                }
            }
        }

        click(R.id.btn_register) {
            open(RegisterFragment())
        }
    }
}