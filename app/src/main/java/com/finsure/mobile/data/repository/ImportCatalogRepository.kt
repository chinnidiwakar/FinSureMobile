package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.CsvCommitRequest
import com.finsure.mobile.data.model.CsvCommitResultDto
import com.finsure.mobile.data.model.CsvMapping
import com.finsure.mobile.data.model.CsvParseRequest
import com.finsure.mobile.data.model.CsvParseResultDto
import com.finsure.mobile.data.model.CsvPreviewDto
import com.finsure.mobile.data.model.CsvProfileDto
import com.finsure.mobile.data.model.CsvProfileRequest
import com.finsure.mobile.data.model.CsvReviewRow
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.MerchantApplied
import com.finsure.mobile.data.model.MerchantDto
import com.finsure.mobile.data.model.MerchantMatches
import com.finsure.mobile.data.model.MerchantSelection
import com.finsure.mobile.data.model.MerchantWrite
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportCatalogRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun preview(csv: String, useAi: Boolean = false): Result<CsvPreviewDto> = safeApiCall {
        val body = csv.toRequestBody("text/csv".toMediaType())
        api.previewCsvImport(useAi, MultipartBody.Part.createFormData("file", "import.csv", body))
    }

    suspend fun parse(csv: String, mapping: CsvMapping): Result<CsvParseResultDto> = safeApiCall {
        api.parseCsvImport(CsvParseRequest(csv, mapping.active, mapping.dateFormat, mapping.mode))
    }

    suspend fun commit(accountId: String, rows: List<CsvReviewRow>): Result<CsvCommitResultDto> = safeApiCall {
        val request = com.finsure.mobile.feature.settings.commitRequest(accountId, rows)
            ?: throw IllegalArgumentException("Fix or skip every row before importing")
        api.commitCsvImport(request)
    }

    suspend fun profiles(): Result<List<CsvProfileDto>> = safeApiCall { api.getCsvProfiles() }

    suspend fun saveProfile(
        name: String,
        mapping: Map<String, String?>,
        dateFormat: String,
        amountMode: String,
    ): Result<CsvProfileDto> = safeApiCall {
        api.saveCsvProfile(CsvProfileRequest(name.trim(), mapping, dateFormat, amountMode))
    }

    suspend fun deleteProfile(id: String): Result<Unit> = safeApiCall {
        val response = api.deleteCsvProfile(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun accounts(): Result<List<HoldingDto>> = safeApiCall { api.getHoldings(accountsOnly = true) }

    suspend fun merchants(): Result<List<MerchantDto>> = safeApiCall { api.getMerchants() }

    suspend fun saveMerchant(id: String?, input: MerchantWrite): Result<MerchantDto> = safeApiCall {
        val body = buildJsonObject {
            put("canonical_name", JsonPrimitive(input.canonicalName.trim()))
            put("aliases", buildJsonArray { input.aliases.map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(JsonPrimitive(it)) } })
            put("default_category", input.defaultCategory?.trim()?.takeIf { it.isNotEmpty() }?.let(::JsonPrimitive) ?: JsonNull)
        }
        if (id == null) api.createMerchant(body) else api.updateMerchant(id, body)
    }

    suspend fun deleteMerchant(id: String): Result<Unit> = safeApiCall {
        val response = api.deleteMerchant(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun matches(id: String, offset: Int = 0): Result<MerchantMatches> =
        safeApiCall { api.getMerchantMatches(id, limit = 100, offset = offset) }

    suspend fun applyMatches(id: String, selection: MerchantSelection): Result<MerchantApplied> =
        safeApiCall { api.applyMerchantMatches(id, selection) }
}
