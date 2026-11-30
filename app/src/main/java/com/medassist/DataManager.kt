package com.medassist

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.medassist.ui.theme.PillBlue
import com.medassist.ui.theme.PillBluePale
import com.medassist.ui.theme.PillOrange
import com.medassist.ui.theme.PillOrangePale
import com.medassist.ui.theme.PillPurple
import com.medassist.ui.theme.PillPurplePale
import com.medassist.ui.theme.PillTeal
import com.medassist.ui.theme.PillTealPale

data class MedicineDto(
    val id: Int = 0,
    val name: String = "",
    val formLabel: String = "",
    val reason: String = "",
    val frequencyType: String = "",
    val daysOfWeek: List<String> = emptyList(),
    val interval: Int = 1,
    val unitLabel: String = "",
    val startDate: String = "",
    val time24: String = "",
    val quantity: Int = 1,
    val stock: Int = 0,
    val refillAt: Int = 0,
    val colorArgb: Int = 0,
    val paleArgb: Int = 0,
    val strength: String = "500 mg",
    val mealInstruction: String = "With food",
    val takenDates: List<String> = emptyList(),
    val skippedDates: List<String> = emptyList(),
    val dosesPerDay: Int = 1,
    val doseTimes: List<String> = emptyList(),
)

fun Medicine.toDto(): MedicineDto = MedicineDto(
    id = id,
    name = name,
    formLabel = form.name,
    reason = reason,
    frequencyType = frequency.type.name,
    daysOfWeek = frequency.daysOfWeek,
    interval = frequency.interval,
    unitLabel = frequency.unit.name,
    startDate = startDate,
    time24 = time24,
    quantity = quantity,
    stock = stock,
    refillAt = refillAt,
    colorArgb = color.toArgb(),
    paleArgb = pale.toArgb(),
    strength = strength,
    mealInstruction = mealInstruction,
    takenDates = takenDates.toList(),
    skippedDates = skippedDates.toList(),
    dosesPerDay = dosesPerDay,
    doseTimes = doseTimes,
)

fun MedicineDto.toDomain(): Medicine {
    val formEnum = MedForm.entries.firstOrNull { it.name == formLabel } ?: MedForm.Pill
    val freqTypeEnum = FrequencyType.entries.firstOrNull { it.name == frequencyType } ?: FrequencyType.Everyday
    val unitEnum = IntervalUnit.entries.firstOrNull { it.name == unitLabel } ?: IntervalUnit.Days

    val datesSet = takenDates.toMutableSet()

    return Medicine(
        id = id,
        name = name,
        form = formEnum,
        reason = reason,
        frequency = Frequency(
            type = freqTypeEnum,
            daysOfWeek = daysOfWeek,
            interval = interval,
            unit = unitEnum,
        ),
        startDate = startDate,
        time24 = time24,
        quantity = quantity,
        stock = stock,
        refillAt = refillAt,
        color = Color(colorArgb),
        pale = Color(paleArgb),
        strength = strength.ifBlank { "500 mg" },
        mealInstruction = mealInstruction.ifBlank { "With food" },
        takenDates = datesSet,
        skippedDates = skippedDates.toMutableSet(),
        dosesPerDay = dosesPerDay.coerceAtLeast(1),
        doseTimes = if (doseTimes.isNotEmpty()) doseTimes else listOf(time24),
    )
}

data class LinkedPatient(
    val patientUid: String,
    val name: String,
    val age: Int = 65,
    val gender: String = "Male",
    val shareCode: String = "347087",
    val medicalNotes: String = "Hypertension & Diabetes",
    val canModifySchedule: Boolean = true
)

class DataManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("medassist_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getCurrentUid(): String {
        return AuthManager.getCurrentUser()?.uid ?: "default_user"
    }

    fun getCaregiverLinkedPatients(caregiverUid: String = getCurrentUid()): List<LinkedPatient> {
        val targetUid = caregiverUid.ifBlank { getCurrentUid() }
        val json = prefs.getString("caregiver_patients_$targetUid", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<LinkedPatient>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveCaregiverLinkedPatients(list: List<LinkedPatient>, caregiverUid: String = getCurrentUid()) {
        val targetUid = caregiverUid.ifBlank { getCurrentUid() }
        val json = gson.toJson(list)
        prefs.edit().putString("caregiver_patients_$targetUid", json).apply()
    }

    fun addLinkedPatient(patient: LinkedPatient, caregiverUid: String = getCurrentUid()): LinkedPatient {
        val targetUid = caregiverUid.ifBlank { getCurrentUid() }
        val patients = getCaregiverLinkedPatients(targetUid).toMutableList()
        patients.removeAll { it.patientUid == patient.patientUid || it.shareCode.equals(patient.shareCode, ignoreCase = true) }
        patients.add(0, patient)
        saveCaregiverLinkedPatients(patients, targetUid)
        return patient
    }

    fun removeLinkedPatient(patientUid: String, caregiverUid: String = getCurrentUid()) {
        val targetUid = caregiverUid.ifBlank { getCurrentUid() }
        val patients = getCaregiverLinkedPatients(targetUid).toMutableList()
        patients.removeAll { it.patientUid == patientUid }
        saveCaregiverLinkedPatients(patients, targetUid)
    }

    fun updateLinkedPatientPermission(patientUid: String, canModify: Boolean, caregiverUid: String = getCurrentUid()) {
        val targetUid = caregiverUid.ifBlank { getCurrentUid() }
        val patients = getCaregiverLinkedPatients(targetUid).map {
            if (it.patientUid == patientUid) it.copy(canModifySchedule = canModify) else it
        }
        saveCaregiverLinkedPatients(patients, targetUid)
    }

    fun loadUserProfile(uid: String = getCurrentUid()): UserProfile {
        val targetUid = uid.ifBlank { getCurrentUid() }
        val json = prefs.getString("user_profile_$targetUid", null) ?: return UserProfile()
        return try {
            gson.fromJson(json, UserProfile::class.java) ?: UserProfile()
        } catch (e: Exception) {
            UserProfile()
        }
    }

    fun saveUserProfile(profile: UserProfile, uid: String = getCurrentUid(), syncToCloud: Boolean = true) {
        val targetUid = uid.ifBlank { getCurrentUid() }
        val codeToUse = profile.linkingCode.ifBlank {
            if (!targetUid.startsWith("default")) (100000..999999).random().toString() else ""
        }
        val finalProfile = if (profile.linkingCode != codeToUse) {
            profile.copy(linkingCode = codeToUse)
        } else {
            profile
        }

        val json = gson.toJson(finalProfile)
        prefs.edit().putString("user_profile_$targetUid", json).apply()
        if (syncToCloud) {
            FirestoreSyncManager.syncProfile(targetUid, finalProfile)
        }
    }

    fun loadMedicines(uid: String = getCurrentUid()): List<Medicine> {
        val targetUid = uid.ifBlank { getCurrentUid() }
        val json = prefs.getString("medicines_list_$targetUid", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<MedicineDto>>() {}.type
            val dtos: List<MedicineDto> = gson.fromJson(json, type) ?: emptyList()
            dtos.map { it.toDomain() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveMedicines(medicines: List<Medicine>, uid: String = getCurrentUid(), syncToCloud: Boolean = true) {
        val targetUid = uid.ifBlank { getCurrentUid() }
        val dtos = medicines.map { it.toDto() }
        val json = gson.toJson(dtos)
        prefs.edit().putString("medicines_list_$targetUid", json).apply()
        if (syncToCloud) {
            FirestoreSyncManager.syncMedicines(targetUid, medicines)
        }
    }

    fun deleteMedicine(id: Int, uid: String = getCurrentUid()) {
        val targetUid = uid.ifBlank { getCurrentUid() }
        FirestoreSyncManager.deleteMedicine(targetUid, id)
    }

    fun loadNextId(uid: String = getCurrentUid()): Int {
        val targetUid = uid.ifBlank { getCurrentUid() }
        return prefs.getInt("next_id_$targetUid", prefs.getInt("next_id", 100))
    }

    fun saveNextId(id: Int, uid: String = getCurrentUid()) {
        val targetUid = uid.ifBlank { getCurrentUid() }
        prefs.edit().putInt("next_id_$targetUid", id).apply()
        prefs.edit().putInt("next_id", id).apply()
    }

    fun isVoiceRemindersEnabled(): Boolean = prefs.getBoolean("voice_reminders_enabled", true)
    fun setVoiceRemindersEnabled(enabled: Boolean) = prefs.edit().putBoolean("voice_reminders_enabled", enabled).apply()

    fun isSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)
    fun setSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean("sound_enabled", enabled).apply()

    fun getLanguageCode(): String = prefs.getString("language_code", "system") ?: "system"
    fun setLanguageCode(code: String) = prefs.edit().putString("language_code", code).apply()

    fun getThemeMode(): String = prefs.getString("theme_mode", "system") ?: "system"
    fun setThemeMode(mode: String) = prefs.edit().putString("theme_mode", mode).apply()

    fun isProfileSetup(uid: String): Boolean = prefs.getBoolean("profile_setup_$uid", false)
    fun markProfileSetup(uid: String) = prefs.edit().putBoolean("profile_setup_$uid", true).apply()
}
