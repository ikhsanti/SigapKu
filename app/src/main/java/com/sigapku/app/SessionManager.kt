package com.sigapku.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class EmergencyContact(
    val nama: String,
    val hubungan: String,
    val nomor: String,
)

data class MedicalProfile(
    val golonganDarah: String = "Belum Tahu",
    val alergi: String = "",
    val riwayatMedis: String = "",
) {
    fun isFilled(): Boolean =
        golonganDarah.isNotBlank() && golonganDarah != "Belum Tahu" ||
            alergi.isNotBlank() ||
            riwayatMedis.isNotBlank()

    fun toSosSummary(): String {
        if (!isFilled()) return ""
        val parts = mutableListOf<String>()
        if (golonganDarah.isNotBlank() && golonganDarah != "Belum Tahu") {
            parts.add("Gol. Darah: $golonganDarah")
        }
        if (alergi.isNotBlank()) parts.add("Alergi: $alergi")
        if (riwayatMedis.isNotBlank()) parts.add("Catatan Medis: $riwayatMedis")
        return parts.joinToString(" | ")
    }
}

enum class ReadinessAction {
    OPEN_TAS_SIAGA,
    OPEN_PROFIL,
    OPEN_TIPS,
    ALL_READY,
}

data class ReadinessSummary(
    val scorePercent: Int,
    val statusLabel: String,
    val bagChecked: Int,
    val bagTotal: Int,
    val contactsCount: Int,
    val tipsLearned: Int,
    val tipsTotal: Int,
    val medicalFilled: Boolean,
    val nextActionText: String,
    val nextAction: ReadinessAction,
)

object SessionManager {

    private const val PREF_NAME = "SigapKuPref"
    private const val KEY_IS_LOGIN = "isLogin"
    private const val KEY_IS_FIRST_TIME = "isFirstTime"
    private const val KEY_TAS_SIAGA_CHECKED = "tas_siaga_checked"
    private const val KEY_TAS_SIAGA_TOTAL = "tas_siaga_total"
    private const val KEY_ACCESS_TOKEN = "supabase_access_token"
    private const val KEY_REFRESH_TOKEN = "supabase_refresh_token"
    private const val KEY_USER_ID = "supabase_user_id"
    private const val KEY_USER_EMAIL = "supabase_user_email"
    private const val KEY_IS_DEMO = "is_demo_mode"
    private const val KEY_SOS_CONTACTS = "sos_contacts"
    private const val KEY_EMERGENCY_CONTACTS_JSON = "emergency_contacts_json"
    private const val KEY_BLOOD_TYPE = "medical_blood_type"
    private const val KEY_ALLERGIES = "medical_allergies"
    private const val KEY_MEDICAL_NOTES = "medical_notes"
    private const val KEY_LEARNED_TIPS = "tips_learned_ids"
    private const val KEY_QUIZ_BEST_SCORE = "tips_quiz_best_score"
    private const val CONTACT_SEPARATOR = "|"

    private val gson = Gson()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isFirstTime(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_FIRST_TIME, true)

    fun setFirstTimeDone(context: Context) {
        prefs(context).edit { putBoolean(KEY_IS_FIRST_TIME, false) }
    }

    fun saveSupabaseSession(
        context: Context,
        accessToken: String,
        refreshToken: String?,
        userId: String,
        email: String,
        displayName: String,
    ) {
        prefs(context).edit {
            putBoolean(KEY_IS_LOGIN, true)
            putBoolean(KEY_IS_DEMO, false)
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putString(KEY_USER_ID, userId)
            putString(KEY_USER_EMAIL, email)
            putString(context.getString(R.string.preference_username_key), displayName)
        }
    }

