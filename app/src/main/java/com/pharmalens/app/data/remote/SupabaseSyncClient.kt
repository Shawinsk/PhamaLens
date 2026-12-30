package com.pharmalens.app.data.remote

import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.model.StockDeduction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Shared Pharmacy Database client backed by Supabase PostgREST & RPC
 * (Brand Book p. 11 planned integration).
 * Operates as an optional sync layer on top of the local Room database.
 */
class SupabaseSyncClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun syncIssueCommit(
        supabaseUrl: String,
        anonKey: String,
        record: IssueRecordEntity,
        deductions: List<StockDeduction>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (supabaseUrl.isBlank() || anonKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        }

        runCatching {
            val payload = buildJsonObject {
                put("record_id", record.id)
                put("prescription_code", record.prescriptionCode)
                put("patient_name", record.patientName)
                put("pharmacist_name", record.pharmacistName)
                put("mode", record.mode.label)
                put("deductions", buildJsonArray {
                    for (d in deductions) {
                        add(buildJsonObject {
                            put("item_id", d.itemId)
                            put("quantity_deducted", d.quantityDeducted)
                        })
                    }
                })
                put("held_lines_json", record.heldLinesJson)
            }

            val request = Request.Builder()
                .url("${supabaseUrl.trimEnd('/')}/rest/v1/rpc/commit_pharmalens_issue")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Supabase sync failed (${response.code}): ${response.body.string().take(160)}")
                }
            }
        }
    }

    suspend fun pingConnection(supabaseUrl: String, anonKey: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            if (supabaseUrl.isBlank() || anonKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Missing URL or Key"))
            }
            runCatching {
                val request = Request.Builder()
                    .url("${supabaseUrl.trimEnd('/')}/rest/v1/inventory_items?select=id&limit=1")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}")
                    }
                    true
                }
            }
        }
}
