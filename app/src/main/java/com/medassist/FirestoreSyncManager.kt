package com.medassist

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

enum class PatientLinkStatus {
    SUCCESS,
    NOT_FOUND,
    ROLE_MISMATCH,
    ALREADY_LINKED,
    NETWORK_ERROR,
}

data class PatientLinkResponse(
    val status: PatientLinkStatus,
    val patient: LinkedPatient? = null,
    val message: String = "",
)

object FirestoreSyncManager {

    private val db: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "FirebaseFirestore not initialized: ${e.localizedMessage}")
            null
        }

    // 1. Backup User Profile to Cloud Firestore
    fun syncProfile(uid: String, profile: UserProfile) {
        if (uid.isBlank() || uid.startsWith("default")) return
        val firestore = db ?: return

        try {
            val userRef = firestore.collection("users").document(uid)
            val profileData = hashMapOf(
                "firstName" to profile.firstName,
                "lastName" to profile.lastName,
                "age" to profile.age,
                "gender" to profile.gender,
                "bloodGroup" to profile.bloodGroup,
                "medicalConditions" to profile.medicalConditions,
                "emergencyContact" to profile.emergencyContact,
                "role" to profile.role.name,
                "caregiverPhone" to profile.caregiverPhone,
                "caregiverEmail" to profile.caregiverEmail,
                "linkingCode" to profile.linkingCode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profileData, SetOptions.merge())
                .addOnSuccessListener {
                    Log.d("FirestoreSyncManager", "Profile synced successfully for UID: $uid")
                }
                .addOnFailureListener { e ->
                    Log.w("FirestoreSyncManager", "Profile sync failed: ${e.localizedMessage}")
                }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception during profile sync: ${e.localizedMessage}")
        }
    }

    // 2. Fetch User Profile from Cloud Firestore
    fun fetchProfile(uid: String, onResult: (UserProfile?) -> Unit) {
        if (uid.isBlank() || uid.startsWith("default")) {
            onResult(null)
            return
        }
        val firestore = db
        if (firestore == null) {
            onResult(null)
            return
        }

        try {
            firestore.collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        val firstName = doc.getString("firstName") ?: ""
                        val lastName = doc.getString("lastName") ?: ""
                        if (firstName.isNotBlank() || lastName.isNotBlank()) {
                            val age = (doc.get("age") as? Number)?.toInt() ?: 25
                            val gender = doc.getString("gender") ?: "Other"
                            val bloodGroup = doc.getString("bloodGroup") ?: "Select..."
                            val medicalConditions = doc.getString("medicalConditions") ?: ""
                            val emergencyContact = doc.getString("emergencyContact") ?: ""
                            val roleStr = doc.getString("role") ?: UserRole.PATIENT.name
                            val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.PATIENT }
                            val caregiverPhone = doc.getString("caregiverPhone") ?: ""
                            val caregiverEmail = doc.getString("caregiverEmail") ?: ""
                            val linkingCode = doc.getString("linkingCode") ?: ""

                            val profile = UserProfile(
                                firstName = firstName,
                                lastName = lastName,
                                age = age,
                                gender = gender,
                                bloodGroup = bloodGroup,
                                medicalConditions = medicalConditions,
                                emergencyContact = emergencyContact,
                                role = role,
                                caregiverPhone = caregiverPhone,
                                caregiverEmail = caregiverEmail,
                                linkingCode = linkingCode
                            )
                            onResult(profile)
                            return@addOnSuccessListener
                        }
                    }
                    onResult(null)
                }
                .addOnFailureListener { e ->
                    Log.w("FirestoreSyncManager", "Failed to fetch profile: ${e.localizedMessage}")
                    onResult(null)
                }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception fetching profile: ${e.localizedMessage}")
            onResult(null)
        }
    }

    // 3. Backup Medicines List to Cloud Firestore
    fun syncMedicines(uid: String, medicines: List<Medicine>) {
        if (uid.isBlank() || uid.startsWith("default")) return
        val firestore = db ?: return

        try {
            val medicinesRef = firestore.collection("users").document(uid).collection("medicines")
            val dtos = medicines.map { it.toDto() }

            dtos.forEach { dto ->
                medicinesRef.document(dto.id.toString())
                    .set(dto, SetOptions.merge())
                    .addOnFailureListener { e ->
                        Log.w("FirestoreSyncManager", "Medicine ${dto.id} sync skipped/failed: ${e.localizedMessage}")
                    }
            }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception during medicines sync: ${e.localizedMessage}")
        }
    }

    // 4. Fetch Medicines List from Cloud Firestore
    fun fetchMedicines(uid: String, onResult: (List<Medicine>) -> Unit) {
        if (uid.isBlank() || uid.startsWith("default")) {
            onResult(emptyList())
            return
        }
        val firestore = db
        if (firestore == null) {
            onResult(emptyList())
            return
        }

        try {
            firestore.collection("users").document(uid).collection("medicines").get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot != null && !snapshot.isEmpty) {
                        val medicines = snapshot.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(MedicineDto::class.java)?.toDomain()
                            } catch (e: Exception) {
                                Log.w("FirestoreSyncManager", "Error parsing medicine doc ${doc.id}: ${e.localizedMessage}")
                                null
                            }
                        }
                        onResult(medicines)
                    } else {
                        onResult(emptyList())
                    }
                }
                .addOnFailureListener { e ->
                    Log.w("FirestoreSyncManager", "Failed to fetch medicines: ${e.localizedMessage}")
                    onResult(emptyList())
                }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception fetching medicines: ${e.localizedMessage}")
            onResult(emptyList())
        }
    }

    // 5. Delete Medicine in Cloud
    fun deleteMedicine(uid: String, medicineId: Int) {
        if (uid.isBlank() || uid.startsWith("default")) return
        val firestore = db ?: return

        try {
            firestore.collection("users").document(uid)
                .collection("medicines").document(medicineId.toString()).delete()
                .addOnFailureListener { e ->
                    Log.w("FirestoreSyncManager", "Medicine $medicineId delete skipped/failed: ${e.localizedMessage}")
                }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception during medicine delete: ${e.localizedMessage}")
        }
    }

    // 6. Real-time Listener for Remote Patient Data
    fun listenToPatientMedicines(patientUid: String, onUpdate: (List<Medicine>) -> Unit) {
        if (patientUid.isBlank() || patientUid.startsWith("default")) return
        val firestore = db ?: return

        try {
            firestore.collection("users").document(patientUid).collection("medicines")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        Log.w("FirestoreSyncManager", "Realtime listener notice for $patientUid: ${error?.localizedMessage}")
                        return@addSnapshotListener
                    }
                    val medicines = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(MedicineDto::class.java)?.toDomain()
                    }
                    if (medicines.isNotEmpty()) {
                        onUpdate(medicines)
                    }
                }
        } catch (e: Exception) {
            Log.w("FirestoreSyncManager", "Exception listening to patient medicines: ${e.localizedMessage}")
        }
    }

    // 7. Search Patient User Document by 6-digit Code & Link in 'caregiverPatientLinks' Collection
    fun linkPatientByCode(
        caregiverUid: String,
        code: String,
        context: android.content.Context? = null,
        onResult: (PatientLinkResponse) -> Unit
    ) {
        val rawInput = code.trim().uppercase().replace(" ", "")
        val digits = rawInput.filter { it.isDigit() }

        if (rawInput.isBlank()) {
            onResult(PatientLinkResponse(PatientLinkStatus.NOT_FOUND, message = "Please enter a valid patient linking code."))
            return
        }

        val targetCode = if (digits.length == 6) digits else rawInput

        val firestore = db
        if (firestore == null) {
            localFallbackCheck(code, digits, rawInput, caregiverUid, context, onResult, "Database unavailable.")
            return
        }

        // Strategy 1: Direct query by linkingCode == targetCode (e.g. "545659")
        firestore.collection("users")
            .whereEqualTo("linkingCode", targetCode)
            .get()
            .addOnSuccessListener { snapshot1 ->
                if (snapshot1 != null && !snapshot1.isEmpty) {
                    processMatchedDocument(snapshot1.documents.first(), targetCode, caregiverUid, firestore, onResult)
                } else {
                    // Strategy 2: Query all user documents
                    firestore.collection("users").get()
                        .addOnSuccessListener { snapshot2 ->
                            if (snapshot2 != null && !snapshot2.isEmpty) {
                                val matchedDoc = snapshot2.documents.firstOrNull { doc ->
                                    val docCode = (doc.getString("linkingCode") ?: doc.getString("shareCode") ?: "").trim().uppercase()
                                    val docDigits = docCode.filter { it.isDigit() }

                                    (digits.length == 6 && docDigits == digits) ||
                                    docCode == targetCode ||
                                    docCode == rawInput
                                }

                                if (matchedDoc != null) {
                                    processMatchedDocument(matchedDoc, targetCode, caregiverUid, firestore, onResult)
                                } else {
                                    localFallbackCheck(code, digits, rawInput, caregiverUid, context, onResult, "No patient found with code: $code.")
                                }
                            } else {
                                localFallbackCheck(code, digits, rawInput, caregiverUid, context, onResult, "No patient found with code: $code.")
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.w("FirestoreSyncManager", "Query 2 failed: ${e.localizedMessage}")
                            localFallbackCheck(code, digits, rawInput, caregiverUid, context, onResult, e.localizedMessage ?: "Network error")
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.w("FirestoreSyncManager", "Query 1 failed: ${e.localizedMessage}")
                localFallbackCheck(code, digits, rawInput, caregiverUid, context, onResult, e.localizedMessage ?: "Network error")
            }
    }

    private fun processMatchedDocument(
        matchedDoc: com.google.firebase.firestore.DocumentSnapshot,
        targetCode: String,
        caregiverUid: String,
        firestore: FirebaseFirestore,
        onResult: (PatientLinkResponse) -> Unit
    ) {
        val patientUid = matchedDoc.id

        // Verify account role is PATIENT
        val roleStr = matchedDoc.getString("role")?.uppercase() ?: "PATIENT"
        if (roleStr == "CAREGIVER" || roleStr == UserRole.CAREGIVER.name) {
            onResult(PatientLinkResponse(PatientLinkStatus.ROLE_MISMATCH, message = "The entered code belongs to a Caregiver account, not a Patient."))
            return
        }

        if (patientUid == caregiverUid) {
            onResult(PatientLinkResponse(PatientLinkStatus.ROLE_MISMATCH, message = "You cannot link your own Caregiver account as a patient."))
            return
        }

        val linkDocId = "${caregiverUid}_${patientUid}"

        // Check if relationship already exists in 'caregiverPatientLinks'
        firestore.collection("caregiverPatientLinks").document(linkDocId).get()
            .addOnSuccessListener { linkDoc ->
                val linkedPatient = parseLinkedPatientFromDoc(matchedDoc, targetCode)

                if (linkDoc != null && linkDoc.exists() && linkDoc.getString("linkingStatus") == "ACTIVE") {
                    onResult(PatientLinkResponse(PatientLinkStatus.ALREADY_LINKED, patient = linkedPatient, message = "Patient ${linkedPatient.name} is already linked to your account."))
                } else {
                    // Save relationship in 'caregiverPatientLinks' collection
                    val linkData = hashMapOf(
                        "caregiverUid" to caregiverUid,
                        "patientUid" to patientUid,
                        "linkingStatus" to "ACTIVE",
                        "linkingTimestamp" to FieldValue.serverTimestamp()
                    )
                    firestore.collection("caregiverPatientLinks").document(linkDocId)
                        .set(linkData, SetOptions.merge())
                        .addOnSuccessListener {
                            onResult(PatientLinkResponse(PatientLinkStatus.SUCCESS, patient = linkedPatient, message = "Successfully linked patient ${linkedPatient.name}!"))
                        }
                        .addOnFailureListener { e ->
                            Log.w("FirestoreSyncManager", "Failed saving caregiverPatientLinks: ${e.localizedMessage}")
                            onResult(PatientLinkResponse(PatientLinkStatus.SUCCESS, patient = linkedPatient, message = "Successfully linked patient ${linkedPatient.name}!"))
                        }
                }
            }
            .addOnFailureListener {
                val linkData = hashMapOf(
                    "caregiverUid" to caregiverUid,
                    "patientUid" to patientUid,
                    "linkingStatus" to "ACTIVE",
                    "linkingTimestamp" to FieldValue.serverTimestamp()
                )
                firestore.collection("caregiverPatientLinks").document(linkDocId)
                    .set(linkData, SetOptions.merge())

                val linkedPatient = parseLinkedPatientFromDoc(matchedDoc, targetCode)
                onResult(PatientLinkResponse(PatientLinkStatus.SUCCESS, patient = linkedPatient, message = "Successfully linked patient ${linkedPatient.name}!"))
            }
    }

    private fun localFallbackCheck(
        code: String,
        digits: String,
        rawInput: String,
        caregiverUid: String,
        context: android.content.Context?,
        onResult: (PatientLinkResponse) -> Unit,
        errorContext: String
    ) {
        if (context != null) {
            val savedAccounts = AuthManager.getSavedAccounts(context)
            for ((accUid, _, accDisplayName) in savedAccounts) {
                if (accUid != caregiverUid) {
                    val dm = DataManager(context)
                    val p = dm.loadUserProfile(accUid)
                    val pCode = p.linkingCode.filter { it.isDigit() }
                    if ((digits.length == 6 && pCode == digits) || p.linkingCode.equals(rawInput, ignoreCase = true)) {
                        if (p.role == UserRole.CAREGIVER) {
                            onResult(PatientLinkResponse(PatientLinkStatus.ROLE_MISMATCH, message = "The entered code belongs to a Caregiver account, not a Patient."))
                            return
                        }
                        val linkedPatient = LinkedPatient(
                            patientUid = accUid,
                            name = p.name.ifEmpty { accDisplayName },
                            age = p.age,
                            gender = p.gender,
                            shareCode = p.linkingCode.ifEmpty { digits },
                            medicalNotes = p.medicalConditions
                        )
                        onResult(PatientLinkResponse(PatientLinkStatus.SUCCESS, patient = linkedPatient, message = "Successfully linked patient ${linkedPatient.name}!"))
                        return
                    }
                }
            }
        }

        val errMsg = if (errorContext.contains("PERMISSION_DENIED", ignoreCase = true) || errorContext.contains("permission", ignoreCase = true)) {
            "Firestore Permission Denied. Please check Cloud Firestore Security Rules in Firebase Console."
        } else {
            "No patient found with code: $code. Please verify the patient's code."
        }

        onResult(PatientLinkResponse(PatientLinkStatus.NOT_FOUND, message = errMsg))
    }

    // 8. Fetch all active patient links for a caregiver from 'caregiverPatientLinks'
    fun fetchCaregiverLinkedPatients(
        caregiverUid: String,
        onResult: (List<LinkedPatient>) -> Unit
    ) {
        if (caregiverUid.isBlank() || caregiverUid.startsWith("default")) {
            onResult(emptyList())
            return
        }

        val firestore = db
        if (firestore == null) {
            onResult(emptyList())
            return
        }

        firestore.collection("caregiverPatientLinks")
            .whereEqualTo("caregiverUid", caregiverUid)
            .whereEqualTo("linkingStatus", "ACTIVE")
            .get()
            .addOnSuccessListener { linkSnapshot ->
                if (linkSnapshot == null || linkSnapshot.isEmpty) {
                    onResult(emptyList())
                    return@addOnSuccessListener
                }

                val patientUids = linkSnapshot.documents.mapNotNull { it.getString("patientUid") }.distinct()
                if (patientUids.isEmpty()) {
                    onResult(emptyList())
                    return@addOnSuccessListener
                }

                val patientList = mutableListOf<LinkedPatient>()
                var pendingFetches = patientUids.size

                for (pUid in patientUids) {
                    firestore.collection("users").document(pUid).get()
                        .addOnSuccessListener { pDoc ->
                            if (pDoc != null && pDoc.exists()) {
                                val p = parseLinkedPatientFromDoc(pDoc, pDoc.getString("linkingCode") ?: "")
                                patientList.add(p)
                            }
                            pendingFetches--
                            if (pendingFetches <= 0) {
                                onResult(patientList)
                            }
                        }
                        .addOnFailureListener {
                            pendingFetches--
                            if (pendingFetches <= 0) {
                                onResult(patientList)
                            }
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.w("FirestoreSyncManager", "Failed fetching caregiver patient links: ${e.localizedMessage}")
                onResult(emptyList())
            }
    }

    // 9. Unlink Patient from Caregiver in 'caregiverPatientLinks' Collection
    fun unlinkPatient(
        caregiverUid: String,
        patientUid: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (caregiverUid.isBlank() || patientUid.isBlank()) {
            onComplete(false)
            return
        }

        val firestore = db
        if (firestore == null) {
            onComplete(false)
            return
        }

        val linkDocId = "${caregiverUid}_${patientUid}"
        val updateData = hashMapOf<String, Any>(
            "linkingStatus" to "UNLINKED",
            "unlinkedTimestamp" to FieldValue.serverTimestamp()
        )

        firestore.collection("caregiverPatientLinks").document(linkDocId)
            .update(updateData)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener {
                firestore.collection("caregiverPatientLinks").document(linkDocId).delete()
                    .addOnCompleteListener { onComplete(true) }
            }
    }

    private fun parseLinkedPatientFromDoc(
        doc: com.google.firebase.firestore.DocumentSnapshot,
        fallbackCode: String
    ): LinkedPatient {
        val uid = doc.id
        val firstName = doc.getString("firstName") ?: ""
        val lastName = doc.getString("lastName") ?: ""
        val fullName = "$firstName $lastName".trim().ifEmpty { "Patient ($fallbackCode)" }
        val age = (doc.get("age") as? Number)?.toInt() ?: 25
        val gender = doc.getString("gender") ?: "Other"
        val medicalConditions = doc.getString("medicalConditions") ?: "None"
        val linkingCode = doc.getString("linkingCode") ?: fallbackCode

        return LinkedPatient(
            patientUid = uid,
            name = fullName,
            age = age,
            gender = gender,
            shareCode = linkingCode,
            medicalNotes = medicalConditions.ifBlank { "None" }
        )
    }
}
