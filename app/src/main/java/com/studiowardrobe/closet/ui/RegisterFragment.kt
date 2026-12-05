package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import com.studiowardrobe.closet.R

class RegisterFragment :
    BaseScreen(R.layout.fragment_register) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val name = v<EditText>(R.id.et_name)
        val email = v<EditText>(R.id.et_email)
        val password = v<EditText>(R.id.et_password)

        val confirmPassword =
            v<EditText>(R.id.et_confirm_password)

        val registerButton =
            v<Button>(R.id.btn_create_account)

        registerButton.setOnClickListener {

            val enteredName =
                name.text.toString().trim()

            val enteredEmail =
                email.text.toString().trim()

            val enteredPassword =
                password.text.toString()

            val confirmation =
                confirmPassword.text.toString()

            if (enteredName.length !in 2..60) {
                message("Имя должно содержать от 2 до 60 символов")
                return@setOnClickListener
            }

            if (
                !Patterns.EMAIL_ADDRESS
                    .matcher(enteredEmail).matches()
            ) {
                message("Введите корректную почту")
                return@setOnClickListener
            }

            if (enteredPassword.length !in 8..128) {
                message("Пароль должен содержать от 8 до 128 символов")
                return@setOnClickListener
            }

            if (enteredPassword != confirmation) {
                message("Пароли не совпадают")
                return@setOnClickListener
            }

            val database = db

            authJob(
                button = registerButton,
                task = {
                    database.register(
                        enteredName,
                        enteredEmail,
                        enteredPassword
                    )
                }
            ) { result ->

                result.onSuccess { id ->

                    message("Аккаунт успешно создан")

                    app.signIn(id)
                }

                result.onFailure { error ->

                    message(
                        if (error is IllegalArgumentException) {
                            error.message ?: "Ошибка регистрации"
                        } else {
                            "Не удалось создать аккаунт"
                        }
                    )
                }
            }
        }

        click(R.id.btn_back_login) {

            parentFragmentManager.popBackStack()
        }
    }
}