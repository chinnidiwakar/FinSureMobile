package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.model.UpdateCategoryRequest
import com.finsure.mobile.data.model.UpdateNotesRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionsRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun list(
        page: Int,
        pageSize: Int = 50,
        search: String? = null,
        fromDate: String? = null,
        toDate: String? = null,
        needsReview: Boolean? = null,
        accountId: String? = null,
    ): Result<PaginatedTransactionsDto> = safeApiCall {
        api.getTransactions(
            page = page,
            pageSize = pageSize,
            search = search?.takeIf { it.isNotBlank() },
            fromDate = fromDate,
            toDate = toDate,
            needsReview = needsReview?.takeIf { it },
            accountId = accountId,
        )
    }

    suspend fun updateCategory(id: String, category: String): Result<TransactionDto> = safeApiCall {
        api.updateTransactionCategory(id, UpdateCategoryRequest(category))
    }

    suspend fun updateNotes(id: String, notes: String?): Result<TransactionDto> = safeApiCall {
        api.updateTransactionNotes(id, UpdateNotesRequest(notes?.takeIf { it.isNotBlank() }))
    }
}
