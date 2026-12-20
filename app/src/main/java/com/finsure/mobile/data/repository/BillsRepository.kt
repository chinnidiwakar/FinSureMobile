package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.BillCreateRequest
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.BillPatchRequest
import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import com.finsure.mobile.data.model.RecurringSeriesDto
import com.finsure.mobile.data.model.RecurringVerdictRequest
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BillsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun list(): Result<List<BillDto>> = safeApiCall { api.getBills() }

    suspend fun summary(): Result<BillsSummaryDto> = safeApiCall { api.getBillsSummary() }

    suspend fun setStatus(id: String, status: String): Result<BillDto> = safeApiCall {
        api.patchBill(id, BillPatchRequest(status = status))
    }

    suspend fun reclassify(id: String, kind: String, category: String?): Result<BillDto> = safeApiCall {
        api.patchBill(id, BillPatchRequest(kind = kind, category = category))
    }

    suspend fun create(
        biller: String,
        amountDue: Double,
        dueDate: String,
        category: String?,
        kind: String = "utility",
    ): Result<BillDto> = safeApiCall {
        api.createBill(
            BillCreateRequest(
                kind = kind,
                category = category,
                biller = biller.trim(),
                amountDue = String.format(Locale.US, "%.2f", amountDue),
                dueDate = dueDate,
            ),
        )
    }

    suspend fun recurring(): Result<RecurringListDto> = safeApiCall { api.getRecurring() }

    suspend fun setRecurringStatus(id: String, status: String): Result<RecurringSeriesDto> = safeApiCall {
        api.patchRecurring(id, RecurringVerdictRequest(status))
    }
}
