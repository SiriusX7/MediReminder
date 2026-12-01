package com.medassist

import android.content.Context
import com.google.gson.Gson
import java.io.File

data class AccountData(
    val uid: String,
    val profile: UserProfile = UserProfile(),
    val medicines: List<String> = emptyList(),
)

@Suppress("unused")
object AccountRepository {
    private val gson = Gson()

    private fun getDataFile(context: Context, uid: String): File {
        val dir = File(context.filesDir, "accounts_data")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "data_$uid.json")
    }

    fun loadAccountData(context: Context, uid: String): AccountData {
        val file = getDataFile(context, uid)
        if (!file.exists()) {
            return AccountData(uid = uid)
        }
        return try {
            val json = file.readText()
            gson.fromJson(json, AccountData::class.java) ?: AccountData(uid = uid)
        } catch (_: Exception) {
            AccountData(uid = uid)
        }
    }

    fun saveAccountData(context: Context, data: AccountData) {
        val file = getDataFile(context, data.uid)
        try {
            val json = gson.toJson(data)
            file.writeText(json)
        } catch (_: Exception) {
            // Error writing account file
        }
    }
}
