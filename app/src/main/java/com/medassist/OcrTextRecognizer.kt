package com.medassist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume

data class ScannedMedicineCandidate(
    val name: String,
    val instructions: String,
    val form: MedForm,
    val strength: String = "500 mg",
    val mealInstruction: String = "After food",
    val frequency: Frequency = Frequency(type = FrequencyType.Everyday),
    val suggestedTime24: String = "08:00",
    val quantity: Int = 1,
    val isDatabaseVerified: Boolean = false,
    val genericSalt: String = "",
    val apiSource: String = "Local DB",
    val dosesPerDay: Int = 1,
    val doseTimes: List<String> = listOf("08:00"),
    val durationDays: Int = 0,
    val calculatedStock: Int = 0
)

data class ParsedSchedule(
    val frequency: Frequency = Frequency(type = FrequencyType.Everyday),
    val time24: String = "08:00",
    val quantity: Int = 1,
    val instructionLabel: String = "Take as directed",
    val dosesPerDay: Int = 1,
    val doseTimes: List<String> = listOf("08:00"),
    val durationDays: Int = 0,
    val calculatedStock: Int = 0
)

object PrescriptionNlpProcessor {

    fun extractStrength(text: String): String {
        val match = Regex("(?i)\\b(\\d+(\\.\\d+)?\\s*(mg|g|mcg|ml|iu|k iu|mEq|%))\\b").find(text)
        return match?.value?.replace(Regex("\\s+"), " ")?.lowercase()?.replace("mg", " mg")?.replace("ml", " ml")?.trim() ?: "500 mg"
    }

