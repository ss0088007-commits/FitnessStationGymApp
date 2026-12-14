
package com.fitnessstation.gym

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.widget.*
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("FitnessStationData", MODE_PRIVATE)
    }

    private val gold = Color.rgb(225, 177, 75)
    private val red = Color.rgb(190, 25, 40)
    private val black = Color.rgb(12, 12, 15)
    private val card = Color.rgb(29, 29, 34)
    private val white = Color.WHITE
    private val muted = Color.LTGRAY

    private var currentMember = ""
    private lateinit var root: LinearLayout

    companion object {
        private const val GYM_QR = "FITNESS_STATION_GYM_CHECKIN"
        private const val BACKUP_REQUEST = 101
        private const val RESTORE_REQUEST = 102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (prefs.getString("owner_pin", null) == null) {
            setupPinScreen()
        } else {
            loginScreen()
        }
    }

    // PREMIUM UI

    private fun makeBackground(color: Int, stroke: Int = gold): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = 22f
            setStroke(2, stroke)
        }
    }

    private fun layout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 22, 20, 28)
            setBackgroundColor(black)
        }
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 19f
            setTextColor(gold)
            typeface = Typeface.create(
                "sans-serif-black",
                Typeface.BOLD
            )
            gravity = Gravity.CENTER
            setPadding(15, 19, 15, 19)
            background = makeBackground(card)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 7, 0, 12)
            layoutParams = params
        }
    }

    private fun button(text: String, action: () -> Unit) {

        val icon = when {
            text.contains("ADD MEMBER") -> "👤  "
            text.contains("ALL MEMBERS") -> "👥  "
            text.contains("SEARCH") -> "🔍  "
            text.contains("EDIT") -> "✏️  "
            text.contains("DELETE") -> "🗑️  "
            text.contains("EXPIRY") -> "📅  "
            text.contains("DIAMOND") -> "💎  "
            text.contains("ATTENDANCE") -> "📋  "
            text.contains("QR") || text.contains("SCAN") -> "📷  "
            text.contains("BACKUP") -> "💾  "
            text.contains("RESTORE") -> "♻️  "
            text.contains("LOGIN") -> "🔐  "
            text.contains("LOGOUT") -> "🚪  "
            text.contains("SAVE") -> "✅  "
            text.contains("UPDATE") -> "⚡  "
            text.contains("BACK") -> "⬅️  "
            else -> "🏋️  "
        }

        val b = TextView(this).apply {
            this.text = icon + text
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.create(
                "sans-serif-medium",
                Typeface.BOLD
            )
            setPadding(16, 17, 16, 17)
            background = makeBackground(
                Color.rgb(43, 29, 24),
                gold
            )
            elevation = 5f
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 6, 0, 6)
        root.addView(b, params)
    }

    private fun field(
        hint: String,
        number: Boolean = false
    ): EditText {
        return EditText(this).apply {
            this.hint = hint
            textSize = 16f
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(16, 13, 16, 13)

            inputType = if (number) {
                InputType.TYPE_CLASS_NUMBER
            } else {
                InputType.TYPE_CLASS_TEXT
            }

            background = makeBackground(card)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 7, 0, 9)
            root.addView(this, params)
        }
    }

    private fun showScreen(header: String) {
        root = layout()

        if (header.isNotEmpty()) {
            root.addView(title(header))
        }

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(black)
            addView(root)
        })
    }

    private fun msg(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun hash(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    private fun addInfo(text: String) {
        root.addView(title(text))
    }

    private fun spinner(items: List<String>): Spinner {
        return Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                items
            )
            background = makeBackground(card)
            root.addView(this)
        }
    }

    // OWNER PIN SETUP

    private fun setupPinScreen() {
        showScreen("🏆 FITNESS STATION GYM\nCREATE OWNER PIN")

        addInfo("🔐  SECURE OWNER ACCESS")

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

    // LOGIN SCREEN

    private fun loginScreen() {
        showScreen("")

        val heading = title(
            "🏆 FITNESS STATION GYM\n\n" +
            "ELITE BEAST\n" +
            "UNLEASH YOUR BEAST"
        )

        root.addView(heading)

        addInfo("💪 TRAIN HARD  •  STAY STRONG")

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

        addInfo("PREMIUM FITNESS EXPERIENCE")
    }

    private fun ownerLoginScreen() {
        showScreen("🔐 OWNER LOGIN")

        val pin = field("Enter Owner PIN", true)

        button("LOGIN") {
            if (hash(pin.text.toString()) ==
                prefs.getString("owner_pin", "")
            ) {
                currentMember = ""
                ownerDashboard()
            } else {
                msg("Wrong PIN")
            }
        }

        button("BACK") {
            loginScreen()
        }
    }

    // OWNER DASHBOARD

    private fun ownerDashboard() {
        showScreen("")

        addInfo("🏆 FITNESS STATION GYM")
        addInfo("👑 OWNER CONTROL PANEL")
        addInfo("UNLEASH YOUR BEAST")

        button("ADD MEMBER") { addMember() }
        button("ALL MEMBERS") { memberList() }
        button("SEARCH MEMBER") { searchMember() }
        button("EDIT MEMBER") { editMember() }
        button("DELETE MEMBER") { deleteMember() }
        button("MEMBERSHIP EXPIRY") { expiryMembers() }

        button("DIAMOND MANAGEMENT") {
            diamondManagement()
        }

        button("DIAMOND LEADERBOARD") {
            diamondLeaderboard()
        }

        button("MANUAL ATTENDANCE") {
            manualAttendance()
        }

        button("ATTENDANCE HISTORY") {
            history()
        }

        button("QR ATTENDANCE INFO") {
            qrInfo()
        }

        button("BACKUP DATA") {
            createBackup()
        }

        button("RESTORE DATA") {
            restoreBackup()
        }

        button("LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    // MEMBER DATA

    private fun members(): List<List<String>> {
        return (prefs.getString("members", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .map { line ->
                val data = line.split("|").toMutableList()

                while (data.size < 7) {
                    data.add("0")
                }

                data
            }
    }

    private fun saveMembers(list: List<List<String>>) {
        val data = list.joinToString("\n") {
            val row = it.toMutableList()

            while (row.size < 7) {
                row.add("0")
            }

            row.joinToString("|")
        }

        prefs.edit().putString("members", data).apply()
    }

    // ADD MEMBER

    private fun addMember() {
        showScreen("👤 ADD NEW MEMBER")

        val name = field("Member name")
        val mobile = field("Mobile number", true)

        val plan = spinner(
            listOf("1 Month", "3 Months", "6 Months", "12 Months")
        )

        val fee = field("Membership fee", true)

        val status = spinner(
            listOf("Paid", "Pending")
        )

        button("SAVE MEMBER") {
            val n = name.text.toString().trim()
            val m = mobile.text.toString().trim()

            if (n.isEmpty() || m.length != 10) {
                msg("Name aur 10 digit mobile number bharo")
                return@button
            }

            if (members().any { it[1] == m }) {
                msg("Mobile number already registered hai")
                return@button
            }

            val record = listOf(
                System.currentTimeMillis().toString(),
                m,
                n,
                plan.selectedItem.toString(),
                fee.text.toString(),
                status.selectedItem.toString(),
                "0"
            )

            saveMembers(members() + listOf(record))
            msg("Member saved successfully")
            ownerDashboard()
        }

        button("BACK") { ownerDashboard() }
    }

    // ALL MEMBERS

    private fun memberList() {
        showScreen("👥 ALL MEMBERS")

        val list = members()

        if (list.isEmpty()) {
            addInfo("No members added")
        }

        list.forEach {
            addInfo(
                "👤 ${it[2]}\n" +
                "📱 ${it[1]}\n" +
                "📅 ${it[3]}\n" +
                "💰 Fee: ${it[4]} | ${it[5]}\n" +
                "💎 Diamonds: ${it[6]}"
            )
        }

        button("BACK") { ownerDashboard() }
    }

    // SEARCH MEMBER

    private fun searchMember() {
        showScreen("🔍 SEARCH MEMBER")

        val query = field("Enter name or mobile number")

        button("SEARCH") {
            val q = query.text.toString().trim().lowercase()

            if (q.isEmpty()) {
                msg("Search details bharo")
                return@button
            }

            val results = members().filter {
                it[1].contains(q) || it[2].lowercase().contains(q)
            }

            if (results.isEmpty()) {
                msg("Member nahi mila")
            } else {
                results.forEach {
                    addInfo(
                        "👤 ${it[2]}\n" +
                        "📱 ${it[1]}\n" +
                        "${it[3]}\n" +
                        "💰 Fee: ${it[4]} | ${it[5]}\n" +
                        "💎 Diamonds: ${it[6]}"
                    )
                }
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // EDIT MEMBER

    private fun editMember() {
        showScreen("✏️ EDIT MEMBER")

        val mobile = field("Member mobile number", true)

        button("FIND MEMBER") {
            val list = members().map {
                it.toMutableList()
            }.toMutableList()

            val number = mobile.text.toString().trim()

            val index = list.indexOfFirst {
                it[1] == number
            }

            if (index == -1) {
                msg("Member nahi mila")
                return@button
            }

            val old = list[index]

            showScreen("✏️ UPDATE MEMBER")

            val name = field("Member name")
            name.setText(old[2])

            val fee = field("Membership fee", true)
            fee.setText(old[4])

            val plans = listOf(
                "1 Month", "3 Months", "6 Months", "12 Months"
            )

            val plan = spinner(plans)
            plan.setSelection(plans.indexOf(old[3]).coerceAtLeast(0))

            val status = spinner(listOf("Paid", "Pending"))
            status.setSelection(if (old[5] == "Pending") 1 else 0)

            button("SAVE CHANGES") {
                val updatedName = name.text.toString().trim()

                if (updatedName.isEmpty()) {
                    msg("Name required hai")
                    return@button
                }

                list[index] = mutableListOf(
                    old[0],
                    old[1],
                    updatedName,
                    plan.selectedItem.toString(),
                    fee.text.toString(),
                    status.selectedItem.toString(),
                    old[6]
                )

                saveMembers(list)
                msg("Member updated successfully")
                ownerDashboard()
            }

            button("BACK") { ownerDashboard() }
        }

        button("BACK") { ownerDashboard() }
    }

    // DELETE MEMBER

    private fun deleteMember() {
        showScreen("🗑️ DELETE MEMBER")

        val mobile = field("Member mobile number", true)

        button("DELETE MEMBER") {
            val number = mobile.text.toString().trim()
            val list = members().toMutableList()

            val member = list.find {
                it[1] == number
            }

            if (member == null) {
                msg("Member nahi mila")
                return@button
            }

            AlertDialog.Builder(this)
                .setTitle("Delete Member")
                .setMessage("Delete ${member[2]}?")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE") { _, _ ->
                    list.remove(member)
                    saveMembers(list)
                    msg("Member deleted")
                    ownerDashboard()
                }
                .show()
        }

        button("BACK") { ownerDashboard() }
    }

    // MEMBERSHIP EXPIRY

    private fun expiryMembers() {
        showScreen("📅 MEMBERSHIP EXPIRY")

        val today = Calendar.getInstance()
        val list = members()

        if (list.isEmpty()) {
            addInfo("No members found")
        }

        list.forEach { member ->
            val months = when (member[3]) {
                "1 Month" -> 1
                "3 Months" -> 3
                "6 Months" -> 6
                "12 Months" -> 12
                else -> 1
            }

            val expiry = Calendar.getInstance()
            expiry.timeInMillis =
                member[0].toLongOrNull()
                    ?: System.currentTimeMillis()

            expiry.add(Calendar.MONTH, months)

            val days = (
                (expiry.timeInMillis - today.timeInMillis) /
                (24 * 60 * 60 * 1000)
            ).toInt()

            val status = when {
                days < 0 -> "EXPIRED"
                days <= 7 -> "EXPIRING SOON"
                else -> "ACTIVE"
            }

            val date = SimpleDateFormat(
                "dd-MM-yyyy",
                Locale.US
            ).format(expiry.time)

            addInfo(
                "👤 ${member[2]}\n" +
                "📱 ${member[1]}\n" +
                "📅 Expiry: $date\n" +
                "STATUS: $status"
            )
        }

        button("BACK") { ownerDashboard() }
    }

    // DIAMOND MANAGEMENT

    private fun diamondManagement() {
        showScreen("💎 DIAMOND MANAGEMENT")

        val mobile = field("Member mobile number", true)
        val amount = field("Diamond amount", true)

        val action = spinner(
            listOf("ADD DIAMONDS", "DEDUCT DIAMONDS")
        )

        button("UPDATE DIAMONDS") {
            val list = members().map {
                it.toMutableList()
            }.toMutableList()

            val number = mobile.text.toString().trim()
            val value = amount.text.toString().toIntOrNull()

            val index = list.indexOfFirst {
                it[1] == number
            }

            if (index == -1) {
                msg("Member nahi mila")
                return@button
            }

            if (value == null || value <= 0) {
                msg("Valid Diamond amount bharo")
                return@button
            }

            val oldBalance = list[index][6].toIntOrNull() ?: 0

            if (action.selectedItemPosition == 0) {
                if (oldBalance > Int.MAX_VALUE - value) {
                    msg("Diamond limit exceeded")
                    return@button
                }

                list[index][6] = (oldBalance + value).toString()
            } else {
                if (value > oldBalance) {
                    msg("Insufficient Diamonds")
                    return@button
                }

                list[index][6] = (oldBalance - value).toString()
            }

            saveMembers(list)
            msg("Diamond balance updated!")
            diamondManagement()
        }

        button("VIEW LEADERBOARD") {
            diamondLeaderboard()
        }

        button("BACK") { ownerDashboard() }
    }

    // DIAMOND LEADERBOARD

    private fun diamondLeaderboard() {
        showScreen("🏆 DIAMOND LEADERBOARD")

        val ranking = members().sortedWith(
            compareByDescending<List<String>> {
                it[6].toIntOrNull() ?: 0
            }.thenBy {
                it[2].lowercase()
            }
        )

        if (ranking.isEmpty()) {
            addInfo("No members found")
        }

        ranking.forEachIndexed { index, member ->
            val medal = when (index) {
                0 -> "🥇"
                1 -> "🥈"
                2 -> "🥉"
                else -> "🏅"
            }

            addInfo(
                "$medal RANK #${index + 1}\n" +
                "👤 ${member[2]}\n" +
                "💎 ${member[6]} Diamonds"
            )
        }

        button("BACK") {
            if (currentMember.isNotEmpty()) {
                val member = members().find {
                    it[1] == currentMember
                }

                if (member != null) {
                    memberDashboard(member[2])
                } else {
                    currentMember = ""
                    loginScreen()
                }
            } else {
                ownerDashboard()
         
