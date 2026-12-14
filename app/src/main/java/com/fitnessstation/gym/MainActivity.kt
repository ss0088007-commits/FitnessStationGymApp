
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
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.ScaleAnimation
import android.view.animation.Animation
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

    private val bg = Color.rgb(5, 12, 10)
    private val card = Color.rgb(16, 30, 24)
    private val green = Color.rgb(0, 230, 118)
    private val neon = Color.rgb(105, 255, 170)
    private val white = Color.WHITE
    private val muted = Color.rgb(170, 195, 180)
    private val red = Color.rgb(255, 75, 75)
    private val gold = Color.rgb(255, 205, 65)

    private lateinit var root: LinearLayout
    private var currentMember = ""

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

        splashScreen()
    }

    // =========================
    // SPLASH SCREEN
    // =========================

    private fun splashScreen() {
        showScreen("")

        val logo = TextView(this).apply {
            text = "🏋️"
            textSize = 75f
            gravity = Gravity.CENTER
            setTextColor(green)
        }

        root.addView(
            logo,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 150
            )
        )

        val name = TextView(this).apply {
            text = "FITNESS STATION GYM"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(neon)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }

        root.addView(name)

        addInfo("ELITE BEAST PREMIUM EDITION")
        addInfo("TRAIN HARD • STAY STRONG")

        logo.alpha = 0f
        logo.scaleX = 0.5f
        logo.scaleY = 0.5f

        logo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(900)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        root.postDelayed({
            if (prefs.getString("owner_pin", null) == null) {
                setupPinScreen()
            } else {
                loginScreen()
            }
        }, 1500)
    }

    // =========================
    // UI DESIGN
    // =========================

    private fun background(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.rgb(3, 10, 7),
                Color.rgb(10, 28, 18),
                Color.rgb(4, 12, 9)
            )
        )
    }

    private fun panel(stroke: Int = green): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 25f
            setColor(card)
            setStroke(2, stroke)
        }
    }

    private fun layout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 20, 18, 28)
            background = background()
        }
    }

    private fun showScreen(header: String) {
        root = layout()

        if (header.isNotEmpty()) {
            root.addView(title(header))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        setContentView(scroll)

        root.alpha = 0f
        root.translationY = 20f

        root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(350)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    private fun title(value: String): TextView {
        return TextView(this).apply {
            text = value
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(neon)
            typeface = Typeface.create(
                "sans-serif-black", Typeface.BOLD
            )
            setPadding(15, 25, 15, 25)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(17, 55, 35),
                    Color.rgb(10, 30, 20)
                )
            ).apply {
                cornerRadius = 26f
                setStroke(2, green)
            }
            elevation = 12f

            val p = LinearLayout.LayoutParams(
                -1, -2
            )
            p.setMargins(0, 5, 0, 15)
            layoutParams = p
        }
    }

    private fun spacing(h: Int = 8) {
        root.addView(View(this), LinearLayout.LayoutParams(-1, h))
    }

    private fun addInfo(value: String) {
        val t = TextView(this).apply {
            text = value
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.create(
                "sans-serif-medium", Typeface.NORMAL
            )
            setPadding(16, 18, 16, 18)
            background = panel()
            elevation = 7f
        }

        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, 6, 0, 8)
        root.addView(t, p)
    }

    private fun button(value: String, action: () -> Unit) {
        val b = TextView(this).apply {
            text = value
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.create(
                "sans-serif-black", Typeface.BOLD
            )
            setPadding(16, 18, 16, 18)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.rgb(0, 230, 118),
                    Color.rgb(105, 255, 170)
                )
            ).apply {
                cornerRadius = 23f
            }
            elevation = 10f
            isClickable = true
            isFocusable = true

            setOnClickListener {
                val a = ScaleAnimation(
                    1f, 0.96f, 1f, 0.96f,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f
                )
                a.duration = 100
                a.repeatCount = 1
                a.repeatMode = Animation.REVERSE
                startAnimation(a)
                action()
            }
        }

        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, 7, 0, 7)
        root.addView(b, p)
    }

    private fun field(
        hint: String,
        number: Boolean = false
    ): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            textSize = 16f
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(16, 14, 16, 14)
            inputType = if (number) {
                InputType.TYPE_CLASS_NUMBER
            } else {
                InputType.TYPE_CLASS_TEXT
            }
            background = panel()
        }

        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, 7, 0, 9)
        root.addView(e, p)
        return e
    }

    private fun spinner(items: List<String>): Spinner {
        val s = Spinner(this)
        s.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            items
        )
        s.background = panel()

        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, 7, 0, 9)
        root.addView(s, p)
        return s
    }

    private fun msg(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    }

    private fun hash(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    // =========================
    // OWNER PIN
    // =========================

    private fun setupPinScreen() {
        showScreen("CREATE OWNER PIN")
        addInfo("🔐 OWNER SECURITY")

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

    private fun loginScreen() {
        showScreen("")

        val heading = title(
            "🏆 FITNESS STATION GYM\n\nELITE BEAST\nUNLEASH YOUR BEAST"
        )
        root.addView(heading)

        addInfo("💚 TRAIN HARD • STAY STRONG")

        var taps = 0
        heading.setOnClickListener {
            taps++
            if (taps >= 5) {
                taps = 0
                ownerLoginScreen()
            }
        }

        button("👤 MEMBER LOGIN") {
            memberLogin()
        }

        addInfo("PREMIUM FITNESS EXPERIENCE")
    }

    private fun ownerLoginScreen() {
        showScreen("OWNER LOGIN")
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

        button("BACK") { loginScreen() }
    }

    // =========================
    // MEMBER DATA
    // =========================

    private fun members(): List<MutableList<String>> {
        return (prefs.getString("members", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .map { line ->
                val row = line.split("|").toMutableList()
                while (row.size < 7) row.add("0")
                row
            }
    }

    private fun saveMembers(list: List<List<String>>) {
        val data = list.joinToString("\n") { row ->
            val copy = row.toMutableList()
            while (copy.size < 7) copy.add("0")
            copy.joinToString("|")
        }
        prefs.edit().putString("members", data).apply()
    }

    // =========================
    // OWNER DASHBOARD
    // =========================

    private fun ownerDashboard() {
        showScreen("")

        addInfo("🏆 FITNESS STATION GYM")
        addInfo("👑 OWNER CONTROL CENTER")
        addInfo("💚 ELITE BEAST PREMIUM")

        addInfo(
            "TOTAL MEMBERS: ${members().size}\n" +
            "TOTAL DIAMONDS: ${members().sumOf { it[6].toIntOrNull() ?: 0 }}"
        )

        button("➕ ADD MEMBER") { addMember() }
        button("👥 ALL MEMBERS") { memberList() }
        button("🔍 SEARCH MEMBER") { searchMember() }
        button("✏️ EDIT MEMBER") { editMember() }
        button("🗑️ DELETE MEMBER") { deleteMember() }
        button("📅 MEMBERSHIP EXPIRY") { expiryMembers() }

        button("💎 DIAMOND MANAGEMENT") {
            diamondManagement()
        }

        button("🏆 DIAMOND LEADERBOARD") {
            diamondLeaderboard()
        }

        button("📋 MANUAL ATTENDANCE") {
            manualAttendance()
        }

        button("📷 SCAN QR ATTENDANCE") {
            scanQr("")
        }

        button("📊 ATTENDANCE HISTORY") { history() }
        button("📆 ATTENDANCE CALENDAR") { attendanceCalendar() }

        button("🏋️ WORKOUT LIBRARY") { workoutLibrary() }
        button("🎵 ONLINE YOUTUBE MUSIC") { youtubeMusic() }

        button("👨‍🏫 TRAINER MANAGEMENT") {
            trainerManagement()
        }

        button("💾 BACKUP DATA") { createBackup() }
        button("♻️ RESTORE DATA") { restoreBackup() }

        button("🚪 LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    // =========================
    // ADD MEMBER
    // =========================

    private fun addMember() {
        showScreen("ADD NEW MEMBER")

        val name = field("Member name")
        val mobile = field("10 digit mobile number", true)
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
                msg("Mobile number already registered")
                return@button
            }

            val record = mutableListOf(
                System.currentTimeMillis().toString(),
                m,
                n,
                plan.selectedItem.toString(),
                fee.text.toString(),
                status.selectedItem.toString(),
                "0"
            )

            saveMembers(members() + record)
            msg("Member saved successfully")
            ownerDashboard()
        }

        button("BACK") { ownerDashboard() }
    }

    // =========================
    // ALL MEMBERS
    // =========================

    private fun memberList() {
        showScreen("ALL MEMBERS")

        val list = members()
        if (list.isEmpty()) addInfo("No members added")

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

    // =========================
    // SEARCH MEMBER
    // =========================

    private fun searchMember() {
        showScreen("SEARCH MEMBER")
        val query = field("Name or mobile number")

        button("SEARCH") {
            val q = query.text.toString().trim().lowercase()
            val results = members().filter {
                it[1].contains(q) || it[2].lowercase().contains(q)
            }

            if (q.isEmpty() || results.isEmpty()) {
                msg("Member nahi mila")
            } else {
                results.forEach {
                    addInfo("${it[2]}\n${it[1]}\n${it[3]}\nDiamonds: ${it[6]}")
                }
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // =========================
    // EDIT MEMBER
    // =========================

    private fun editMember() {
        showScreen("EDIT MEMBER")
        val mobile = field("Member mobile number", true)

        button("FIND MEMBER") {
            val list = members()
            val index = list.indexOfFirst {
                it[1] == mobile.text.toString().trim()
            }

            if (index < 0) {
                msg("Member nahi mila")
                return@button
            }

            val old = list[index]
            showScreen("UPDATE MEMBER")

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
                if (name.text.toString().trim().isEmpty()) {
                    msg("Name required")
                    return@button
                }

                val updated = list.toMutableList()
                updated[index] = old.toMutableList().apply {
                    this[2] = name.text.toString().trim()
                    this[3] = plan.selectedItem.toString()
                    this[4] = fee.text.toString()
                    this[5] = status.selectedItem.toString()
                }

                saveMembers(updated)
                msg("Member updated")
                ownerDashboard()
            }

            button("BACK") { ownerDashboard() }
        }

        button("BACK") { ownerDashboard() }
    }

    // =========================
    // DELETE MEMBER
    // =========================

    private fun deleteMember() {
        showScreen("DELETE MEMBER")
        val mobile = field("Member mobile number", true)

        button("DELETE") {
            val list = members().toMutableList()
            val member = list.find {
                it[1] == mobile.text.toString().trim()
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

    // =========================
    // MEMBERSHIP EXPIRY
    // =========================

    private fun expiryMembers() {
        showScreen("MEMBERSHIP EXPIRY")

        val today = Calendar.getInstance()

        members().forEach { member ->
            val months = when (member[3]) {
                "3 Months" -> 3
                "6 Months" -> 6
                "12 Months" -> 12
                else -> 1
            }

            val expiry = Calendar.getInstance()
            expiry.timeInMillis =
                member[0].toLongOrNull() ?: System.currentTimeMillis()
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
                "dd-MM-yyyy", Locale.US
            ).format(expiry.time)

            addInfo(
                "${member[2]}\nExpiry: $date\n$status"
            )
        }

        button("BACK") { ownerDashboard() }
    }

    // =========================
    // DIAMONDS
    // =========================

    private fun diamondManagement() {
        showScreen("DIAMOND MANAGEMENT")

        val mobile = field("Member mobile number", true)
        val amount = field("Diamond amount", true)
        val action = spinner(
            listOf("ADD DIAMONDS", "DEDUCT DIAMONDS")
        )

        button("UPDATE DIAMONDS") {
            val list = members()
            val index = list.indexOfFirst {
                it[1] == mobile.text.toString().trim()
            }
            val value = amount.text.toString().toIntOrNull()

            if (index < 0) {
                msg("Member nahi mila")
                return@button
            }

            if (value == null || value <= 0) {
                msg("Valid amount bharo")
                return@button
            }

            val updated = list.map { it.toMutableList() }.toMutableList()
            val old = updated[index][6].toIntOrNull() ?: 0

            if (action.selectedItemPosition == 0) {
                if (old > Int.MAX_VALUE - value) {
                    msg("Diamond limit exceeded")
                    return@button
                }
                updated[index][6] = (old + value).toString()
            } else {
                if (value > old) {
                    msg("Insufficient Diamonds")
                    return@button
                }
                updated[index][6] = (old - value).toString()
            }

            saveMembers(updated)
            msg("Diamond balance updated")
            diamondManagement()
        }

        button("VIEW LEADERBOARD") { diamondLeaderboard() }
        button("BACK") { ownerDashboard() }
    }

    private fun diamondLeaderboard() {
        showScreen("💎 DIAMOND LEADERBOARD")

        val ranking = members().sortedWith(
            compareByDescending<MutableList<String>> {
                it[6].toIntOrNull() ?: 0
            }.thenBy { it[2].lowercase() }
        )

        if (ranking.isEmpty()) addInfo("No members found")

        ranking.forEachIndexed { index, member ->
            val medal = when (index) {
                0 -> "🥇"
                1 -> "🥈"
                2 -> "🥉"
                else -> "🏅"
            }

            addInfo(
                "$medal RANK #${index + 1}\n" +
                "${member[2]}\n" +
                "💎 ${member[6]} Diamonds"
            )
        }

        button("BACK") {
            if (currentMember.isNotEmpty()) {
                val member = members().find {
                    it[1] == currentMember
                }
                if (member != null) memberDashboard(member[2])
                else loginScreen()
            } else ownerDashboard()
        }
    }

    // =========================
    // MEMBER LOGIN
    // =========================

    private fun memberLogin() {
        showScreen("MEMBER LOGIN")
        val mobile = field("Registered mobile number", true)

        button("LOGIN") {
            val number = mobile.text.toString().trim()
            val member = members().find { it[1] == number }

            if (number.length != 10 || member == null) {
                msg("Member nahi mila")
            } else {
                currentMember = number
                memberDashboard(member[2])
            }
        }

        button("BACK") { loginScreen() }
    }

    // =========================
    // MEMBER DASHBOARD
    // =========================

    private fun memberDashboard(name: String) {
        val member = members().find {
            it[1] == currentMember
        }

        if (member == null) {
            currentMember = ""
            loginScreen()
            return
        }

        showScreen("")

        addInfo("🏆 FITNESS STATION GYM")
        addInfo("WELCOME ${name.uppercase()}")
        addInfo("💎 ${member[6]} DIAMONDS")
        addInfo("📅 MEMBERSHIP: ${member[3]}")
        addInfo("💰 PAYMENT: ${member[5]}")

        button("💎 DIAMOND LEADERBOARD") {
            diamondLeaderboard()
        }

        button("📷 SCAN QR ATTENDANCE") {
            scanQr(currentMember)
        }

        button("📋 MY ATTENDANCE HISTORY") {
            memberHistory()
        }

        button("📆 MY ATTENDANCE CALENDAR") {
            attendanceCalendar()
        }

        button("🏋️ WORKOUT LIBRARY") {
            workoutLibrary()
        }

        button("🎵 YOUTUBE MUSIC") {
            youtubeMusic()
        }

        button("🚪 LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    // =========================
    // ATTENDANCE
    // =========================

    private fun attendance(): List<List<String>> {
        return (prefs.getString("attendance", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .map { it.split("|") }
    }

    private fun saveAttendance(list: List<List<String>>) {
        prefs.edit().putString(
            "attendance",
            list.joinToString("\n") { it.joinToString("|") }
        ).apply()
    }

    private fun markAttendance(mobile: String, method: String) {
        val member = members().find { it[1] == mobile }

        if (member == null) {
            msg("Member nahi mila")
            return
        }

        val today = SimpleDateFormat(
            "yyyyMMdd", Locale.US
        ).format(Date())

        val already = attendance().any {
            it.size >= 4 &&
            it[1] == mobile &&
            SimpleDateFormat(
                "yyyyMMdd", Locale.US
            ).format(Date(it[0].toLongOrNull() ?: 0L)) == today
        }

        if (already) {
            msg("Aaj ki attendance already marked hai")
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

    private fun manualAttendance() {
        showScreen("MANUAL ATTENDANCE")
        val mobile = field("Member mobile number", true)

        button("MARK ATTENDANCE") {
            val number = mobile.text.toString().trim()
            if (number.length != 10) {
                msg("10 digit mobile number bharo")
                return@button
            }
            markAttendance(number, "Manual")
            ownerDashboard()
        }

        button("BACK") { ownerDashboard() }
    }

    private fun scanQr(memberMobile: String) {
        GmsBarcodeScanning.getClient(this)
            .startScan()
            .addOnSuccessListener { barcode ->
                if (barcode.rawValue != GYM_QR) {
                    msg("Invalid Gym QR Code")
                    return@addOnSuccessListener
                }

                if (memberMobile.isNotEmpty()) {
                    markAttendance(memberMobile, "QR")
                    val member = members().find {
                        it[1] == memberMobile
                    }
                    if (member != null) memberDashboard(member[2])
                } else {
                    val input = EditText(this).apply {
                        hint = "Member mobile number"
                        inputType = InputType.TYPE_CLASS_NUMBER
                    }

                    AlertDialog.Builder(this)
                        .setTitle("QR Verified")
                        .setView(input)
                        .setNegativeButton("CANCEL", null)
                        .setPositiveButton("MARK") { _, _ ->
                            val number = input.text.toString().trim()
                            if (number.length == 10) {
                                markAttendance(number, "QR")
                            } else msg("Invalid mobile number")
                        }
                        .show()
                }
            }
            .addOnFailureListener {
                msg("QR scanning failed: ${it.message}")
            }
    }

    private fun history() {
        showScreen("ATTENDANCE HISTORY")

        val records = attendance().sortedByDescending {
            it[0].toLongOrNull() ?: 0L
        }

        if (records.isEmpty()) addInfo("No records found")

        records.forEach {
            if (it.size >= 4) {
                val date = SimpleDateFormat(
                    "dd-MM-yyyy hh:mm a", Locale.getDefault()
                ).format(Date(it[0].toLongOrNull() ?: 0L))

                addInfo(
                    "${it[2]}\n${it[1]}\n$date\n${it[3]}"
                )
            }
        }

        button("BACK") { ownerDashboard() }
    }

    private fun memberHistory() {
        showScreen("MY ATTENDANCE")

        val records = attendance()
            .filter { it.size >= 4 && it[1] == currentMember }
            .sortedByDescending { it[0].toLongOrNull() ?: 0L }

        if (records.isEmpty()) addInfo("No attendance found")

        records.forEach {
            val date = SimpleDateFormat(
                "dd-MM-yyyy hh:mm a", Locale.getDefault()
            ).format(Date(it[0].toLongOrNull() ?: 0L))
            addInfo("$date\n${it[3]}")
        }

        button("BACK") {
            val member = members().find { it[1] == currentMember }
            if (member != null) memberDashboard(member[2])
            else loginScreen()
        }
    }

    // =========================
    // ATTENDANCE CALENDAR
    // =========================

    private fun attendanceCalendar() {
        showScreen("ATTENDANCE CALENDAR")

        addInfo("Select a date to view attendance")

        val calendar = CalendarView(this)
        calendar.setBackgroundColor(card)
        calendar.setOnDateChangeListener { _, year, month, day ->
            val selected = Calendar.getInstance()
            selected.set(year, month, day)

            val key = SimpleDateFormat(
                "yyyyMMdd", Locale.US
            ).format(selected.time)

            val records = attendance().filter {
                it.size >= 4 &&
                (currentMember.isEmpty() || it[1] == currentMember) &&
                SimpleDateFormat(
                    "yyyyMMdd", Locale.US
                ).format(Date(it[0].toLongOrNull() ?: 0L)) == key
            }

            val message = if (records.isEmpty()) {
                "No attendance on this date"
            } else {
                records.joinToString("\n\n") {
                    "${it[2]} - ${it[3]}"
                }
            }

            AlertDialog.Builder(this)
                .setTitle("Attendance")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show()
        }

        root.addView(
            calendar,
            LinearLayout.LayoutParams(-1, 330)
        )

        button("BACK") {
            if (currentMember.isNotEmpty()) {
                val m = members().find { it[1] == currentMember }
                if (m != null) memberDashboard(m[2])
                else loginScreen()
            } else ownerDashboard()
        }
    }

    // =========================
    // WORKOUT LIBRARY
    // =========================

    private fun workoutLibrary() {
        showScreen("WORKOUT LIBRARY")

        addInfo("💪 CHEST DAY\nBench Press - 4 x 8\nIncline Dumbbell Press - 3 x 12\nCable Fly - 3 x 12\nPush Ups - 3 x 15")

        addInfo("🏋️ BACK DAY\nLat Pulldown - 4 x 10\nBarbell Row - 4 x 8\nSeated Cable Row - 3 x 12\nDeadlift - 3 x 5")

        addInfo("🦵 LEG DAY\nSquats - 4 x 8\nLeg Press - 3 x 12\nLeg Curl - 3 x 12\nCalf Raises - 4 x 15")

        addInfo("💪 SHOULDER DAY\nOverhead Press - 4 x 8\nLateral Raises - 3 x 12\nFront Raises - 3 x 12\nReverse Fly - 3 x 12")

        addInfo("🔥 ARM DAY\nBarbell Curl - 3 x 10\nHammer Curl - 3 x 12\nTriceps Pushdown - 3 x 12\nClose Grip Push Ups - 3 x 12")

        addInfo("NOTE: Apni strength aur fitness level ke hisaab se weight choose karein. Zarurat par trainer ki guidance lein.")

        button("BACK") {
            if (currentMember.isNotEmpty()) {
                val m = members().find { it[1] == currentMember }
                if (m != null) memberDashboard(m[2])
                else loginScreen()
            } else ownerDashboard()
        }
    }

    // =========================
    // YOUTUBE ONLINE MUSIC
    // =========================

    private fun youtubeMusic() {
        val url = "https://www.youtube.com/results?search_query=gym+workout+motivation+music"

        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            msg("YouTube open nahi ho saka")
        }
    }

    // =========================
    // TRAINER MANAGEMENT
    // OWNER ONLY
    // =========================

    private fun trainers(): List<String> {
        return (prefs.getString("trainers", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
    }

    private fun saveTrainers(list: List<String>) {
        prefs.edit().putString(
            "trainers",
            list.joinToString("\n")
        ).apply()
    }

    private fun trainerManagement() {
        showScreen("TRAINER MANAGEMENT")

        addInfo("👑 OWNER CONTROLLED FEATURE")

        val list = trainers()

        if (list.isEmpty()) addInfo("No trainers added")

        list.forEachIndexed { index, trainer ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(8, 8, 8, 8)
                background = panel()
            }

            val name = TextView(this).apply {
                text = trainer
                textSize = 15f
                setTextColor(white)
                setPadding(10, 12, 10, 12)
            }

            val delete = Button(this).apply {
                text = "DELETE"
                setOnClickListener {
                    val updated = trainers().toMutableList()
                    updated.removeAt(index)
                    saveTrainers(updated)
                    trainerManagement()
                }
            }

            row.addView(
                name,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            row.addView(delete)

            root.addView(
                row,
                LinearLayout.LayoutParams(-1, -2)
            )
            spacing()
        }

        button("ADD TRAINER") {
            showScreen("ADD TRAINER")
            val name = field("Trainer name")
            val phone = field("Trainer mobile number", true)

            button("SAVE TRAINER") {
                val n = name.text.toString().trim()
                val p = phone.text.toString().trim()

                if (n.isEmpty() || p.length != 10) {
                    msg("Trainer name aur 10 digit number bharo")
                    return@button
                }

                saveTrainers(trainers() + "$n - $p")
                msg("Trainer added")
                trainerManagement()
            }

            button("BACK") { trainerManagement() }
        }

        button("BACK") { ownerDashboard() }
    }

    // =========================
    // QR INFO
    // =========================

    private fun qrInfo() {
        showScreen("QR ATTENDANCE INFO")
        addInfo("GYM QR TEXT\n\n$GYM_QR")
        button("SCAN QR") { scanQr("") }
        button("BACK") { ownerDashboard() }
    }

    // =========================
    // BACKUP
    // =========================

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

        if (resultCode != RESULT_OK || data?.data == null) return

        when (requestCode) {
            BACKUP_REQUEST -> saveBackupFile(data.data!!)
            RESTORE_REQUEST -> restoreBackupFile(data.data!!)
        }
    }

    private fun saveBackupFile(uri: Uri) {
        try {
            val backup = JSONObject()
            backup.put("app", "FITNESS_STATION_GYM_BACKUP")
            backup.put("version", 2)
            backup.put("data", JSONObject(prefs.all))

            contentResolver.openOutputStream(uri)?.use {
                it.write(backup.toString(2).toByteArray())
            } ?: throw Exception("File open nahi hui")

            msg("Backup saved successfully")
        } catch (e: Exception) {
            msg("Backup failed: ${e.message}")
        }
    }

    private fun restoreBackupFile(uri: Uri) {
        try {
            val text = contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: throw Exception("File read nahi hui")

            val backup = JSONObject(text)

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
                throw Exception("Required data missing")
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
            msg("Restore successful")
            loginScreen()

        } catch (e: Exception) {
            msg("Restore failed: ${e.message}")
        }
    }
}
