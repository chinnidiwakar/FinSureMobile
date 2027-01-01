package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.DismissDuplicateRequest
import com.finsure.mobile.data.model.DuplicatePairDto
import com.finsure.mobile.data.model.ManualTransactionRequest
import com.finsure.mobile.data.model.MergeTransactionRequest
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.model.UpdateCategoryRequest
import com.finsure.mobile.data.model.UpdateNotesRequest
import retrofit2.HttpException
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
        txnType: String? = null,
        merchant: String? = null,
        amountMin: String? = null,
        amountMax: String? = null,
        category: String? = null,
        tagId: String? = null,
    ): Result<PaginatedTransactionsDto> = safeApiCall {
        api.getTransactions(
            page = page,
            pageSize = pageSize,
            search = search?.takeIf { it.isNotBlank() },
            fromDate = fromDate,
            toDate = toDate,
            needsReview = needsReview?.takeIf { it },
            accountId = accountId,
            txnType = txnType?.takeIf { it.isNotBlank() },
            merchant = merchant?.takeIf { it.isNotBlank() },
            amountMin = amountMin?.takeIf { it.isNotBlank() },
            amountMax = amountMax?.takeIf { it.isNotBlank() },
            categories = category?.takeIf { it.isNotBlank() }?.let { listOf(it) },
            tagId = tagId?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun tags(): Result<List<com.finsure.mobile.data.model.TagDto>> = safeApiCall { api.getTags() }

    suspend fun transactionTags(id: String) = safeApiCall { api.getTransactionTags(id) }

    suspend fun attachments(id: String) = safeApiCall { api.getTransactionAttachments(id) }

    suspend fun updateCategory(id: String, category: String): Result<TransactionDto> = safeApiCall {
        api.updateTransactionCategory(id, UpdateCategoryRequest(category))
    }

    suspend fun updateNotes(id: String, notes: String?): Result<TransactionDto> = safeApiCall {
        api.updateTransactionNotes(id, UpdateNotesRequest(notes?.takeIf { it.isNotBlank() }))
    }

    suspend fun create(request: ManualTransactionRequest): Result<TransactionDto> = safeApiCall {
        api.createTransaction(request)
    }

    /** Only `source == "manual"` rows can be deleted; the backend rejects anything else. */
    suspend fun delete(id: String): Result<Unit> = safeApiCall {
        val response = api.deleteTransaction(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun duplicates(limit: Int = 50): Result<List<DuplicatePairDto>> = safeApiCall {
        api.getDuplicateTransactions(limit)
    }

    suspend fun mergeDuplicate(keepId: String, dropId: String): Result<TransactionDto> = safeApiCall {
        api.mergeDuplicateTransaction(keepId, MergeTransactionRequest(dropId))
    }

    suspend fun dismissDuplicate(txnAId: String, txnBId: String): Result<Unit> = safeApiCall {
        api.dismissDuplicatePair(DismissDuplicateRequest(txnAId, txnBId))
    }
}
