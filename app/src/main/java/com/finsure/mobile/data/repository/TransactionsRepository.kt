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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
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
            accountId = accountId?.takeIf { it.isNotBlank() },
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

    suspend fun bulkEdit(request: com.finsure.mobile.data.model.BulkEditRequest) = safeApiCall {
        api.bulkUpdateTransactions(request)
    }

    suspend fun bulkDelete(ids: List<String>) = safeApiCall {
        api.bulkDeleteTransactions(com.finsure.mobile.data.model.BulkDeleteRequest(ids))
    }

    suspend fun transferCandidates(id: String) = safeApiCall { api.getTransferCandidates(id) }

    suspend fun link(id: String, counterId: String) = safeApiCall {
        api.linkTransfer(com.finsure.mobile.data.model.LinkTransferRequest(id, counterId))
    }

    suspend fun unlink(id: String) = safeApiCall {
        api.unlinkTransfer(com.finsure.mobile.data.model.UnlinkTransferRequest(id))
    }

    suspend fun transferMatches(limit: Int = 50) = safeApiCall {
        api.getTransferMatches(limit)
    }

    suspend fun confirmTransferMatch(debitId: String, creditId: String, kind: String) = safeApiCall {
        api.confirmTransferMatch(
            com.finsure.mobile.data.model.TransferConfirmRequest(debitId, creditId, kind)
        )
    }

    suspend fun rejectTransferMatch(txnAId: String, txnBId: String) = safeApiCall {
        api.rejectTransferMatch(
            com.finsure.mobile.data.model.TransferRejectRequest(txnAId, txnBId)
        )
    }

    suspend fun splits(id: String) = safeApiCall { api.getSplits(id) }

    suspend fun replaceSplits(id: String, request: com.finsure.mobile.data.model.ReplaceSplitsRequest) = safeApiCall {
        api.replaceSplits(id, request)
    }

    suspend fun clearSplits(id: String): Result<Unit> = safeApiCall {
        val response = api.clearSplits(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun setTags(id: String, tagIds: List<String>) = safeApiCall {
        api.setTransactionTags(id, com.finsure.mobile.data.model.TagIdsRequest(tagIds))
    }

    suspend fun uploadReceipt(id: String, filename: String, contentType: String, body: java.io.InputStream) = safeApiCall {
        val bytes = body.use { it.readBytes() }
        val part = okhttp3.MultipartBody.Part.createFormData(
            "file",
            filename,
            bytes.toRequestBody(contentType.toMediaType()),
        )
        api.uploadAttachment(id, part)
    }

    suspend fun downloadReceipt(id: String, attachmentId: String): Result<ByteArray> = safeApiCall {
        val response = api.downloadAttachment(id, attachmentId)
        if (!response.isSuccessful) throw HttpException(response)
        response.body()?.bytes() ?: ByteArray(0)
    }

    suspend fun deleteReceipt(id: String, attachmentId: String): Result<Unit> = safeApiCall {
        val response = api.deleteAttachment(id, attachmentId)
        if (!response.isSuccessful) throw HttpException(response)
    }
}
