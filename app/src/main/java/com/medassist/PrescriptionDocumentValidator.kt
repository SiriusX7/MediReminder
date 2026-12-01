package com.medassist

enum class DocumentType {
    PRESCRIPTION,
    MEDICAL_DOCUMENT,
    NON_MEDICAL_DOCUMENT,
    UNCERTAIN
}

data class PrescriptionClassificationResult(
    val documentType: DocumentType,
    val isPrescription: Boolean,
    val classificationReason: String,
    val medications: List<ScannedMedicineCandidate> = emptyList(),
    val requiresManualReview: Boolean = false,
    val userDisplayMessage: String = ""
)

object PrescriptionDocumentValidator {

    private val transportationKeywords = listOf(
        "pnr", "boarding", "boarding pass", "railway", "irctc", "train", "flight",
        "airline", "bus ticket", "bus route", "passenger", "booking status", "current status",
        "uts", "seat", "berth", "coach", "express", "exp", "flight no", "gate no",
        "station", "journey", "refund rules", "transaction id", "ticket details",
        "fare", "booking ref", "connecting journey", "cancel ticket", "book again"
    )

    private val foodAndProductKeywords = listOf(
        "chocolate", "cocoa", "ingredients", "nutrition facts", "calories", "sugar",
        "flavor", "net wt", "batch no", "mrp", "mfg date", "expiry date", "confectionery",
        "wrapper", "candy", "grocery", "bar code", "barcode", "snack", "serving size",
        "per serving", "carbohydrate", "fat", "protein", "manufactured by"
    )

    private val financialAndRetailKeywords = listOf(
        "receipt", "invoice", "subtotal", "amount due", "checkout", "tax invoice",
        "menu", "restaurant", "cashier", "card ending", "visa", "mastercard",
        "payment method", "thank you for shopping", "balance due", "gstin", "table no"
    )

    private val noticeAndAnnouncementKeywords = listOf(
        "notice", "announcement", "circular", "college notice", "school notice",
        "office circular", "government announcement", "event notice", "advertisement",
        "poster", "bulletin", "warning notice", "press release", "public notice"
    )

    private val bookAndAcademicKeywords = listOf(
        "textbook", "academic", "reference book", "novel", "storybook", "study material",
        "assignment", "question paper", "exam", "examination", "magazine", "printed article",
        "chapter", "edition", "publisher", "isbn", "author", "copyright", "volume", "page no",
        "table of contents", "figure", "fig."
    )

    private val nameAndListKeywords = listOf(
        "student list", "employee list", "attendance", "attendance register", "contact list",
        "signature sheet", "name label", "community list", "roll no", "enrollment",
        "designation", "sr no", "serial no", "member list"
    )

    private val generalFormAndIdentityKeywords = listOf(
        "application form", "admission form", "identity card", "id card", "certificate",
        "resume", "cv", "curriculum vitae", "official document", "printed form",
        "bank document", "financial statement", "account statement", "passbook", "cheque",
        "aadhaar", "pan card", "voter id", "driving license"
    )

    private val handwrittenNoteKeywords = listOf(
        "personal diary", "diary", "rough note", "shopping list", "to-do list", "todo",
        "calculation", "math", "equation", "memo", "grocery list"
    )

    private val medicalNonPrescriptionKeywords = listOf(
        "lab report", "laboratory report", "blood report", "diagnostic report",
        "blood test", "cbc", "esr", "crp", "ct scan", "ct chest", "x-ray", "ecg",
        "mri", "discharge summary", "diagnostic center", "test name", "observed value",
        "reference range", "units", "biological reference", "pathology", "sample collected"
    )

    private val prescriptionKeywords = listOf(
        "rx", "prescribed medicine", "prescribed medication", "prescription",
        "tab", "tablet", "cap", "capsule", "syr", "syrup", "inj", "injection",
        "1-0-1", "0-0-1", "1-1-1", "1-0-0", "0-1-0", "bd", "bid", "tds", "tid",
        "qid", "hs", "od", "sos", "take 1", "dosage", "sig", "refill"
    )

    private val adviceKeywords = listOf(
        "take the medicines", "drink warm water", "avoid cold", "avoid cold foods",
        "steam inhalation", "do steam", "take plenty of fluids", "rest and avoid",
        "eat easy to digest", "boiled rice", "take a balanced", "include fruits",
        "maintain regular", "keep the area clean", "clean the wound", "apply the ointment as prescribed",
        "return if fever persists", "follow up", "physician advice", "doctor advice",
        "take a light", "avoid oily", "eat small and frequent", "nebulization", "advice"
    )

    private val invalidMedicineNames = listOf(
        "railway", "bus", "airplane", "flight", "chocolate", "booking", "boarding",
        "passenger", "station", "pnr", "apollo", "lhospitals", "hospital", "doctor",
        "patient", "subtotal", "total", "invoice", "receipt", "unit", "department",
        "father", "spouse", "mother", "husband", "wife", "address", "phone", "mobile",
        "status", "current", "cancel", "refund", "ticket", "details", "transaction",
        "notice", "announcement", "circular", "college", "school", "university",
        "student", "employee", "attendance", "register", "roll no", "enrollment",
        "textbook", "chapter", "edition", "publisher", "assignment", "examination",
        "question", "paper", "author", "isbn", "magazine", "article", "application",
        "admission", "identity", "certificate", "resume", "diary", "to-do", "todo",
        "calculation", "equation", "math", "grocery", "take the medicines", "drink warm water",
        "steam inhalation", "warm water"
    )