    fun extractMealInstruction(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("before food") || lower.contains("before meal") || lower.contains("before meals") ||
            lower.contains("before breakfast") || lower.contains("empty stomach") || lower.contains("a.c.") ||
            lower.contains(Regex("\\bac\\b")) -> "Before food"

            lower.contains("after food") || lower.contains("after meal") || lower.contains("after meals") ||
            lower.contains("after breakfast") || lower.contains("after lunch") || lower.contains("after dinner") ||
            lower.contains("p.c.") || lower.contains(Regex("\\bpc\\b")) -> "After food"

            lower.contains("with food") || lower.contains("with meal") || lower.contains("with meals") -> "With food"

            else -> "After food"
        }
    }

    fun extractDurationDays(text: String): Int {
        val lower = text.lowercase()
        val match = Regex("(?i)(\\bx\\s*(\\d+)\\s*days?\\b|\\bfor\\s+(\\d+)\\s*days?\\b|\\b(\\d+)\\s*days?\\b)").find(lower)
        if (match != null) {
            val numStr = match.groupValues.firstOrNull { it.toIntOrNull() != null && it.toInt() in 1..365 }
            val days = numStr?.toIntOrNull()
            if (days != null && days in 1..365) return days
        }
        return 0
    }

    fun extractSchedule(text: String): ParsedSchedule {
        val lower = text.lowercase()
        val days = extractDurationDays(text)

        return when {
            // 1-1-1 / TDS / TID / Thrice Daily / Thrice a day
            lower.contains("1-1-1") || lower.contains("tds") || lower.contains("tid") ||
            lower.contains("thrice a day") || lower.contains("thrice daily") || lower.contains("3 times") || lower.contains("three times") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = "Daily: 1-1-1 (Morning, Afternoon & Night)",
                    dosesPerDay = 3,
                    doseTimes = listOf("08:00", "14:00", "20:00"),
                    durationDays = days,
                    calculatedStock = days * 3 * 1
                )
            }

            // 1-0-1 / BD / BID / Twice Daily / Twice a day / Morning & Night / Morning & Evening
            lower.contains("1-0-1") || lower.contains("bd") || lower.contains("bid") ||
            lower.contains("twice a day") || lower.contains("twice daily") || lower.contains("2 times") ||
            lower.contains("morning & night") || lower.contains("morning, 1 night") || lower.contains("morning & evening") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = "Daily: 1-0-1 (Morning & Evening)",
                    dosesPerDay = 2,
                    doseTimes = listOf("08:00", "20:00"),
                    durationDays = days,
                    calculatedStock = days * 2 * 1
                )
            }

            // 0-0-1 / HS / Bedtime / Night / At Night
            lower.contains("0-0-1") || lower.contains("hs") || lower.contains("bedtime") ||
            lower.contains("at night") || lower.contains("once at night") || lower.contains("night") || lower.contains("od (night)") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "21:00",
                    quantity = 1,
                    instructionLabel = "Daily: 0-0-1 (Bedtime)",
                    dosesPerDay = 1,
                    doseTimes = listOf("21:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }

            // 1-0-0 / OD / Morning / Once daily / Once a day / Before breakfast
            lower.contains("1-0-0") || lower.contains("od") || lower.contains("once a day") ||
            lower.contains("once daily") || lower.contains("morning") || lower.contains("before breakfast") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = "Daily: 1-0-0 (Morning)",
                    dosesPerDay = 1,
                    doseTimes = listOf("08:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }

            // 0-1-0 / Afternoon
            lower.contains("0-1-0") || lower.contains("afternoon") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "14:00",
                    quantity = 1,
                    instructionLabel = "Daily: 0-1-0 (Afternoon)",
                    dosesPerDay = 1,
                    doseTimes = listOf("14:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }

            // SOS / As needed / If required
            lower.contains("sos") || lower.contains("as needed") || lower.contains("if required") || lower.contains("if fever") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = "SOS (As needed)",
                    dosesPerDay = 1,
                    doseTimes = listOf("08:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }

            // Every other day / Alt / QOD / Once weekly
            lower.contains("every other day") || lower.contains("alternate day") || lower.contains("qod") || lower.contains("once weekly") -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.EveryOther),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = if (lower.contains("weekly")) "Once weekly" else "Every other day",
                    dosesPerDay = 1,
                    doseTimes = listOf("08:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }

            else -> {
                ParsedSchedule(
                    frequency = Frequency(type = FrequencyType.Everyday),
                    time24 = "08:00",
                    quantity = 1,
                    instructionLabel = if (text.isNotBlank()) text else "Take as directed",
                    dosesPerDay = 1,
                    doseTimes = listOf("08:00"),
                    durationDays = days,
                    calculatedStock = days * 1 * 1
                )
            }
        }
    }
}

data class ParsedMedicineInfo(
    val name: String = "",
    val instructions: String = "",
    val quantity: Int = 1,
    val form: MedForm = MedForm.Pill,
    val rawText: String = "",
    val isValidPrescription: Boolean = false,
    val candidates: List<ScannedMedicineCandidate> = emptyList(),
)

object OcrTextRecognizer {

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): PrescriptionClassificationResult? {
        // 1. Primary: Query Gemini Vision AI for structured classification and medicine extraction
        try {
            val geminiResult = GeminiVisionApiClient.analyzePrescriptionImage(context, uri)
            if (geminiResult != null) {
                val validated = PrescriptionDocumentValidator.validateAndClassify("", geminiResult)
                return validated
            }
        } catch (e: Exception) {
            Log.e("OcrTextRecognizer", "Gemini vision recognition error: ${e.localizedMessage}")
        }

        // 2. Secondary / Offline Fallback: Local ML Kit OCR + PrescriptionDocumentValidator
        return suspendCancellableCoroutine { continuation ->
            try {
                val bitmap = getOrientedBitmap(context, uri)
                val image = if (bitmap != null) {
                    InputImage.fromBitmap(bitmap, 0)
                } else {
                    InputImage.fromFilePath(context, uri)
                }

                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        CoroutineScope(Dispatchers.Default).launch {
                            try {
                                val ocrText = visionText.text
                                val parsedMeds = parsePrescriptionText(visionText)
                                val validated = PrescriptionDocumentValidator.validateAndClassify(
                                    ocrText = ocrText,
                                    geminiResult = null
                                )
                                val resultWithMeds = if (validated.isPrescription) {
                                    val filteredMeds = PrescriptionDocumentValidator.filterValidMedications(parsedMeds.candidates)
                                    if (filteredMeds.isNotEmpty()) {
                                        validated.copy(medications = filteredMeds)
                                    } else {
                                        PrescriptionClassificationResult(
                                            documentType = DocumentType.UNCERTAIN,
                                            isPrescription = false,
                                            classificationReason = "No verified prescription entries found in document.",
                                            medications = emptyList(),
                                            requiresManualReview = true,
                                            userDisplayMessage = "We could not verify this image as a prescription. Please upload a clearer image or enter medicine information manually."
                                        )
                                    }
                                } else {
                                    validated
                                }

                                if (continuation.isActive) {
                                    continuation.resume(resultWithMeds)
                                }
                            } catch (e: Exception) {
                                Log.e("OcrTextRecognizer", "Error parsing OCR text: ${e.localizedMessage}")
                                if (continuation.isActive) {
                                    continuation.resume(null)
                                }
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("OcrTextRecognizer", "ML Kit OCR process failed: ${e.localizedMessage}")
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
            } catch (e: Exception) {
                Log.e("OcrTextRecognizer", "Local ML Kit initialization error: ${e.localizedMessage}")
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
        }
    }

    private fun getOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return null

            val orientation = try {
                ByteArrayInputStream(bytes).use { bais ->
                    val exif = ExifInterface(bais)
                    exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

            val rotationDegrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }

            val maxDimension = 1280
            val width = originalBitmap.width
            val height = originalBitmap.height
            val scale = (maxDimension.toFloat() / maxOf(width, height)).coerceAtMost(1.0f)

            val matrix = Matrix().apply {
                if (scale < 1.0f) {
                    postScale(scale, scale)
                }
                if (rotationDegrees != 0) {
                    postRotate(rotationDegrees.toFloat())
                }
            }

            Bitmap.createBitmap(originalBitmap, 0, 0, width, height, matrix, true)
        } catch (e: Exception) {
            Log.e("OcrTextRecognizer", "Error loading bitmap: ${e.localizedMessage}")
            null
        }
    }

    private data class LineInfo(
        val text: String,
        val top: Int,
        val left: Int,
    )

    private suspend fun parsePrescriptionText(visionText: Text): ParsedMedicineInfo {
        val rawText = visionText.text
        if (rawText.isBlank()) return ParsedMedicineInfo(isValidPrescription = false)

        // Extract lines with bounding box positions to reconstruct row reading order
        val lineItems = visionText.textBlocks.flatMap { block ->
            block.lines
        }.mapNotNull { line ->
            val text = line.text.trim()
            val box = line.boundingBox
            if (text.isNotBlank() && box != null) {
                LineInfo(text = text, top = box.top, left = box.left)
            } else null
        }

        val sortedLines = mutableListOf<String>()
        if (lineItems.isNotEmpty()) {
            val groupedRows = lineItems.groupBy { lineInfo ->
                lineInfo.top / 24
            }.entries.sortedBy { it.key }

            for (row in groupedRows) {
                val rowText = row.value.sortedBy { it.left }.joinToString(" ") { it.text }
                if (rowText.isNotBlank()) {
                    sortedLines.add(rowText.trim())
                }
            }
        }

        val lines = if (sortedLines.isNotEmpty()) sortedLines else visionText.textBlocks.flatMap { block ->
            block.lines.map { it.text.trim() }
        }.filter { it.isNotBlank() }

        if (lines.isEmpty()) return ParsedMedicineInfo(rawText = rawText, isValidPrescription = false)

        val lowerText = rawText.lowercase()

        // Explicit non-medical terms (e.g. store receipts, invoices)
        val nonMedicalKeywords = listOf(
            "receipt", "subtotal", "total $", "amount due", "invoice", "cashier",
            "checkout", "payment method", "card ending", "visa", "mastercard",
            "thank you for shopping", "balance due"
        )

        // Medical/Prescription terms & abbreviations
        val medicalIndicators = listOf(
            "rx", "dr", "doctor", "clinic", "hospital", "patient", "pt", "pharmacy",
            "tab", "tablet", "tablets", "cap", "capsule", "capsules", "pill", "pills",
            "syr", "syrup", "syp", "susp", "suspension", "inj", "injection", "vial",
            "drop", "drops", "inhaler", "ointment", "cream", "powder", "dose", "dosage",
            "mg", "mcg", "ml", "g", "iu", "tsp", "tbsp", "take", "sig", "qty", "quantity",
            "refill", "dispense", "daily", "day", "days", "night", "morning", "evening",
            "after", "before", "meal", "food", "bedtime", "1-0-1", "0-0-1", "1-1-1", "1-0-0",
            "od", "bd", "bid", "tid", "tds", "qid", "hs", "sos", "po", "prn", "stat", "med", "medicine",
            "treatment", "limcee", "shelcal", "zincovit", "paracetamol", "montelukast", "azithromycin", "sinarest"
        )

        val containsMedicalIndicator = medicalIndicators.any { indicator ->
            if (indicator.length <= 2) {
                lowerText.contains(Regex("(?i)\\b$indicator\\b"))
            } else {
                lowerText.contains(indicator)
            }
        } || lowerText.contains(Regex("(?i)\\b\\d+\\s*(mg|mcg|ml|g|iu)\\b"))
          || lowerText.contains(Regex("\\b[0-1]-[0-1]-[0-1]\\b"))

        val isExplicitNonMedical = nonMedicalKeywords.any { lowerText.contains(it) } && !containsMedicalIndicator

        val isValidPrescription = containsMedicalIndicator || (!isExplicitNonMedical && lines.isNotEmpty())
        if (!isValidPrescription) {
            return ParsedMedicineInfo(rawText = rawText, isValidPrescription = false)
        }

        val ignoreSectionHeaderKeywords = listOf(
            "investigation", "investigations", "cbp", "crp", "ct chest", "ct scan",
            "x-ray", "ecg", "mri", "blood test", "monitoring", "pulse oxymeter",
            "warning", "spo2", "fever", "breathless", "consult", "home care",
            "treatment", "advice", "sunshine", "hospitals", "hospital", "physician",
            "date", "page", "phone", "address", "dr.", "dr", "doctor", "patient", "pt name",
            "clinic", "diagnosis", "age", "sex", "gender", "signature", "reg no", "receipt",
            "subtotal", "total", "invoice", "tel", "dengue", "antigen", "rt pcr", "rtpcr",
            "fever profile", "cbc", "esr", "cue", "widal", "sgpt", "smear", "steam inhalation",
            "inhalation", "isolate", "cold water", "hospitalised", "symptoms", "saturation",
            "lab test", "lab tests", "laboratory", "drug allergies", "allergies", "doctor's advice",
            "doctors advice", "follow up", "follow-up", "description"
        )

        val candidates = mutableListOf<ScannedMedicineCandidate>()

        val freqKeywords = listOf(
            "twice a day", "once a day", "thrice a day", "once at night",
            "once daily", "twice daily", "thrice daily", "once a week",
            "twice a week", "as per physician", "daily", "every day",
            "after meal", "before meal", "after food", "before food",
            "after meals", "before meals", "1-0-1", "0-0-1", "1-1-1", "1-0-0",
            "0-1-0", "bd", "tds", "qid", "od", "hs", "sos", "stat"
        )

        var inNonMedicineSection = false

        for (line in lines) {
            val lowerLine = line.lowercase().trim()

            // Check if we entered a non-medicine section (e.g. Lab Test, Doctor's Advice, Follow Up)
            if (lowerLine.contains("lab test") || lowerLine.contains("doctor's advice") ||
                lowerLine.contains("doctors advice") || lowerLine.contains("drug allergies") ||
                lowerLine.contains("follow up") || lowerLine.contains("description")) {
                if (!lowerLine.contains("tablet") && !lowerLine.contains("1-0-1")) {
                    inNonMedicineSection = true
                    continue
                }
            }

            // Reset section if we enter Prescribed Medicines or Treatment
            if (lowerLine.contains("prescribed medicine") || lowerLine.contains("treatment") || lowerLine.contains("rx")) {
                inNonMedicineSection = false
                continue
            }

            if (inNonMedicineSection) {
                continue
            }

            // Skip lab test lines or known header keywords
            val isIgnoredHeader = ignoreSectionHeaderKeywords.any { header ->
                lowerLine.startsWith(header) || lowerLine == header || (lowerLine.contains(" $header ") && !lowerLine.contains("mg") && !lowerLine.contains("ml"))
            }
            if (isIgnoredHeader && !lowerLine.contains("twice") && !lowerLine.contains("once") && !lowerLine.contains("thrice") && !lowerLine.contains("1-0-1")) {
                continue
            }

            // Check if line looks like a medicine entry
            val hasNumBullet = lowerLine.matches(Regex("^[0-9]+[.)]\\s*.*"))
            val hasFormPrefix = lowerLine.contains(Regex("(?i)\\b(t\\.|tab|tab\\.|cap|cap\\.|syr|syr\\.|syp|inj|inj\\.|capsule|tablet|syrup|injection)\\b"))
            val hasFrequency = freqKeywords.any { lowerLine.contains(it) }
            val hasDosageMetric = lowerLine.contains(Regex("(?i)\\b\\d+(\\.\\d+)?\\s*(mg|g|mcg|ml|iu|mEq)\\b"))

            if (hasNumBullet || hasFormPrefix || hasFrequency || hasDosageMetric) {
                // Determine Form
                val form = when {
                    lowerLine.contains("syr") || lowerLine.contains("syp") || lowerLine.contains("syrup") -> MedForm.Syrup
                    lowerLine.contains("inj") || lowerLine.contains("injection") || lowerLine.contains("vial") -> MedForm.Injection
                    lowerLine.contains("drop") -> MedForm.Drops
                    lowerLine.contains("inhaler") -> MedForm.Inhaler
                    lowerLine.contains("powder") -> MedForm.Powder
                    else -> MedForm.Pill
                }

                // Clean up prefix (e.g. "1. TABLET SINAREST 100MG" -> "SINAREST 100MG")
                var cleanedLine = line.replace(Regex("^[0-9]+[.)]\\s*"), "").trim()
                cleanedLine = cleanedLine.replace(Regex("(?i)\\b(tablets?|capsules?|syrups?|injections?|tab|cap|syr|syp|inj)\\b\\.?\\s*"), "").trim()
                cleanedLine = cleanedLine.replace(Regex("(?i)^[tcsi]\\.\\s*"), "").trim()

                var matchedInstruction = ""
                var nameOnly = cleanedLine

                for (freq in freqKeywords) {
                    val idx = nameOnly.lowercase().indexOf(freq)
                    if (idx != -1) {
                        matchedInstruction = nameOnly.substring(idx).trim()
                        nameOnly = nameOnly.substring(0, idx).trim()
                        break
                    }
                }

                nameOnly = nameOnly.trim().trimEnd('-', ',', '.', ' ', ':')

                val sanitizedName = sanitizeMedicineName(nameOnly)
                val isNameIgnored = ignoreSectionHeaderKeywords.any { it.equals(sanitizedName, ignoreCase = true) }

                // Database Fuzzy Matching Lookup
                val dbMatch = MedicineDatabase.findBestMatch(line) ?: MedicineDatabase.findBestMatch(sanitizedName)

                var finalName: String
                var finalForm: MedForm
                var isVerified: Boolean
                var genericSalt: String
                var apiSource: String

                if (dbMatch != null) {
                    finalName = sanitizedName.ifEmpty { dbMatch.entity.brandName }
                    finalForm = if (form != MedForm.Pill) form else dbMatch.entity.defaultForm
                    isVerified = true
                    genericSalt = dbMatch.entity.genericSalt
                    apiSource = "Local DB"
                } else {
                    // Query free Online APIs (OpenFDA & RxNorm) as online fallback
                    val onlineMatch = OnlineMedicineApiClient.searchOnline(sanitizedName)
                    if (onlineMatch != null) {
                        finalName = onlineMatch.candidate.name
                        finalForm = onlineMatch.candidate.form
                        isVerified = true
                        genericSalt = onlineMatch.candidate.genericSalt
                        apiSource = onlineMatch.apiSource
                    } else {
                        finalName = sanitizedName
                        finalForm = form
                        isVerified = false
                        genericSalt = ""
                        apiSource = "Local DB"
                    }
                }

                if (finalName.length >= 2 && !isNameIgnored) {
                    if (candidates.none { it.name.equals(finalName, ignoreCase = true) }) {
                        val parsedStrength = PrescriptionNlpProcessor.extractStrength(line)
                        val parsedMealInst = PrescriptionNlpProcessor.extractMealInstruction(line)
                        val parsedSchedule = PrescriptionNlpProcessor.extractSchedule(matchedInstruction.ifEmpty { line })

                        candidates.add(
                            ScannedMedicineCandidate(
                                name = finalName,
                                instructions = parsedSchedule.instructionLabel,
                                form = finalForm,
                                strength = parsedStrength,
                                mealInstruction = parsedMealInst,
                                frequency = parsedSchedule.frequency,
                                suggestedTime24 = parsedSchedule.time24,
                                quantity = parsedSchedule.quantity,
                                isDatabaseVerified = isVerified,
                                genericSalt = genericSalt,
                                apiSource = apiSource
                            )
                        )
                    }
                }
            }
        }

        val firstCandidate = candidates.firstOrNull()

        return ParsedMedicineInfo(
            name = firstCandidate?.name ?: "",
            instructions = firstCandidate?.instructions ?: "Take as directed",
            quantity = firstCandidate?.quantity ?: 1,
            form = firstCandidate?.form ?: MedForm.Pill,
            rawText = rawText,
            isValidPrescription = true,
            candidates = candidates,
        )
    }

    private fun sanitizeMedicineName(rawName: String): String {
        var name = rawName

        val noisePatterns = listOf(
            "(?i)\\bfilm[- ]coated\\b",
            "(?i)\\bfilm[- ]c\\b",
            "(?i)\\bdihydrate\\b",
            "(?i)\\bmonohydrate\\b",
            "(?i)\\bhydrochloride\\b",
            "(?i)\\bhcl\\b",
            "(?i)\\bip\\b",
            "(?i)\\bbp\\b",
            "(?i)\\busp\\b",
            "(?i)\\b1\\s*tab\\b",
            "(?i)\\b1\\s*cap\\b",
            "(?i)\\btablets?\\b",
            "(?i)\\bcapsules?\\b",
            "(?i)\\bsyrup\\b",
            "(?i)\\binjection\\b",
            "(?i)\\bdispersible\\b",
            "(?i)\\bsustained\\s*release\\b",
            "(?i)\\bsr\\b",
            "(?i)\\ber\\b",
            "(?i)\\bxl\\b"
        )

        for (pattern in noisePatterns) {
            name = name.replace(Regex(pattern), "")
        }

        name = name.replace(Regex("\\s+"), " ").trim().trimEnd('-', ',', '.', ' ', ':')

        return name.ifEmpty { rawName }
    }
}
