package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.HoldingCreateRequest
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.HoldingUpdateRequest
import com.finsure.mobile.data.model.HoldingValuationRequest
import com.finsure.mobile.data.model.LoansSummaryDto
import com.finsure.mobile.data.model.SparklinePointDto
import kotlinx.serialization.json.JsonObject
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HoldingsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun list(): Result<List<HoldingDto>> = safeApiCall {
        api.getHoldings(accountsOnly = false)
    }

    /** Bank accounts, cards and wallets only — the things a transaction can post against. */
    suspend fun accounts(): Result<List<HoldingDto>> = safeApiCall {
        api.getHoldings(accountsOnly = true)
    }

    suspend fun create(
        holdingType: String,
        nickname: String,
        institution: String?,
        isAsset: Boolean,
        metadata: JsonObject,
        currency: String = "INR",
    ): Result<HoldingDto> = safeApiCall {
        api.createHolding(
            HoldingCreateRequest(
                holdingType = holdingType,
                nickname = nickname.trim(),
                institution = institution?.trim()?.takeIf { it.isNotBlank() },
                currency = currency,
                isAsset = isAsset,
                metadata = metadata,
            ),
        )
    }

    suspend fun sparklines(): Result<Map<String, List<SparklinePointDto>>> = safeApiCall {
        api.getHoldingSparklines()
    }

    suspend fun loans(): Result<LoansSummaryDto> = safeApiCall {
        api.getLoans()
    }

    suspend fun update(
        id: String,
        nickname: String,
        institution: String?,
        isActive: Boolean,
        metadata: JsonObject,
    ): Result<HoldingDto> = safeApiCall {
        api.updateHolding(
            id,
            HoldingUpdateRequest(
                nickname = nickname.trim(),
                // Empty string clears; null is a no-op on the backend.
                institution = institution?.trim(),
                isActive = isActive,
                metadata = metadata,
            ),
        )
    }

    suspend fun addValuation(
        id: String,
        value: Double,
        asOfDate: String?,
    ): Result<HoldingDto> = safeApiCall {
        api.addHoldingValuation(id, HoldingValuationRequest(value = value, asOfDate = asOfDate))
    }

    suspend fun autoValue(id: String): Result<HoldingDto> = safeApiCall {
        api.autoValueHolding(id)
    }

    suspend fun delete(id: String): Result<Unit> = safeApiCall {
        val response = api.deleteHolding(id)
        if (!response.isSuccessful) throw HttpException(response)
    }
}
