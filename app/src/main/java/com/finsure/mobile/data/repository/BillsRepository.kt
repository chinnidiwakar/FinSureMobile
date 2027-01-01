package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.BillCreateRequest
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.BillPatchRequest
import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.CalendarEventDto
import com.finsure.mobile.data.model.CalendarFeedDto
import com.finsure.mobile.data.model.PaycheckCreateRequest
import com.finsure.mobile.data.model.PaycheckDto
import com.finsure.mobile.data.model.PaymentCandidateDto
import com.finsure.mobile.data.model.RecurringListDto
import com.finsure.mobile.data.model.RecurringSeriesDto
import com.finsure.mobile.data.model.RecurringVerdictRequest
import com.finsure.mobile.data.model.TxnIdRequest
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

    suspend fun snooze(id: String, until: String): Result<BillDto> = safeApiCall {
        api.patchBill(id, BillPatchRequest(snoozedUntil = until))
    }

    suspend fun paymentCandidates(id: String): Result<List<PaymentCandidateDto>> = safeApiCall {
        api.getBillPaymentCandidates(id)
    }

    suspend fun confirmPayment(id: String, txnId: String): Result<BillDto> = safeApiCall {
        api.confirmBillPayment(id, TxnIdRequest(txnId))
    }

    suspend fun rejectPayment(id: String, txnId: String): Result<Unit> = safeApiCall {
        api.rejectBillPayment(id, TxnIdRequest(txnId))
        Unit
    }

    suspend fun calendar(from: String, to: String): Result<List<CalendarEventDto>> = safeApiCall {
        api.getBillsCalendar(from, to)
    }

    suspend fun paychecks(): Result<List<PaycheckDto>> = safeApiCall { api.getPaychecks() }

    suspend fun createPaycheck(
        label: String, amount: Double, cadence: String, nextDate: String,
    ): Result<PaycheckDto> = safeApiCall {
        api.createPaycheck(
            PaycheckCreateRequest(
                label = label.trim(),
                amount = String.format(Locale.US, "%.2f", amount),
                cadence = cadence,
                nextDate = nextDate,
            )
        )
    }

    suspend fun deletePaycheck(id: String): Result<Unit> = safeApiCall {
        val res = api.deletePaycheck(id)
        if (!res.isSuccessful) throw retrofit2.HttpException(res)
    }

    suspend fun calendarFeed(): Result<CalendarFeedDto> = safeApiCall { api.getCalendarFeed() }

    suspend fun createCalendarFeed(): Result<CalendarFeedDto> = safeApiCall { api.createCalendarFeed() }

    suspend fun revokeCalendarFeed(): Result<Unit> = safeApiCall {
        api.revokeCalendarFeed()
        Unit
    }
}
