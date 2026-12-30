package com.pharmalens.app.data.remote

import android.util.Base64
import com.pharmalens.app.data.model.AiParsedPrescription
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Live AI Prescription Reader powered by Gemini Vision API.
 * Extracts doctor details, patient metadata, and ALL medication lines in exact
 * top-to-bottom order along with clinical dispensing & medicine-cover schedule fields.
 */
class GeminiPrescriptionReader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun parsePrescriptionImage(
        imageFile: File,
        apiKey: String,
        model: String = DEFAULT_MODEL
    ): Result<AiParsedPrescription> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        if (!imageFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("Prescription image file not found."))
        }

        runCatching {
            val imageBytes = imageFile.readBytes()
            val mimeType = detectImageMimeType(imageBytes)
            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val requestPayload = buildRequestBody(base64Image, mimeType)

            val candidateModels = listOf(
                model,
                "gemini-3.6-flash",
                "gemini-3.1-flash-lite",
                "gemini-2.5-flash-lite"
            ).distinct()
            var lastError: String? = null

            for (candidate in candidateModels) {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$candidate:generateContent?key=$apiKey"

                // Retry once on transient overload (503/429/5xx), then fall back to next model.
                for (attempt in 1..2) {
                    val request = Request.Builder()
                        .url(url)
                        .post(requestPayload.toString().toRequestBody("application/json".toMediaType()))
                        .build()

                    val retryAfterError = client.newCall(request).execute().use { response ->
                        val rawBody = response.body.string()
                        if (response.isSuccessful) {
                            val root = json.parseToJsonElement(rawBody).jsonObject
                            val textPayload = extractCandidateText(root)
                                ?: error("Gemini returned no structured prescription text.")
                            return@runCatching json.decodeFromString(AiParsedPrescription.serializer(), textPayload)
                        }
                        val errMsg = "Gemini API error (${response.code}): ${rawBody.take(240)}"
                        lastError = errMsg
                        when (response.code) {
                            404 -> false // Model unavailable; skip directly to next fallback model
                            429, 500, 502, 503, 504 -> true // Transient overload; retry then fallback
                            else -> error(errMsg) // Auth / bad request: fail fast
                        }
                    }

                    if (!retryAfterError) break
                    if (attempt == 1) delay(1_200L)
                }
            }
            error(lastError ?: "Gemini API request failed.")
        }
    }

    private fun detectImageMimeType(bytes: ByteArray): String = when {
        bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() -> "image/png"
        bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte() -> "image/webp"
        else -> "image/jpeg"
    }

    private fun extractCandidateText(root: JsonObject): String? {
        val candidates = root["candidates"]?.jsonArray ?: return null
        val first = candidates.firstOrNull()?.jsonObject ?: return null
        val content = first["content"]?.jsonObject ?: return null
        val parts = content["parts"]?.jsonArray ?: return null
        return parts.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
    }

    private fun buildRequestBody(base64Image: String, mimeType: String): JsonObject {
        val prompt = """
            You are a careful clinical pharmacy prescription reader.
            Extract the prescriber (doctorName), clinicName, patientName, patientAge, prescriptionDate (YYYY.MM.DD if written), and EVERY medication line from top to bottom in exact sequential order (lineOrder = 1, 2, 3...).
            Do NOT skip or merge lines when multiple medicines are present.
            For each medication line extract:
            - form (Tablet, Capsule, Syrup, Inhaler, Cream, Injection, Drops)
            - medicineName (clean drug name without prefix like Tab./Cap.)
            - strength (e.g. 500 mg)
            - doseText (single dose written, e.g. 1g, 2 tablets, 5 ml)
            - direction (frequency code or wording, e.g. tds, bd, od, qds, nocte, eod, sos)
            - duration (treatment period, e.g. 5 days, 7 days, 2 weeks)
            - quantity (total units to dispense as integer, e.g. 30)
            - unit (tablets, capsules, ml, inhalers)
            - mealType (After meal, Before meal, With meal, or empty if not stated)
            - scheduleType (DAILY, EOD, or SOS)
            - sosReason (if SOS/PRN reason is written)
            - drugCategoryFlag (e.g. Antibiotics or Diuretics if applicable, else empty)
            - morningDose, afternoonDose, eveningDose, nightDose (units per time slot as strings like "2" or "" if omitted; e.g. 1g of 500mg tds => morningDose="2", afternoonDose="2", eveningDose="", nightDose="2")
            - atATimeDose and everyHours (only if interval dosing like every 6 hours is used)
            Never guess an unclear strength or quantity: if any strength, dosage, or quantity is smudged or ambiguous, set isUnclear=true, leave strength empty if unreadable, and explain why in unclearReason.
            Return JSON matching the schema.
        """.trimIndent()

        return buildJsonObject {
            put("system_instruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject {
                        put("text", JsonPrimitive("Extract only what is visibly written on the prescription image as strict JSON matching the schema. Never substitute default medicines."))
                    })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(prompt)) })
                        add(buildJsonObject {
                            put("inline_data", buildJsonObject {
                                put("mime_type", JsonPrimitive(mimeType))
                                put("data", JsonPrimitive(base64Image))
                            })
                        })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("responseMimeType", JsonPrimitive("application/json"))
                put("responseSchema", buildSchema())
            })
        }
    }

    private fun buildSchema(): JsonObject = buildJsonObject {
        put("type", JsonPrimitive("OBJECT"))
        put("properties", buildJsonObject {
            put("patientName", stringProp())
            put("patientAge", intProp())
            put("doctorName", stringProp())
            put("clinicName", stringProp())
            put("prescriptionDate", stringProp())
            put("priority", stringProp())
            put("lines", buildJsonObject {
                put("type", JsonPrimitive("ARRAY"))
                put("items", buildJsonObject {
                    put("type", JsonPrimitive("OBJECT"))
                    put("properties", buildJsonObject {
                        put("lineOrder", intProp())
                        put("rawWrittenText", stringProp())
                        put("medicineName", stringProp())
                        put("strength", stringProp())
                        put("form", stringProp())
                        put("doseText", stringProp())
                        put("direction", stringProp())
                        put("duration", stringProp())
                        put("quantity", intProp())
                        put("unit", stringProp())
                        put("mealType", stringProp())
                        put("scheduleType", stringProp())
                        put("sosReason", stringProp())
                        put("drugCategoryFlag", stringProp())
                        put("morningDose", stringProp())
                        put("afternoonDose", stringProp())
                        put("eveningDose", stringProp())
                        put("nightDose", stringProp())
                        put("atATimeDose", stringProp())
                        put("everyHours", stringProp())
                        put("isUnclear", buildJsonObject { put("type", JsonPrimitive("BOOLEAN")) })
                        put("unclearReason", stringProp())
                    })
                    put("required", JsonArray(listOf(
                        JsonPrimitive("lineOrder"),
                        JsonPrimitive("rawWrittenText"),
                        JsonPrimitive("medicineName"),
                        JsonPrimitive("quantity"),
                        JsonPrimitive("isUnclear")
                    )))
                })
            })
        })
        put("required", JsonArray(listOf(
            JsonPrimitive("doctorName"),
            JsonPrimitive("patientName"),
            JsonPrimitive("lines")
        )))
    }

    private fun stringProp() = buildJsonObject { put("type", JsonPrimitive("STRING")) }
    private fun intProp() = buildJsonObject { put("type", JsonPrimitive("INTEGER")) }

    private companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    }
}
