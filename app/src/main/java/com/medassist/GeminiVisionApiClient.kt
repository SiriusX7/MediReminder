package com.medassist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object GeminiVisionApiClient {

    private val CANDIDATE_MODELS = listOf(
        "gemini-3.8-flash",
        "gemini-2.5-flash",
        "gemini-2.0-flash",
        "gemini-1.5-flash",
        "gemini-flash-latest"
    )

    suspend fun analyzePrescriptionImage(context: Context, imageUri: Uri): PrescriptionClassificationResult? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            Log.w("GeminiVisionApi", "GEMINI_API_KEY is blank, falling back to local OCR")
            return@withContext null
        }

        val base64Image = uriToBase64Jpeg(context, imageUri) ?: return@withContext null

        val prompt = """
            You are a professional medical document classifier and prescription analyzer.
            Analyze this uploaded image carefully and perform 2 tasks:
            
            TASK 1: CLASSIFY DOCUMENT TYPE
            Determine which exact category the image belongs to:
            - "PRESCRIPTION": A doctor's medical prescription or medicine label containing a prescribed medication section.
            - "MEDICAL_DOCUMENT": A medical document such as a lab test report, diagnostic report, blood test, or discharge summary, but NOT a prescription.
            - "NON_MEDICAL_DOCUMENT": Any non-prescription document including:
              1. Transportation (Railway tickets, bus tickets, flight boarding passes, PNRs, travel confirmations)
              2. Food & Products (Chocolate wrappers, food packets, candy boxes, nutrition labels, grocery packaging)
              3. Notices & Announcements (College notices, school notices, office circulars, posters, advertisements)
              4. Books & Printed Pages (Textbooks, study material, assignment pages, exam papers, magazines, newspapers)
              5. Personal Names & Lists (Student lists, employee lists, attendance registers, contact sheets, name tags)
              6. General Documents (Application forms, ID cards, certificates, resumes, bank statements, invoices)
              7. Personal Notes (Diary pages, rough notes, shopping lists, to-do lists, math calculations)
            - "UNCERTAIN": The image is unclear, blurry, incomplete, or cannot be identified.

            STRICT MANDATORY RULE:
            If "documentType" is NOT "PRESCRIPTION", "medications" MUST BE AN EMPTY ARRAY `[]` and "isPrescription" MUST BE `false`.
            A person's name, doctor's name, disease name, or medicine name mentioned in a textbook/notice/list MUST NEVER be extracted as a medication.

            Return ONLY a valid raw JSON object matching this exact structure with no extra text or markdown formatting:
            {
              "documentType": "PRESCRIPTION",
              "isPrescription": true,
              "classificationReason": "The image contains a doctor's prescription with a prescribed medication section.",
              "requiresManualReview": false,
              "medications": [
                {
                  "name": "Medicine Name (e.g. Azithromycin or Sinarest)",
                  "strength": "500 mg",
                  "form": "Pill",
                  "instructions": "Daily: 1-0-1",
                  "mealInstruction": "After food",
                  "suggestedTime24": "08:00"
                }
              ]
            }

            CLASSIFICATION EXAMPLES:
            Example 1 (Railway Ticket / PNR / Travel Pass):
            {"documentType": "NON_MEDICAL_DOCUMENT", "isPrescription": false, "classificationReason": "The image is a travel document and does not contain a prescribed-medication section.", "requiresManualReview": false, "medications": []}

            Example 2 (Chocolate / Food Packaging / Nutrition Label):
            {"documentType": "NON_MEDICAL_DOCUMENT", "isPrescription": false, "classificationReason": "The image contains food packaging rather than a doctor's prescription.", "requiresManualReview": false, "medications": []}

            Example 3 (Notice / Textbook Page / Student Name List / Application Form):
            {"documentType": "NON_MEDICAL_DOCUMENT", "isPrescription": false, "classificationReason": "The image is a notice, textbook page, name list, or general form and does not contain prescribed medications.", "requiresManualReview": false, "medications": []}

            Example 4 (Lab Report / Blood Test):
            {"documentType": "MEDICAL_DOCUMENT", "isPrescription": false, "classificationReason": "The image is a laboratory test report and does not contain prescribed medications.", "requiresManualReview": true, "medications": []}
        """.trimIndent()

        val payload = JSONObject().apply {
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()

            val textPart = JSONObject().apply {
                put("text", prompt)
            }

            val imagePart = JSONObject().apply {
                val inlineData = JSONObject().apply {
                    put("mime_type", "image/jpeg")
                    put("data", base64Image)
                }
                put("inline_data", inlineData)
            }

            parts.put(textPart)
            parts.put(imagePart)
            contentObj.put("parts", parts)
            contents.put(contentObj)
            put("contents", contents)
        }

        val payloadBytes = payload.toString().toByteArray(Charsets.UTF_8)

        for (modelName in CANDIDATE_MODELS) {
            try {
                val urlString = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
                val url = URL(urlString)

                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-goog-api-key", apiKey)
                    setRequestProperty("x-api-key", apiKey)
                    doOutput = true
                }

                connection.outputStream.use { os ->
                    os.write(payloadBytes)
                }

                val responseCode = connection.responseCode
                if (responseCode == 200) {
                    val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                    val responseJson = JSONObject(responseText)

                    val candidatesArray = responseJson.optJSONArray("candidates")
                    if (candidatesArray != null && candidatesArray.length() > 0) {
                        val firstCandidate = candidatesArray.getJSONObject(0)
                        val content = firstCandidate.optJSONObject("content")
                        val responseParts = content?.optJSONArray("parts")

                        if (responseParts != null && responseParts.length() > 0) {
                            var jsonText = responseParts.getJSONObject(0).optString("text").trim()

                            if (jsonText.startsWith("```")) {
                                jsonText = jsonText.replace(Regex("^```[a-z]*\\s*"), "").replace(Regex("\\s*```$"), "").trim()
                            }

                            val startIndex = jsonText.indexOf("{")
                            val endIndex = jsonText.lastIndexOf("}")
                            if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                                jsonText = jsonText.substring(startIndex, endIndex + 1)
                                val rootObj = JSONObject(jsonText)

                                val docTypeStr = rootObj.optString("documentType", "UNCERTAIN").uppercase()
                                val docType = try { DocumentType.valueOf(docTypeStr) } catch (_: Exception) { DocumentType.UNCERTAIN }
                                val isPrescription = rootObj.optBoolean("isPrescription", docType == DocumentType.PRESCRIPTION)
                                val reason = rootObj.optString("classificationReason", "Document classified as $docType")
                                val requiresReview = rootObj.optBoolean("requiresManualReview", !isPrescription)

                                val medicineArray = rootObj.optJSONArray("medications")
                                val resultList = mutableListOf<ScannedMedicineCandidate>()

                                if (medicineArray != null && isPrescription) {
                                    for (i in 0 until medicineArray.length()) {
                                        val item = medicineArray.getJSONObject(i)
                                        val name = item.optString("name").trim()
                                        val formStr = item.optString("form").trim()
                                        val instructions = item.optString("instructions").trim()
                                        val rawStrength = item.optString("strength").trim()
                                        val rawMealInst = item.optString("mealInstruction").trim()

                                        val form = when {
                                            formStr.contains("Syrup", ignoreCase = true) -> MedForm.Syrup
                                            formStr.contains("Injection", ignoreCase = true) -> MedForm.Injection
                                            formStr.contains("Drop", ignoreCase = true) -> MedForm.Drops
                                            formStr.contains("Inhaler", ignoreCase = true) -> MedForm.Inhaler
                                            formStr.contains("Powder", ignoreCase = true) -> MedForm.Powder
                                            else -> MedForm.Pill
                                        }

                                        val parsedStrength = rawStrength.ifEmpty {
                                            PrescriptionNlpProcessor.extractStrength("$name $instructions")
                                        }
                                        val parsedMealInst = rawMealInst.ifEmpty {
                                            PrescriptionNlpProcessor.extractMealInstruction("$name $instructions")
                                        }
                                        val parsedSchedule = PrescriptionNlpProcessor.extractSchedule(instructions)
                                        val rawDuration = item.optInt("durationDays", PrescriptionNlpProcessor.extractDurationDays(instructions))
                                        val durationDays = if (rawDuration in 1..365) rawDuration else PrescriptionNlpProcessor.extractDurationDays(instructions)
                                        val calculatedStock = parsedSchedule.dosesPerDay * durationDays

                                        if (name.isNotBlank()) {
                                            resultList.add(
                                                ScannedMedicineCandidate(
                                                    name = name,
                                                    instructions = parsedSchedule.instructionLabel.ifEmpty { instructions.ifEmpty { "Take as directed" } },
                                                    form = form,
                                                    strength = parsedStrength,
                                                    mealInstruction = parsedMealInst,
                                                    frequency = parsedSchedule.frequency,
                                                    suggestedTime24 = parsedSchedule.time24,
                                                    quantity = parsedSchedule.quantity,
                                                    isDatabaseVerified = true,
                                                    genericSalt = "",
                                                    apiSource = "Gemini AI ($modelName)",
                                                    dosesPerDay = parsedSchedule.dosesPerDay,
                                                    doseTimes = parsedSchedule.doseTimes,
                                                    durationDays = durationDays,
                                                    calculatedStock = calculatedStock
                                                )
                                            )
                                        }
                                    }
                                }

                                Log.d("GeminiVisionApi", "Gemini AI ($modelName) classified document as $docType (isPrescription=$isPrescription)")
                                return@withContext PrescriptionClassificationResult(
                                    documentType = docType,
                                    isPrescription = isPrescription,
                                    classificationReason = reason,
                                    medications = resultList,
                                    requiresManualReview = requiresReview
                                )
                            }
                        }
                    }
                } else {
                    val errText = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    Log.w("GeminiVisionApi", "Gemini API ($modelName) HTTP Error $responseCode: $errText")
                }
            } catch (e: Exception) {
                Log.w("GeminiVisionApi", "Gemini API ($modelName) Exception: ${e.localizedMessage}")
            }
        }
        null
    }

    private fun uriToBase64Jpeg(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return null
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

            val orientedBitmap = Bitmap.createBitmap(originalBitmap, 0, 0, width, height, matrix, true)

            val outputStream = ByteArrayOutputStream()
            orientedBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            val outputBytes = outputStream.toByteArray()

            Base64.encodeToString(outputBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("GeminiVisionApi", "Error preparing base64 JPEG: ${e.localizedMessage}")
            null
        }
    }
}
