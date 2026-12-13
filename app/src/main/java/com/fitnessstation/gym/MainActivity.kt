

package com.fitnessstation.gym

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.text.InputFilter
import android.text.InputType
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("fitness_station", MODE_PRIVATE)
    }

    private val members = mutableListOf<String>()
    private val attendance = mutableSetOf<String>()
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()

        if (prefs.getString("pin_hash", null) == null) {
            setupScreen()
        } else {
            loginScreen()
        }
    }

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun saveData() {
        prefs.edit()
            .putStringSet("members", members.toSet())
            .putStringSet("attendance", attendance.toSet())
            .apply()
    }

    private fun loadData() {
        members.addAll(prefs.getStringSet("members", emptySet()) ?: emptySet())
        attendance.addAll(prefs.getStringSet("attendance", emptySet()) ?: emptySet())
    }

    private fun hash(pin: String): String {
        val salt = prefs.getString("salt", "") ?: ""
        return java.security.MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }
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

    private fun valid(pin: String) =
        pin.length == 4 && pin.all { it.isDigit() }

    private fun screen(titleText: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 25, 24, 25)
            setBackgroundColor(Color.rgb(15, 15, 15))
        }

        val title = TextView(this).apply {
            text = titleText
            textSize = 24f
            setTextColor(Color.RED)
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 25)
        }

        root.addView(title)
        setContentView(root)
    }

    private fun addInput(hintText: String): EditText {
        val input = EditText(this).apply {
            hint = hintText
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        root.addView(input)
        return input
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(150, 0, 0))
        }
        root.addView(button)
        button.setOnClickListener { action() }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun setupScreen() {
        screen("OWNER PIN SETUP")
        val first = addInput("Create 4-digit PIN")
        val second = addInput("Confirm PIN")

        first.inputType = InputType.TYPE_CLASS_NUMBER or
            InputType.TYPE_NUMBER_VARIATION_PASSWORD
        second.inputType = first.inputType
        first.filters = arrayOf(InputFilter.LengthFilter(4))
        second.filters = arrayOf(InputFilter.LengthFilter(4))

        addButton("SAVE PIN") {
            val a = first.text.toString()
            val b = second.text.toString()

            if (!valid(a)) toast("Enter 4 digits")
            else if (a != b) toast("PIN does not match")
            else {
                savePin(a)
                dashboard()
            }
        }
    }

    private fun loginScreen() {
        screen("OWNER LOGIN")
        val pin = addInput("Enter 4-digit PIN")
        pin.inputType = InputType.TYPE_CLASS_NUMBER or
            InputType.TYPE_NUMBER_VARIATION_PASSWORD
        pin.filters = arrayOf(InputFilter.LengthFilter(4))

        addButton("LOGIN") {
            if (hash(pin.text.toString()) ==
                prefs.getString("pin_hash", "")) dashboard()
            else toast("Incorrect PIN")
        }
    }

    private fun dashboard() {
        screen("FITNESS STATION GYM")
        addButton("ADD MEMBER") { addMember() }
        addButton("ALL MEMBERS") { memberList() }
        addButton("MANUAL ATTENDANCE") { manualAttendance() }
        addButton("QR ATTENDANCE") {
            toast("QR scanner setup is next")
        }
        addButton("ATTENDANCE HISTORY") { history() }
        addButton("LOGOUT") { loginScreen() }
    }

    private fun addMember() {
        screen("ADD NEW MEMBER")

        val name = addInput("Member name")
        val mobile = addInput("Mobile number")
        mobile.inputType = InputType.TYPE_CLASS_PHONE

        val plans = Spinner(this)
        val planOptions = listOf("1 Month", "3 Months", "6 Months", "12 Months")
        plans.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            planOptions
        )
        root.addView(plans)

        val fee = addInput("Membership fee")
        fee.inputType = InputType.TYPE_CLASS_NUMBER

        val status = Spinner(this)
        status.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Paid", "Pending")
        )
        root.addView(status)

        addButton("SAVE MEMBER") {
            val n = name.text.toString().trim()
            val m = mobile.text.toString().trim()

            if (n.isEmpty() || m.isEmpty()) {
                toast("Enter member name and mobile")
            } else if (members.any { it.split("|").getOrNull(1) == m }) {
                toast("Mobile number already exists")
            } else {
                members.add(
                    "${System.currentTimeMillis()}|$m|$n|${plans.selectedItem}|${fee.text}|${status.selectedItem}"
                )
                saveData()
                toast("Member saved")
                dashboard()
            }
        }

        addButton("BACK") { dashboard() }
    }

    private fun memberList() {
        screen("ALL MEMBERS")

        if (members.isEmpty()) {
            addButton("No members yet") {}
        }

        members.forEach { member ->
            val parts = member.split("|")
            val details = TextView(this).apply {
                text = "${parts.getOrNull(2)}\nMobile: ${parts.getOrNull(1)}\nPlan: ${parts.getOrNull(3)}\nFee: ${parts.getOrNull(4)}\nStatus: ${parts.getOrNull(5)}"
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(8, 12, 8, 12)
            }
            root.addView(details)
        }

        addButton("BACK") { dashboard() }
    }

    private fun manualAttendance() {
        screen("MANUAL ATTENDANCE")

        members.forEach { member ->
            val parts = member.split("|")
            val id = parts.getOrNull(0) ?: return@forEach
            val name = parts.getOrNull(2) ?: "Member"
            val key = "$id|${today()}"

            addButton(
                if (key in attendance) "$name - PRESENT"
                else "$name - MARK PRESENT"
            ) {
                if (key !in attendance) {
                    attendance.add(key)
                    saveData()
                    toast("$name attendance marked")
                    manualAttendance()
                } else {
                    toast("Already marked today")
                }
            }
        }

        addButton("BACK") { dashboard() }
    }

    private fun history() {
        screen("ATTENDANCE HISTORY")

        attendance.forEach { record ->
            val id = record.substringBefore("|")
            val date = record.substringAfter("|")
            val member = members.find { it.startsWith("$id|") }
            val name = member?.split("|")?.getOrNull(2) ?: "Member"

            val item = TextView(this).apply {
                text = "$name - $date - PRESENT"
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(8, 10, 8, 10)
            }
            root.addView(item)
        }

        addButton("BACK") { dashboard() }
    }
}