    fun validateAndClassify(
        ocrText: String,
        geminiResult: PrescriptionClassificationResult?
    ): PrescriptionClassificationResult {

        val lowerText = ocrText.lowercase().trim()

        val hasTransportNoise = transportationKeywords.any { lowerText.contains(it) }
        val hasFoodNoise = foodAndProductKeywords.any { lowerText.contains(it) }
        val hasRetailNoise = financialAndRetailKeywords.any { lowerText.contains(it) }
        val hasNoticeNoise = noticeAndAnnouncementKeywords.any { lowerText.contains(it) }
        val hasBookNoise = bookAndAcademicKeywords.any { lowerText.contains(it) }
        val hasListNoise = nameAndListKeywords.any { lowerText.contains(it) }
        val hasFormNoise = generalFormAndIdentityKeywords.any { lowerText.contains(it) }
        val hasHandwrittenNoteNoise = handwrittenNoteKeywords.any { lowerText.contains(it) }
        val hasLabReportNoise = medicalNonPrescriptionKeywords.any { lowerText.contains(it) }

        val hasPrescriptionMarker = prescriptionKeywords.any {
            if (it.length <= 2) lowerText.contains(Regex("(?i)\\b$it\\b")) else lowerText.contains(it)
        } || lowerText.contains(Regex("(?i)\\b\\d+\\s*(mg|mcg|ml|g|iu)\\b"))

        val isExplicitNonMedical = hasTransportNoise || hasFoodNoise || hasRetailNoise ||
                hasNoticeNoise || hasBookNoise || hasListNoise || hasFormNoise || hasHandwrittenNoteNoise

        // 1. HARD REJECTION: Non-Medical Documents (Tickets, Packaging, Notices, Books, Lists, Forms, Diary Notes)
        if (isExplicitNonMedical && !hasPrescriptionMarker) {
            return PrescriptionClassificationResult(
                documentType = DocumentType.NON_MEDICAL_DOCUMENT,
                isPrescription = false,
                classificationReason = "The uploaded image appears to be a notice, textbook page, ticket, packaging, form, or personal note and does not contain a doctor's prescription.",
                medications = emptyList(),
                requiresManualReview = false,
                userDisplayMessage = "No prescribed medicines were detected. Please scan a doctor's prescription."
            )
        }

        // 2. REJECTION: Non-Prescription Medical Documents (Lab Reports, Diagnostic Summaries)
        if (hasLabReportNoise && !hasPrescriptionMarker) {
            return PrescriptionClassificationResult(
                documentType = DocumentType.MEDICAL_DOCUMENT,
                isPrescription = false,
                classificationReason = "The uploaded image is a medical lab or diagnostic report, but does not contain a prescribed medication section.",
                medications = emptyList(),
                requiresManualReview = true,
                userDisplayMessage = "This appears to be a medical laboratory or diagnostic report, not a prescription. No medications were extracted."
            )
        }

        // Evaluate Gemini classification if present
        if (geminiResult != null) {
            if (!geminiResult.isPrescription || geminiResult.documentType != DocumentType.PRESCRIPTION) {
                return geminiResult.copy(
                    userDisplayMessage = when (geminiResult.documentType) {
                        DocumentType.NON_MEDICAL_DOCUMENT -> "No prescribed medicines were detected. Please scan a doctor's prescription."
                        DocumentType.MEDICAL_DOCUMENT -> "This appears to be a medical report, not a prescription. No medications were extracted."
                        else -> "We could not verify this image as a prescription. Please upload a clearer image."
                    }
                )
            }

            val validMeds = filterValidMedications(geminiResult.medications)

            if (validMeds.isEmpty()) {
                return PrescriptionClassificationResult(
                    documentType = DocumentType.UNCERTAIN,
                    isPrescription = false,
                    classificationReason = "No verified prescription medicine entries could be identified from the document.",
                    medications = emptyList(),
                    requiresManualReview = true,
                    userDisplayMessage = "We could not verify this image as a prescription. Please upload a clearer image or enter medicine information manually."
                )
            }

            return geminiResult.copy(
                medications = validMeds,
                userDisplayMessage = "Extracted ${validMeds.size} prescribed medication(s) successfully."
            )
        }

        if (!hasPrescriptionMarker || ocrText.length < 15) {
            return PrescriptionClassificationResult(
                documentType = DocumentType.UNCERTAIN,
                isPrescription = false,
                classificationReason = "The image does not contain sufficient prescription characteristics.",
                medications = emptyList(),
                requiresManualReview = true,
                userDisplayMessage = "We could not verify this image as a prescription. Please upload a clearer image."
            )
        }

        return PrescriptionClassificationResult(
            documentType = DocumentType.PRESCRIPTION,
            isPrescription = true,
            classificationReason = "Prescription characteristics detected.",
            medications = emptyList(),
            requiresManualReview = false
        )
    }

    fun filterValidMedications(candidates: List<ScannedMedicineCandidate>): List<ScannedMedicineCandidate> {
        return candidates.filter { candidate ->
            val cleanName = candidate.name.trim().lowercase()

            val isAdvice = adviceKeywords.any { cleanName.contains(it) }
            val isBlacklistedName = invalidMedicineNames.any { cleanName.contains(it) || cleanName == it }

            if (isAdvice || isBlacklistedName || cleanName.length < 2) {
                return@filter false
            }

            val hasStrength = candidate.strength.isNotBlank() && candidate.strength != "500 mg" || candidate.name.contains(Regex("(?i)\\b\\d+\\s*(mg|ml|mcg|g)\\b"))
            val hasDbMatch = candidate.isDatabaseVerified || MedicineDatabase.findBestMatch(candidate.name) != null
            val hasValidForm = candidate.form != MedForm.Pill || candidate.instructions.contains(Regex("(?i)\\b(daily|1-0-1|bd|tds|hs|od)\\b"))

            hasDbMatch || hasStrength || hasValidForm
        }
    }
}
