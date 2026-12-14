package com.fitnessstation.gym

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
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

    private val red = Color.rgb(190, 20, 35)
    private val black = Color.rgb(18, 18, 18)
    private val white = Color.WHITE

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

    // BASIC UI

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
            textSize = 21f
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

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 7, 0, 7)
        root.addView(b, params)
    }

    private fun field(
        hint: String,
        number: Boolean = false
    ): EditText {
        return EditText(this).apply {
            this.hint = hint
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)

            inputType = if (number) {
                InputType.TYPE_CLASS_NUMBER
            } else {
                InputType.TYPE_CLASS_TEXT
            }

            root.addView(this)
        }
    }

    private fun showScreen(header: String) {
        root = layout()

        if (header.isNotEmpty()) {
            root.addView(title(header))
        }

        setContentView(ScrollView(this).apply {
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

    // OWNER PIN SETUP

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

    // HIDDEN OWNER LOGIN

    private fun loginScreen() {
        showScreen("")

        val heading = title(
            "FITNESS STATION GYM\nUNLEASH YOUR BEAST"
        )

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

    // OWNER DASHBOARD

    private fun ownerDashboard() {
        showScreen("")

        root.addView(title("FITNESS STATION GYM"))
        root.addView(title("OWNER DASHBOARD"))
        root.addView(title("UNLEASH YOUR BEAST"))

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
        showScreen("ALL MEMBERS")

        val list = members()

        if (list.isEmpty()) {
            root.addView(title("No members added"))
        }

        list.forEach {
            root.addView(
                title(
                    "${it[2]}\n${it[1]}\n${it[3]}" +
                    "\nFee: ${it[4]} | ${it[5]}" +
                    "\nDiamonds: ${it[6]}"
                )
            )
        }

        button("BACK") { ownerDashboard() }
    }

    // SEARCH MEMBER

    private fun searchMember() {
        showScreen("SEARCH MEMBER")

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
                    root.addView(
                        title(
                            "${it[2]}\n${it[1]}\n${it[3]}" +
                            "\nFee: ${it[4]} | ${it[5]}" +
                            "\nDiamonds: ${it[6]}"
                        )
                    )
                }
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // EDIT MEMBER

    private fun editMember() {
        showScreen("EDIT MEMBER")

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

            showScreen("UPDATE MEMBER")

            val name = field("Member name")
            name.setText(old[2])

            val fee = field("Membership fee", true)
            fee.setText(old[4])

            val plans = listOf(
                "1 Month", "3 Months", "6 Months", "12 Months"
            )

            val plan = Spinner(this)
            plan.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                plans
            )
            plan.setSelection(plans.indexOf(old[3]).coerceAtLeast(0))
            root.addView(plan)

            val status = Spinner(this)
            status.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("Paid", "Pending")
            )
            status.setSelection(
                if (old[5] == "Pending") 1 else 0
            )
            root.addView(status)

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
        showScreen("DELETE MEMBER")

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
        showScreen("MEMBERSHIP EXPIRY")

        val today = Calendar.getInstance()
        val list = members()

        if (list.isEmpty()) {
            root.addView(title("No members found"))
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

            root.addView(
                title(
                    "${member[2]}\n${member[1]}" +
                    "\nExpiry: $date\n$status"
                )
            )
        }

        button("BACK") { ownerDashboard() }
    }

    // DIAMOND MANAGEMENT

    private fun diamondManagement() {
        showScreen("DIAMOND MANAGEMENT")

        val mobile = field("Member mobile number", true)
        val amount = field("Diamond amount", true)

        val action = Spinner(this)
        action.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("ADD DIAMONDS", "DEDUCT DIAMONDS")
        )
        root.addView(action)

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
        showScreen("DIAMOND LEADERBOARD")

        val ranking = members().sortedWith(
            compareByDescending<List<String>> {
                it[6].toIntOrNull() ?: 0
            }.thenBy {
                it[2].lowercase()
            }
        )

        if (ranking.isEmpty()) {
            root.addView(title("No members found"))
        }

        ranking.forEachIndexed { index, member ->
            root.addView(
                title(
                    "RANK #${index + 1}\n" +
                    "${member[2]}\n" +
                    "${member[6]} Diamonds"
                )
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

    // MEMBER LOGIN

    private fun memberLogin() {
        showScreen("MEMBER LOGIN")

        val mobile = field("Registered mobile number", true)

        button("LOGIN") {
            val number = mobile.text.toString().trim()

            val member = members().find {
                it[1] == number
            }

            if (member == null) {
                msg("Member nahi mila. Owner se contact karein.")
            } else {
                currentMember = number
                memberDashboard(member[2])
            }
        }

        button("BACK") { loginScreen() }
    }

    // MEMBER DASHBOARD

    private fun memberDashboard(name: String) {
        showScreen("MEMBER DASHBOARD")

        val member = members().find {
            it[1] == currentMember
        }

        if (member == null) {
            currentMember = ""
            loginScreen()
            return
        }

        root.addView(title("FITNESS STATION GYM"))
        root.addView(title("Welcome, $name"))

        root.addView(
            title(
                "MEMBERSHIP: ${member[3]}\n" +
                "FEE: ${member[4]} - ${member[5]}"
            )
        )

        button("MY ATTENDANCE") {
            showMyAttendance(name)
        }

        button("DIAMOND LEADERBOARD") {
            diamondLeaderboard()
        }

        button("SCAN GYM QR") {
            scanGymQr()
        }

        button("LOGOUT") {
            currentMember = ""
            loginScreen()
        }
    }

    // ATTENDANCE DATA

    private fun attendance(): List<String> {
        return (prefs.getString("attendance", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
    }

    private fun saveAttendance(list: List<String>) {
        prefs.edit()
            .putString("attendance", list.joinToString("\n"))
            .apply()
    }

    private fun todayKey(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(Date())
    }

    private fun markAttendance(
        mobile: String,
        name: String,
        method: String
    ) {
        val today = todayKey()

        val alreadyMarked = attendance().any {
            val p = it.split("|")
            p.size >= 4 &&
                p[1] == mobile &&
                p[2] == today
        }

        if (alreadyMarked) {
            msg("Aaj ki attendance already marked hai")
            return
        }

        val record = listOf(
            System.currentTimeMillis().toString(),
            mobile,
            today,
            method,
            name
        ).joinToString("|")

        saveAttendance(attendance() + record)
        msg("Attendance marked successfully")
    }

    // MANUAL ATTENDANCE

    private fun manualAttendance() {
        showScreen("MANUAL ATTENDANCE")

        val mobile = field("Member mobile number", true)

        button("MARK ATTENDANCE") {
            val number = mobile.text.toString().trim()
            val member = members().find { it[1] == number }

            if (member == null) {
                msg("Member nahi mila")
            } else {
                markAttendance(number, member[2], "MANUAL")
                ownerDashboard()
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // ATTENDANCE HISTORY

    private fun history() {
        showScreen("ATTENDANCE HISTORY")

        val records = attendance().reversed()

        if (records.isEmpty()) {
            root.addView(title("No attendance records"))
        }

        records.forEach { record ->
            val p = record.split("|")

            if (p.size >= 5) {
                val date = SimpleDateFormat(
                    "dd-MM-yyyy HH:mm",
                    Locale.US
                ).format(
                    Date(p[0].toLongOrNull() ?: 0L)
                )

                root.addView(
                    title(
                        "${p[4]}\n${p[1]}\n$date\n${p[3]}"
                    )
                )
            }
        }

        button("BACK") { ownerDashboard() }
    }

    // QR ATTENDANCE INFO

    private fun qrInfo() {
        showScreen("GYM QR ATTENDANCE")

        root.addView(title("QR CODE TEXT"))
        root.addView(title(GYM_QR))

        root.addView(
            title("Is exact text ka QR code banayein aur gym mein scan karein.")
        )

        button("BACK") { ownerDashboard() }
    }

    // MEMBER ATTENDANCE

    private fun showMyAttendance(name: String) {
        showScreen("MY ATTENDANCE")

        val records = attendance().filter {
            val p = it.split("|")
            p.size >= 5 && p[1] == currentMember
        }.reversed()

        root.addView(title("Member: $name"))

        if (records.isEmpty()) {
            root.addView(title("No attendance found"))
        }

        records.forEach { record ->
            val p = record.split("|")

            if (p.size >= 5) {
                root.addView(
                    title("${p[2]}\n${p[3]}")
                )
            }
        }

        button("BACK") { memberDashboard(name) }
    }

    // QR SCANNER

    private fun scanGymQr() {
        GmsBarcodeScanning.getClient(this)
            .startScan()
            .addOnSuccessListener { barcode ->

                if (barcode.rawValue == GYM_QR) {
                    val member = members().find {
                        it[1] == currentMember
                    }

                    if (member != null) {
                        markAttendance(
                            currentMember,
                            member[2],
                            "QR"
                        )
                    }
                } else {
                    msg("Invalid Gym QR Code")
                }
            }
            .addOnCanceledListener {
                msg("QR scanning cancelled")
            }
            .addOnFailureListener {
                msg("QR scanner error: ${it.message}")
            }
    }

    // CREATE BACKUP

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

    // RESTORE BACKUP

    private fun restoreBackup() {
        AlertDialog.Builder(this)
            .setTitle("Restore Backup")
            .setMessage(
                "Current app data replace ho jayega. Continue?"
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CONTINUE") { _, _ ->

                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                }

                startActivityForResult(intent, RESTORE_REQUEST)
            }
            .show()
    }

    // BACKUP AND RESTORE RESULT

    @Deprecated("Deprecated in Android API")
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

        try {
            if (requestCode == BACKUP_REQUEST) {

                val backup = JSONObject()
                backup.put("app", "FITNESS_STATION_GYM_BACKUP")
                backup.put("version", 1)
                backup.put("data", JSONObject(prefs.all))

                contentResolver.openOutputStream(uri)
                    ?.bufferedWriter()
                    ?.use {
                        it.write(backup.toString(2))
                    }
                    ?: throw Exception("File save nahi hui")

                msg("Backup successfully saved")

            } else if (requestCode == RESTORE_REQUEST) {

                val jsonText = contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: throw Exception("File read nahi hui")

                val backup = JSONObject(jsonText)

                if (backup.optString("app") !=
                    "FITNESS_STATION_GYM_BACKUP"
                ) {
                    throw Exception("Invalid backup file")
                }

                val savedData = backup.optJSONObject("data")
                    ?: throw Exception("Backup data missing")

                if (!savedData.has("owner_pin") ||
                    !savedData.has("members") ||
                    !savedData.has("attendance")
                ) {
                    throw Exception("Backup incomplete hai")
                }

                val editor = prefs.edit()
                editor.clear()

                val keys = savedData.keys()

                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = savedData.get(key)

                    when (value) {
                        is String -> editor.putString(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Double -> editor.putFloat(key, value.toFloat())
                    }
                }

                if (!editor.commit()) {
                    throw Exception("Data restore nahi hua")
                }

                currentMember = ""
                msg("Backup restored successfully")
                loginScreen()
            }

        } catch (e: Exception) {
            msg("Backup error: ${e.message}")
        }
    }
}
