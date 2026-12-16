package com.sigapku.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object SessionManager {

    private const val PREF_NAME = "SigapKuPref"
    private const val KEY_IS_LOGIN = "isLogin"
    private const val KEY_IS_FIRST_TIME = "isFirstTime"
    private const val KEY_TAS_SIAGA_CHECKED = "tas_siaga_checked"

    fun isFirstTime(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_FIRST_TIME, true)

    fun setFirstTimeDone(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_FIRST_TIME, false)
            .apply()
    }

    fun getTasSiagaChecked(context: Context): Set<String> {
        val saved = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_TAS_SIAGA_CHECKED, emptySet())
        return HashSet(saved.orEmpty())
    }

    fun setTasSiagaChecked(context: Context, checkedIds: Set<String>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_TAS_SIAGA_CHECKED, HashSet(checkedIds))
            .apply()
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

    fun logout(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_LOGIN, false)
            .remove(context.getString(R.string.preference_username_key))
            .apply()
        val loginIntent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        Log.d("SigapKu", "Membuka LoginActivity dan membersihkan task")
        context.startActivity(loginIntent)
    }
}
