
package com.fitnessstation.gym

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.animation.ScaleAnimation
import android.view.animation.Animation
import android.view.animation.AccelerateDecelerateInterpolator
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

    private val black = Color.rgb(7, 10, 22)
    private val card = Color.rgb(23, 29, 49)
    private val white = Color.WHITE
    private val muted = Color.rgb(165, 180, 205)
    private val blue = Color.rgb(45, 135, 255)
    private val purple = Color.rgb(135, 75, 255)
    private val cyan = Color.rgb(50, 220, 255)
    private val red = Color.rgb(255, 65, 110)
    private val gold = Color.rgb(190, 210, 255)

    private var currentMember = ""
    private lateinit var root: LinearLayout

    companion object {
        private const val GYM_QR = "FITNESS_STATION_GYM_CHECKIN"
        private const val BACKUP_REQUEST = 101
        private const val RESTORE_REQUEST = 102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (prefs.getString("attendance", null) == null) {
            prefs.edit().putString("attendance", "").apply()
        }

        if (prefs.getString("owner_pin", null) == null) {
            setupPinScreen()
        } else {
            loginScreen()
        }
    }

    // ==============================
    // ULTRA MODERN GLASS UI
    // ==============================

    private fun makeBackground(
        color: Int,
        stroke: Int = blue
    ): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 26f
            setColor(color)
            setStroke(2, stroke)
        }
    }

    private fun gradientBackground(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.rgb(7, 10, 25),
                Color.rgb(16, 20, 42),
                Color.rgb(9, 12, 28)
            )
        ).apply {
            cornerRadius = 0f
        }
    }

    private fun layout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 22, 20, 28)
            background = gradientBackground()
        }
    }

    private fun addSpacing(height: Int = 8) {
        root.addView(View(this), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            height
        ))
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 20f
            setTextColor(white)
            typeface = Typeface.create(
                "sans-serif-black",
                Typeface.BOLD
            )
            gravity = Gravity.CENTER
            setPadding(18, 23, 18, 23)

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(30, 48, 85),
                    Color.rgb(32, 27, 68)
                )
            ).apply {
                cornerRadius = 26f
                setStroke(2, blue)
            }

            elevation = 12f

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 8, 0, 15)
            layoutParams = params
        }
    }

    private fun animatePress(view: View) {
        val animation = ScaleAnimation(
            1f, 0.96f,
            1f, 0.96f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        )
        animation.duration = 100
        animation.repeatCount = 1
        animation.repeatMode = Animation.REVERSE
        view.startAnimation(animation)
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
            setPadding(18, 19, 18, 19)

            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.rgb(28, 75, 145),
                    Color.rgb(82, 48, 155)
                )
            ).apply {
                cornerRadius = 24f
                setStroke(2, cyan)
            }

            elevation = 12f
            isClickable = true
            isFocusable = true

            setOnClickListener {
                animatePress(this)
                action()
            }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 8, 0, 8)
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
            setPadding(18, 16, 18, 16)

            inputType = if (number) {
                InputType.TYPE_CLASS_NUMBER
            } else {
                InputType.TYPE_CLASS_TEXT
            }

            background = makeBackground(
                Color.rgb(24, 31, 52),
                blue
            )

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 8, 0, 10)
            root.addView(this, params)
        }
    }

    private fun showScreen(header: String) {
        root = layout()

        if (header.isNotEmpty()) {
            root.addView(title(header))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(black)
            addView(root)
        }

        setContentView(scroll)

        root.alpha = 0f
        root.translationY = 25f

        root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(350)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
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
        val info = TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(white)
            typeface = Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL
            )
            gravity = Gravity.CENTER
            setPadding(18, 19, 18, 19)

            background = makeBackground(
                Color.rgb(22, 29, 48),
                purple
            )

            elevation = 8f
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 7, 0, 9)
        root.addView(info, params)
    }

    private fun spinner(items: List<String>): Spinner {
        return Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                items
            )
            background = makeBackground(
                Color.rgb(24, 31, 52),
                blue
            )
            root.addView(this)
        }
    }

    // ==============================
    // OWNER PIN SETUP
    // ==============================

    private fun setupPinScreen() {
        showScreen("🏆 FITNESS STATION GYM\nCREATE OWNER PIN")
        addInfo("🔐 SECURE OWNER ACCESS")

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

    // ==============================
    // LOGIN SCREEN
    // ==============================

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

    // ==============================
    // OWNER DASHBOARD
    // ==============================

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

        button("SCAN QR ATTENDANCE") {
            scanQr("")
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

    // ==============================
    // MEMBER DATA
    // ==============================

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

    // ==============================
    // ADD MEMBER
    // ==============================

    private fun addMember() {
        showScreen("👤 ADD NEW MEMBER")

        val name = field("Member name")
        val mobile = field("Mobile number", true)

        val plan = spinner(
            listOf("1 Month", "3 Months", "6 Months", "12 Months")
        )

        val fee = field("Membership fee", true)
        val status = spinner(listOf("Paid", "Pending"))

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

    // ==============================
    // ALL MEMBERS
    // ==============================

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

    // ==============================
    // SEARCH MEMBER
    // ==============================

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

    // ==============================
    // EDIT MEMBER
    // ==============================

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

    // ==============================
    // DELETE MEMBER
    // ==============================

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

    // ==============================
    // MEMBERSHIP EXPIRY
    // ==============================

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

    // ==============================
    // DIAMOND MANAGEMENT
    // ==============================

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

    // ==============================
    // DIAMOND LEADERBOARD
    // ==============================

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
            }
        }
    }

    // ==============================
    // MEMBER LOGIN
    // ==============================

    private fun memberLogin() {
        showScreen("🔐 MEMBER LOGIN")

        val mobile = field(
            "Registered 10 digit mobile number",
            true
        )

        button("LOGIN") {

            val number = mobile.text.toString().trim()

            val member = members().find {
                it[1] == number
            }

            if (number.length != 10 || member == null) {
                msg("Member nahi mila. Mobile number check karo.")
            } else {
                currentMember = number
                memberDashboard(member[2])
            }
        }

        button("BACK") { loginScreen() }
    }

    // ==============================
    // MEMBER DASHBOARD
    // ==============================

    private fun memberDashboard(name: String) {
        showScreen("")

        val member = members().find {
            it[1] == currentMember
        }

        if (member == null) {
            currentMember = ""
            loginScreen()
            return
        }

        addInfo("🏆 FITNESS STATION GYM")
        addInfo("WELCOME, ${name.uppercase()}")
        addInfo("💎 ${member[6]} DIAMONDS")
        addInfo("📅 MEMBERSHIP: ${member[3]}")
        addInfo("💰 PAYMENT: ${member[5]}")

        button("DIAMOND LEADERBOARD") {
            diamondLeaderboard()
        }

        button("SCAN QR ATTENDANCE") {
            scanQr(currentMember)
        }

        button("MY ATTENDANCE HISTORY") {
            memberHistory()
        }

        button("LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    // ==============================
    // ATTENDANCE DATA
    // ==============================

    private fun attendance(): List<List<String>> {
        return (prefs.getString("attendance", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .map { it.split("|") }
    }

    private fun saveAttendance(list: List<List<String>>) {
        val data = list.joinToString("\n") {
            it.joinToString("|")
        }

        prefs.edit().putString("attendance", data).apply()
    }

    private fun markAttendance(
        mobile: String,
        method: String
    ) {
        val member = members().find {
            it[1] == mobile
        }

        if (member == null) {
            msg("Member nahi mila")
            return
        }

        val today = SimpleDateFormat(
            "yyyyMMdd",
            Locale.US
        ).format(Date())

        val alreadyMarked = attendance().any { record ->

            record.size >= 4 &&
            record[1] == mobile &&
            SimpleDateFormat(
                "yyyyMMdd",
                Locale.US
            ).format(
                Date(record[0].toLongOrNull() ?: 0L)
            ) == today
        }

        if (alreadyMarked) {
            msg("Aaj ki attendance pehle se marked hai")
            return
        }

        val record = listOf(
            System.currentTimeMillis().toString(),
            mobile,
            member[2],
            method
        )

        saveAttendance(attendance() + listOf(record))
        msg("Attendance marked successfully!")
    }

    // ==============================
    // MANUAL ATTENDANCE
    // ==============================

    private fun manualAttendance() {
        showScreen("📋 MANUAL ATTENDANCE")

        val mobile = field("Member mobile number", true)

        button("MARK ATTENDANCE") {

            val number = mobile.text.toString().trim()

            if (number.length != 10) {
                msg("Valid 10 digit mobile number bharo")
                return@button
            }

            markAttendance(number, "Manual")
            ownerDashboard()
        }

        button("BACK") { ownerDashboard() }
    }

    // ==============================
    // QR SCANNER
    // ==============================

    private fun scanQr(memberMobile: String) {

        GmsBarcodeScanning.getClient(this)
            .startScan()
            .addOnSuccessListener { barcode ->

                val value = barcode.rawValue

                if (value != GYM_QR) {
                    msg("Invalid Gym QR Code")
                    return@addOnSuccessListener
                }

                if (memberMobile.isNotEmpty()) {

                    markAttendance(memberMobile, "QR")

                    val member = members().find {
                        it[1] == memberMobile
                    }

                    if (member != null) {
                        memberDashboard(member[2])
                    }

                } else {

                    val input = EditText(this).apply {
                        hint = "Member mobile number"
                        inputType = InputType.TYPE_CLASS_NUMBER
                    }

                    AlertDialog.Builder(this)
                        .setTitle("QR Verified")
                        .setMessage("Enter member mobile number")
                        .setView(input)
                        .setNegativeButton("CANCEL", null)
                        .setPositiveButton("MARK") { _, _ ->

                            val number = input.text.toString().trim()

                            if (number.length == 10) {
                                markAttendance(number, "QR")
                            } else {
                                msg("Invalid mobile number")
                            }
                        }
                        .show()
                }
            }
            .addOnFailureListener {
                msg("QR scanning failed: ${it.message}")
            }
    }

    // ==============================
    // ATTENDANCE HISTORY
    // ==============================

    private fun history() {
        showScreen("📋 ATTENDANCE HISTORY")

        val records = attendance().sortedByDescending {
            it[0].toLongOrNull() ?: 0L
        }

        if (records.isEmpty()) {
            addInfo("No attendance records found")
        }

        records.forEach { record ->

            if (record.size >= 4) {

                val date = SimpleDateFormat(
                    "dd-MM-yyyy  hh:mm a",
                    Locale.getDefault()
                ).format(
                    Date(record[0].toLongOrNull() ?: 0L)
                )

                addInfo(
                    "👤 ${record[2]}\n" +
                    "📱 ${record[1]}\n" +
                    "📅 $date\n" +
                    "METHOD: ${record[3]}"
                )
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // ==============================
    // MEMBER ATTENDANCE HISTORY
    // ==============================

    private fun memberHistory() {
        showScreen("📋 MY ATTENDANCE")

        val records = attendance()
            .filter {
                it.size >= 4 && it[1] == currentMember
            }
            .sortedByDescending {
                it[0].toLongOrNull() ?: 0L
            }

        if (records.isEmpty()) {
            addInfo("No attendance records found")
        }

        records.forEach { record ->

            val date = SimpleDateFormat(
                "dd-MM-yyyy  hh:mm a",
                Locale.getDefault()
            ).format(
                Date(record[0].toLongOrNull() ?: 0L)
            )

            addInfo(
                "📅 $date\n" +
                "METHOD: ${record[3]}"
            )
        }

        button("BACK") {

            val member = members().find {
                it[1] == currentMember
            }

            if (member != null) {
                memberDashboard(member[2])
            } else {
                currentMember = ""
                loginScreen()
            }
        }
    }

    // ==============================
    // QR INFORMATION
    // ==============================

    private fun qrInfo() {
        showScreen("📷 QR ATTENDANCE INFO")

        addInfo(
            "GYM QR CODE TEXT\n\n" +
            "$GYM_QR\n\n" +
            "Is exact text ka QR code use karein."
        )

        button("SCAN QR") {
            scanQr("")
        }

        button("BACK") { ownerDashboard() }
    }

    // ==============================
    // BACKUP
    // ==============================

    private fun createBackup() {

        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"

            putExtra(
                Intent.EXTRA_TITLE,
                "FitnessStationGym_Backup.json"
            )
        }

        startActivityForResult(intent, BACKUP_REQUEST)
    }

    // ==============================
    // RESTORE
    // ==============================

    private fun restoreBackup() {

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }

        startActivityForResult(intent, RESTORE_REQUEST)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data?.data == null) {
            return
        }

        val uri = data.data!!

        when (requestCode) {
            BACKUP_REQUEST -> saveBackupFile(uri)
            RESTORE_REQUEST -> restoreBackupFile(uri)
        }
    }

    private fun saveBackupFile(uri: Uri) {
        try {
            val backup = JSONObject()

            backup.put(
                "app",
                "FITNESS_STATION_GYM_BACKUP"
            )

            backup.put("version", 1)
            backup.put("data", JSONObject(prefs.all))

            contentResolver.openOutputStream(uri)?.use { output ->
                output.write(backup.toString(2).toByteArray())
                output.flush()
            } ?: run {
                msg("Backup file open nahi hui")
                return
            }

            msg("Backup saved successfully!")

        } catch (e: Exception) {
            msg("Backup failed: ${e.message}")
        }
    }

    private fun restoreBackupFile(uri: Uri) {
        try {

            val jsonText = contentResolver
                .openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: throw Exception("File read nahi hui")

            val backup = JSONObject(jsonText)

            if (backup.optString("app") !=
                "FITNESS_STATION_GYM_BACKUP"
            ) {
                throw Exception("Invalid backup file")
            }

            val data = backup.optJSONObject("data")
                ?: throw Exception("Backup data missing")

            if (!data.has("owner_pin") ||
                !data.has("members") ||
                !data.has("attendance")
            ) {
                throw Exception("Required backup data missing")
            }

            val editor = prefs.edit()
            editor.clear()

            val keys = data.keys()

            while (keys.hasNext()) {

                val key = keys.next()
                val value = data.opt(key)

                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())

                    is org.json.JSONArray -> {
                        val set = mutableSetOf<String>()

                        for (i in 0 until value.length()) {
                            set.add(value.optString(i))
                        }

                        editor.putStringSet(key, set)
                    }
                }
            }

            editor.apply()

            currentMember = ""
            msg("Restore successful! App data restored.")
            loginScreen()

        } catch (e: Exception) {
            msg("Restore failed: ${e.message}")
        }
    }
}
