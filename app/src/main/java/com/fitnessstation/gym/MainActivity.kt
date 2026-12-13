
package com.fitnessstation.gym

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.text.InputFilter
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("owner_auth", MODE_PRIVATE)
    }

    private fun hash(pin: String): String {
        val salt = prefs.getString("salt", "") ?: ""
        val bytes = (salt + pin).toByteArray()
        return java.security.MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun savePin(pin: String) {
        val salt = java.util.UUID.randomUUID().toString()
        val result = java.security.MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }

        prefs.edit()
            .putString("salt", salt)
            .putString("pin_hash", result)
            .apply()
    }

    private fun valid(pin: String): Boolean {
        return pin.length == 4 && pin.all { it.isDigit() }
    }

    private fun screen(titleText: String) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(30, 30, 30, 30)
        layout.setBackgroundColor(Color.rgb(15, 15, 15))

        val title = TextView(this)
        title.text = titleText
        title.textSize = 25f
        title.setTextColor(Color.RED)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        setContentView(layout)
        root = layout
    }

    private lateinit var root: LinearLayout

    private fun addInput(hintText: String): EditText {
        val input = EditText(this)
        input.hint = hintText
        input.inputType = InputType.TYPE_CLASS_NUMBER or
            InputType.TYPE_NUMBER_VARIATION_PASSWORD
        input.filters = arrayOf(InputFilter.LengthFilter(4))
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        root.addView(input)
        return input
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this)
        button.text = text
        root.addView(button)
        button.setOnClickListener { action() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (prefs.getString("pin_hash", null) == null) {
            setupScreen()
        } else {
            loginScreen()
        }
    }

    private fun setupScreen() {
        screen("OWNER PIN SETUP")
        val first = addInput("Create 4-digit PIN")
        val second = addInput("Confirm 4-digit PIN")

        addButton("SAVE PIN") {
            val a = first.text.toString()
            val b = second.text.toString()

            if (!valid(a)) {
                toast("Enter exactly 4 digits")
            } else if (a != b) {
                toast("PIN does not match")
            } else {
                savePin(a)
                toast("PIN saved")
                dashboard()
            }
        }
    }

    private fun loginScreen() {
        screen("OWNER LOGIN")
        val pin = addInput("Enter 4-digit PIN")

        addButton("LOGIN") {
            if (hash(pin.text.toString()) ==
                prefs.getString("pin_hash", "")) {
                dashboard()
            } else {
                toast("Incorrect PIN")
            }
        }
    }

    private fun dashboard() {
        screen("FITNESS STATION GYM")
        val welcome = TextView(this)
        welcome.text = "OWNER DASHBOARD"
        welcome.setTextColor(Color.WHITE)
        welcome.textSize = 20f
        root.addView(welcome)

        addButton("CHANGE PIN") { changePin() }
        addButton("LOGOUT") { loginScreen() }
    }

    private fun changePin() {
        screen("CHANGE OWNER PIN")
        val old = addInput("Current PIN")
        val newPin = addInput("New 4-digit PIN")
        val confirm = addInput("Confirm new PIN")

        addButton("UPDATE PIN") {
            if (hash(old.text.toString()) !=
                prefs.getString("pin_hash", "")) {
                toast("Current PIN incorrect")
            } else if (!valid(newPin.text.toString())) {
                toast("Enter exactly 4 digits")
            } else if (newPin.text.toString() !=
                confirm.text.toString()) {
                toast("New PIN does not match")
            } else {
                savePin(newPin.text.toString())
                toast("PIN updated")
                dashboard()
            }
        }

        addButton("BACK") { dashboard() }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
