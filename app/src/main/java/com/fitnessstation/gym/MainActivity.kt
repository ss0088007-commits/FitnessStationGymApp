
package com.fitnessstation.gym

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.widget.*
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("FitnessStationData", MODE_PRIVATE)
    }

    private val red = Color.rgb(190, 20, 35)
    private val black = Color.rgb(18, 18, 18)
    private val white = Color.WHITE

    private var currentMember = ""
    private lateinit var root: LinearLayout

    companion object {
        private const val GYM_QR = "FITNESS_STATION_GYM_CHECKIN"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (prefs.getString("owner_pin", null) == null) {
            setupPinScreen()
        } else {
            loginScreen()
        }
    }

    private fun layout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(black)
        }
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 23f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(8, 20, 8, 20)
        }
    }

    private fun button(text: String, action: () -> Unit) {
        val b = Button(this)
        b.text = text
        b.setTextColor(white)
        b.setBackgroundColor(red)
        b.setOnClickListener { action() }
        root.addView(b)
    }

    private fun field(
        hint: String,
        number: Boolean = false
    ): EditText {
        return EditText(this).apply {
            this.hint = hint
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            inputType = if (number)
                InputType.TYPE_CLASS_NUMBER
            else
                InputType.TYPE_CLASS_TEXT
            root.addView(this)
        }
    }

    private fun showScreen(header: String) {
        root = layout()
        root.addView(title(header))

        setContentView(ScrollView(this).apply {
            addView(root)
        })
    }

    private fun hash(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    private fun setupPinScreen() {
        showScreen("FITNESS STATION GYM\nNEW OWNER PIN")

        val pin = field("Create 4-6 digit PIN", true)

        button("SAVE PIN") {
            val value = pin.text.toString()

            if (value.length !in 4..6) {
                msg("PIN 4 se 6 digits ka hona chahiye")
            } else {
                prefs.edit()
                    .putString("owner_pin", hash(value))
                    .apply()

                loginScreen()
            }
        }
    }

    

        button("MEMBER LOGIN") {
            memberLogin()
        }
    }

    private fun ownerDashboard() {
        showScreen("OWNER DASHBOARD")

        button("ADD MEMBER") { addMember() }
        button("ALL MEMBERS") { memberList() }
        button("MANUAL ATTENDANCE") { manualAttendance() }
        button("ATTENDANCE HISTORY") { history() }

        button("QR ATTENDANCE INFO") {
            qrInfo()
        }

        button("LOGOUT") {
            loginScreen()
        }
    }private fun loginScreen() {
    showScreen("")

    val heading = title("FITNESS STATION GYM\nUNLEASH YOUR BEAST")
    root.addView(heading)

    var tapCount = 0

    heading.setOnClickListener {
        tapCount++
        if (tapCount >= 5) {
            tapCount = 0
            ownerLoginScreen()
        }
    }

    button("MEMBER LOGIN") {
        memberLogin()
    }
}private fun ownerLoginScreen() {
    showScreen("OWNER LOGIN")

    val pin = field("Enter Owner PIN", true)

    button("LOGIN") {
        if (hash(pin.text.toString()) ==
            prefs.getString("owner_pin", "")) {
            ownerDashboard()
        } else {
            msg("Wrong PIN")
        }
    }

    button("BACK") {
        loginScreen()
    }
    
} LOGIN")

    val pin = field("Enter Owner PIN", true)

    button("LOGIN") {
        if (hash(pin.text.toString()) ==
            prefs.getString("owner_pin", "")) {
            ownerDashboard()
        } else {
            msg("Wrong PIN")
        }
    }

    button("BACK") {
        loginScreen()
    }
}

    private fun addMember() {
        showScreen("ADD NEW MEMBER")

        val name = field("Member name")
        val mobile = field("Mobile number", true)

        val plan = Spinner(this)
        plan.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("1 Month", "3 Months", "6 Months", "12 Months")
        )
        root.addView(plan)

        val fee = field("Membership fee", true)

        val status = Spinner(this)
        status.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Paid", "Pending")
        )
        root.addView(status)

        button("SAVE MEMBER") {
            val n = name.text.toString().trim()
            val m = mobile.text.toString().trim()

            if (n.isEmpty() || m.length < 10) {
                msg("Name aur valid mobile number bharo")
                return@button
            }

            if (members().any { it[1] == m }) {
                msg("Ye mobile number already registered hai")
                return@button
            }

            val record = listOf(
                System.currentTimeMillis().toString(),
                m,
                n,
                plan.selectedItem.toString(),
                fee.text.toString(),
                status.selectedItem.toString()
            ).joinToString("|")

            val old = prefs.getString("members", "") ?: ""

            prefs.edit().putString(
                "members",
                if (old.isEmpty()) record else "$old\n$record"
            ).apply()

            msg("Member saved successfully")
            ownerDashboard()
        }

        button("BACK") { ownerDashboard() }
    }

    private fun members(): List<List<String>> {
        return (prefs.getString("members", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .map { it.split("|") }
            .filter { it.size >= 6 }
    }

    private fun memberList() {
        showScreen("ALL MEMBERS")

        val list = members()

        if (list.isEmpty()) {
            root.addView(title("No members added"))
        }

        list.forEach {
            root.addView(
                title(
                    "${it[2]}\n${it[1]}\n${it[3]}" +
                    "\nFee: ${it[4]} | ${it[5]}"
                )
            )
        }

        button("BACK") { ownerDashboard() }
    }

    private fun memberLogin() {
        showScreen("MEMBER LOGIN")

        val mobile = field("Registered mobile number", true)

        button("LOGIN") {
            val number = mobile.text.toString().trim()
            val member = members().find { it[1] == number }

            if (member == null) {
                msg("Member nahi mila. Owner se contact karein.")
            } else {
                currentMember = number
                memberDashboard(member[2])
            }
        }

        button("BACK") { loginScreen() }
    }

    private fun memberDashboard(name: String) {
        showScreen("MEMBER DASHBOARD")

        root.addView(title("Welcome, $name"))

        button("MY ATTENDANCE") {
            showScreen("MY ATTENDANCE")

            val records = attendance().filter {
                val p = it.split("|")
                p.size >= 3 && p[1] == currentMember
            }

            if (records.isEmpty()) {
                root.addView(title("No attendance yet"))
            }

            records.forEach {
                root.addView(title(it.replace("|", "   ")))
            }

            button("BACK") {
                memberDashboard(name)
            }
        }

        button("SCAN GYM QR") {
            scanGymQr()
        }

        button("LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    private fun scanGymQr() {
        if (currentMember.isEmpty()) {
            msg("Please login first")
            return
        }

        try {
            val scanner =
                GmsBarcodeScanning.getClient(this@MainActivity)

            scanner.startScan()
                .addOnSuccessListener { barcode ->

                    if (barcode.rawValue == GYM_QR) {
                        markQrAttendance()
                    } else {
                        msg("Invalid Gym QR Code")
                    }
                }
                .addOnCanceledListener {
                    msg("QR scan cancelled")
                }
                .addOnFailureListener {
                    msg("Scanner error: ${it.message}")
                }

        } catch (e: Exception) {
            msg("Scanner could not start: ${e.message}")
        }
    }

    private fun markQrAttendance() {
        val number = currentMember

        if (number.isEmpty()) {
            msg("Please login again")
            return
        }

        val already = attendance().any {
            val p = it.split("|")
            p.size >= 3 &&
                p[1] == number &&
                p[2] == today()
        }

        if (already) {
            msg("Aaj attendance already marked hai")
            return
        }

        val record =
            "${System.currentTimeMillis()}|$number|${today()}"

        val old = prefs.getString("attendance", "") ?: ""

        prefs.edit().putString(
            "attendance",
            if (old.isEmpty()) record else "$old\n$record"
        ).apply()

        msg("QR Attendance Successful!")
    }

    private fun attendance(): List<String> {
        return (prefs.getString("attendance", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
    }

    private fun today(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(Date())
    }

    private fun manualAttendance() {
        showScreen("MANUAL ATTENDANCE")

        val mobile = field("Member mobile number", true)

        button("MARK PRESENT") {
            val number = mobile.text.toString().trim()
            val member = members().find { it[1] == number }

            if (member == null) {
                msg("Member nahi mila")
                return@button
            }

            val already = attendance().any {
                val p = it.split("|")
                p.size >= 3 &&
                    p[1] == number &&
                    p[2] == today()
            }

            if (already) {
                msg("Aaj attendance already marked hai")
            } else {
                val record =
                    "${System.currentTimeMillis()}|$number|${today()}"

                val old = prefs.getString("attendance", "") ?: ""

                prefs.edit().putString(
                    "attendance",
                    if (old.isEmpty()) record else "$old\n$record"
                ).apply()

                msg("Attendance marked successfully")
            }
        }

        button("BACK") { ownerDashboard() }
    }

    private fun history() {
        showScreen("ATTENDANCE HISTORY")

        val records = attendance()

        if (records.isEmpty()) {
            root.addView(title("No attendance records"))
        }

        records.forEach {
            root.addView(title(it.replace("|", "   ")))
        }

        button("BACK") { ownerDashboard() }
    }

    private fun qrInfo() {
        showScreen("GYM QR INFORMATION")

        root.addView(
            title(
                "Your fixed gym QR must contain:\n\n" +
                GYM_QR +
                "\n\nMembers scan this QR from their dashboard."
            )
        )

        button("BACK") { ownerDashboard() }
    }

    private fun msg(text: String) {
        Toast.makeText(
            this,
            text,
            Toast.LENGTH_LONG
        ).show()
    }
}
