package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.CashflowSummaryDto
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpendRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun summary(month: String): Result<SpendSummaryDto> = safeApiCall {
        api.getSpendSummary(month)
    }

    suspend fun cashflow(month: String): Result<CashflowSummaryDto> = safeApiCall {
        api.getCashflow(month)
    }

    suspend fun vsNormal(month: String): Result<SpendingVsNormalDto> = safeApiCall {
        api.getSpendingVsNormal(month)
    }

    suspend fun biggestExpenses(month: String): Result<PaginatedTransactionsDto> = safeApiCall {
        api.getSpendTransactions(
            month = month,
            sort = "amount",
            txnTypeFilter = "expense",
            pageSize = 10,
        )
    }

    suspend fun transactions(
        month: String,
        category: String? = null,
        review: Boolean? = null,
        sort: String? = null,
        page: Int = 1,
        pageSize: Int = 50,
    ): Result<PaginatedTransactionsDto> = safeApiCall {
        api.getSpendTransactions(
            month = month,
            category = category?.takeIf { it.isNotBlank() },
            review = review?.takeIf { it },
            sort = sort,
            page = page,
            pageSize = pageSize,
        )
    }
}