    fun saveDemoSession(context: Context, displayName: String = "Pengguna Demo") {
        prefs(context).edit {
            putBoolean(KEY_IS_LOGIN, true)
            putBoolean(KEY_IS_DEMO, true)
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_ID)
            putString(KEY_USER_EMAIL, "demo@sigapku.local")
            putString(context.getString(R.string.preference_username_key), displayName)
        }
    }

    fun getAccessToken(context: Context): String? = prefs(context).getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(context: Context): String? = prefs(context).getString(KEY_REFRESH_TOKEN, null)

    fun getUserId(context: Context): String? = prefs(context).getString(KEY_USER_ID, null)

    fun getUserEmail(context: Context): String =
        prefs(context).getString(KEY_USER_EMAIL, "").orEmpty()

    fun getDisplayName(context: Context): String =
        prefs(context).getString(context.getString(R.string.preference_username_key), "")
            .orEmpty()
            .ifBlank { context.getString(R.string.app_name) }

    fun setDisplayName(context: Context, name: String) {
        prefs(context).edit {
            putString(context.getString(R.string.preference_username_key), name.trim())
        }
    }

    fun isDemoMode(context: Context): Boolean = prefs(context).getBoolean(KEY_IS_DEMO, true)

    fun isAuthenticatedWithSupabase(context: Context): Boolean =
        !isDemoMode(context) &&
            !getAccessToken(context).isNullOrBlank() &&
            !getUserId(context).isNullOrBlank()

    fun getTasSiagaChecked(context: Context): Set<String> {
        val saved = prefs(context).getStringSet(KEY_TAS_SIAGA_CHECKED, emptySet())
        return HashSet(saved.orEmpty())
    }

    fun setTasSiagaChecked(context: Context, checkedIds: Set<String>, totalCount: Int = 14) {
        prefs(context).edit {
            putStringSet(KEY_TAS_SIAGA_CHECKED, HashSet(checkedIds))
            putInt(KEY_TAS_SIAGA_TOTAL, totalCount.coerceAtLeast(1))
        }
    }

    fun getTasSiagaTotal(context: Context): Int =
        prefs(context).getInt(KEY_TAS_SIAGA_TOTAL, 14).coerceAtLeast(1)

    // --- Medical Profile ---
    fun getMedicalProfile(context: Context): MedicalProfile {
        val p = prefs(context)
        return MedicalProfile(
            golonganDarah = p.getString(KEY_BLOOD_TYPE, "Belum Tahu").orEmpty().ifBlank { "Belum Tahu" },
            alergi = p.getString(KEY_ALLERGIES, "").orEmpty(),
            riwayatMedis = p.getString(KEY_MEDICAL_NOTES, "").orEmpty(),
        )
    }

    fun saveMedicalProfile(context: Context, profile: MedicalProfile) {
        prefs(context).edit {
            putString(KEY_BLOOD_TYPE, profile.golonganDarah.ifBlank { "Belum Tahu" })
            putString(KEY_ALLERGIES, profile.alergi.trim())
            putString(KEY_MEDICAL_NOTES, profile.riwayatMedis.trim())
        }
    }

    // --- Emergency Family Contacts (Backward compatible with KEY_SOS_CONTACTS) ---
    fun getEmergencyContacts(context: Context): List<EmergencyContact> {
        val p = prefs(context)
        val json = p.getString(KEY_EMERGENCY_CONTACTS_JSON, null)
        if (!json.isNullOrBlank()) {
            val type = object : TypeToken<List<EmergencyContact>>() {}.type
            val parsed = runCatching { gson.fromJson<List<EmergencyContact>>(json, type) }.getOrNull()
            if (parsed != null) return parsed
        }
        val legacy = p.getString(KEY_SOS_CONTACTS, null)
            ?.split(CONTACT_SEPARATOR)
            ?.filter(String::isNotBlank)
            .orEmpty()
        return legacy.mapIndexed { idx, num ->
            EmergencyContact(
                nama = "Kontak Keluarga ${idx + 1}",
                hubungan = "Keluarga",
                nomor = num,
            )
        }
    }

    fun saveEmergencyContacts(context: Context, contacts: List<EmergencyContact>) {
        val json = gson.toJson(contacts)
        val legacy = contacts.joinToString(CONTACT_SEPARATOR) { it.nomor }
        prefs(context).edit {
            putString(KEY_EMERGENCY_CONTACTS_JSON, json)
            putString(KEY_SOS_CONTACTS, legacy)
        }
    }

    fun getEmergencyContactsJson(context: Context): String =
        gson.toJson(getEmergencyContacts(context))

    fun applyEmergencyContactsJson(context: Context, json: String) {
        if (json.isBlank()) return
        val type = object : TypeToken<List<EmergencyContact>>() {}.type
        val parsed = runCatching { gson.fromJson<List<EmergencyContact>>(json, type) }.getOrNull()
        if (parsed != null) {
            saveEmergencyContacts(context, parsed)
        }
    }

    // --- Tips & Quiz Progress ---
    fun getLearnedTipIds(context: Context): Set<String> =
        HashSet(prefs(context).getStringSet(KEY_LEARNED_TIPS, emptySet()).orEmpty())

    fun markTipLearned(context: Context, tipKey: String) {
        val updated = getLearnedTipIds(context).toMutableSet()
        updated.add(tipKey)
        prefs(context).edit { putStringSet(KEY_LEARNED_TIPS, HashSet(updated)) }
    }

    fun getQuizBestScore(context: Context): Int = prefs(context).getInt(KEY_QUIZ_BEST_SCORE, -1)

    fun saveQuizBestScore(context: Context, score: Int) {
        val current = getQuizBestScore(context)
        if (score > current) {
            prefs(context).edit { putInt(KEY_QUIZ_BEST_SCORE, score) }
        }
    }

    // --- Readiness Score Calculator (0..100%) ---
    fun calculateReadiness(context: Context): ReadinessSummary {
        val bagChecked = getTasSiagaChecked(context).size
        val bagTotal = getTasSiagaTotal(context)
        val bagRatio = (bagChecked.toFloat() / bagTotal.toFloat()).coerceIn(0f, 1f)
        val bagScore = (bagRatio * 50f).toInt()

        val contactsCount = getEmergencyContacts(context).size
        val contactsScore = if (contactsCount > 0) 20 else 0

        val medicalFilled = getMedicalProfile(context).isFilled()
        val medicalScore = if (medicalFilled) 15 else 0

        val tipsTotal = 6
        val tipsLearned = getLearnedTipIds(context).size.coerceAtMost(tipsTotal)
        val tipsScore = ((tipsLearned.toFloat() / tipsTotal.toFloat()) * 15f).toInt()

        val total = (bagScore + contactsScore + medicalScore + tipsScore).coerceIn(0, 100)
        val statusLabel = when {
            total >= 80 -> "Sangat Siaga"
            total >= 45 -> "Cukup Siaga"
            else -> "Perlu Disiapkan"
        }

        val (nextText, nextAction) = when {
            contactsCount == 0 ->
                "Tambahkan minimal 1 kontak keluarga darurat" to ReadinessAction.OPEN_PROFIL
            bagChecked < bagTotal ->
                "Lengkapi ${bagTotal - bagChecked} item Tas Siaga lagi" to ReadinessAction.OPEN_TAS_SIAGA
            !medicalFilled ->
                "Lengkapi Kartu Medis Darurat (gol. darah/alergi)" to ReadinessAction.OPEN_PROFIL
            tipsLearned < tipsTotal ->
                "Pelajari ${tipsTotal - tipsLearned} Tips Siaga tersisa" to ReadinessAction.OPEN_TIPS
            else ->
                "Kesiapsiagaan Anda optimal! Cek berkala masa berlaku obat." to ReadinessAction.ALL_READY
        }

        return ReadinessSummary(
            scorePercent = total,
            statusLabel = statusLabel,
            bagChecked = bagChecked,
            bagTotal = bagTotal,
            contactsCount = contactsCount,
            tipsLearned = tipsLearned,
            tipsTotal = tipsTotal,
            medicalFilled = medicalFilled,
            nextActionText = nextText,
            nextAction = nextAction,
        )
    }

    fun confirmLogout(activity: Activity) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_message)
            .setPositiveButton(R.string.dialog_logout_positive) { _, _ ->
                logout(activity)
            }
            .setNegativeButton(R.string.dialog_logout_negative, null)
            .show()
    }

    fun clearUserLocalPrefs(context: Context) {
        prefs(context).edit {
            remove(KEY_TAS_SIAGA_CHECKED)
            remove(KEY_TAS_SIAGA_TOTAL)
            remove(KEY_SOS_CONTACTS)
            remove(KEY_EMERGENCY_CONTACTS_JSON)
            remove(KEY_BLOOD_TYPE)
            remove(KEY_ALLERGIES)
            remove(KEY_MEDICAL_NOTES)
            remove(KEY_LEARNED_TIPS)
            remove(KEY_QUIZ_BEST_SCORE)
        }
    }

    fun updateTokens(context: Context, accessToken: String, refreshToken: String?) {
        prefs(context).edit {
            putString(KEY_ACCESS_TOKEN, accessToken)
            if (!refreshToken.isNullOrBlank()) {
                putString(KEY_REFRESH_TOKEN, refreshToken)
            }
        }
    }

    fun logout(context: Context) {
        val appContext = context.applicationContext
        clearUserLocalPrefs(appContext)
        prefs(appContext).edit {
            putBoolean(KEY_IS_LOGIN, false)
            putBoolean(KEY_IS_DEMO, false)
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_ID)
            remove(KEY_USER_EMAIL)
            remove(appContext.getString(R.string.preference_username_key))
        }
        // Bersihkan cache lokal Tas Siaga milik akun sebelumnya di background
        Thread {
            runCatching {
                com.sigapku.app.data.AppDatabase.getInstance(appContext).tasSiagaDao().clearAllBlocking()
            }
        }.start()
        val loginIntent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        Log.d("SigapKu", "Membuka LoginActivity dan membersihkan task serta data lokal akun")
        context.startActivity(loginIntent)
    }
}
