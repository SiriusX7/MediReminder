package com.medassist

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AccountInfo(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = "",
)

@Suppress("unused")
object AuthManager {
    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    private val gson = Gson()

    private fun getPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "medassist_secure_accounts",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback to standard SharedPreferences if encryption fails on specific devices
            context.getSharedPreferences("medassist_secure_accounts", Context.MODE_PRIVATE)
        }
    }

    fun getCurrentUser(): FirebaseUser? = auth?.currentUser

    fun getSavedAccounts(context: Context): List<AccountInfo> {
        val prefs = getPrefs(context)
        val json = prefs.getString("saved_accounts_list", "[]") ?: "[]"
        val type = object : TypeToken<List<AccountInfo>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun saveAccount(context: Context, user: FirebaseUser) {
        val prefs = getPrefs(context)
        val accounts = getSavedAccounts(context).toMutableList()
        val uid = user.uid
        val email = user.email ?: "user@medassist.com"
        val name = user.displayName ?: email.substringBefore("@")
        val photo = user.photoUrl?.toString() ?: ""

        val info = AccountInfo(uid, email, name, photo)
        accounts.removeAll { it.uid == uid }
        accounts.add(0, info)

        prefs.edit {
            putString("saved_accounts_list", gson.toJson(accounts))
            putString("active_uid", uid)
        }
    }

    fun getActiveUid(context: Context): String? {
        val prefs = getPrefs(context)
        return prefs.getString("active_uid", auth?.currentUser?.uid)
    }

    fun setActiveUid(context: Context, uid: String) {
        val prefs = getPrefs(context)
        prefs.edit { putString("active_uid", uid) }
    }

    fun removeAccount(context: Context, uid: String) {
        val prefs = getPrefs(context)
        val accounts = getSavedAccounts(context).toMutableList()
        accounts.removeAll { it.uid == uid }
        prefs.edit { putString("saved_accounts_list", gson.toJson(accounts)) }

        if (auth?.currentUser?.uid == uid) {
            auth?.signOut()
            if (accounts.isNotEmpty()) {
                prefs.edit { putString("active_uid", accounts.first().uid) }
            } else {
                prefs.edit { remove("active_uid") }
            }
        }
    }

    fun signOut() {
        auth?.signOut()
    }
}
