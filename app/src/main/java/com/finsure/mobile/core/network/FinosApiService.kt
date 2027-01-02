package com.finsure.mobile.core.network

import com.finsure.mobile.data.model.ApplyCategorizationResultDto
import com.finsure.mobile.data.model.AutoSyncUpdateRequest
import com.finsure.mobile.data.model.BillCreateRequest
import com.finsure.mobile.data.model.CalendarEventDto
import com.finsure.mobile.data.model.CalendarFeedDto
import com.finsure.mobile.data.model.PaycheckCreateRequest
import com.finsure.mobile.data.model.PaycheckDto
import com.finsure.mobile.data.model.PaymentCandidateDto
import com.finsure.mobile.data.model.TxnIdRequest
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.BillPatchRequest
import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.CashflowSummaryDto
import com.finsure.mobile.data.model.CategoryRuleCreateRequest
import com.finsure.mobile.data.model.AttachmentDto
import com.finsure.mobile.data.model.CategoryRuleDto
import com.finsure.mobile.data.model.CustomCategoryDto
import com.finsure.mobile.data.model.TagDto
import com.finsure.mobile.data.model.ChangePasswordRequest
import com.finsure.mobile.data.model.ConnectionReadDto
import com.finsure.mobile.data.model.ConnectionsResponseDto
import com.finsure.mobile.data.model.ConnectorStatusDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.DobRequest
import com.finsure.mobile.data.model.HoldingCreateRequest
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.HoldingUpdateRequest
import com.finsure.mobile.data.model.HoldingValuationRequest
import com.finsure.mobile.data.model.InsightDto
import com.finsure.mobile.data.model.SparklinePointDto
import com.finsure.mobile.data.model.IngestEventDto
import com.finsure.mobile.data.model.LoanDto
import com.finsure.mobile.data.model.LoansSummaryDto
import com.finsure.mobile.data.model.LoginRequest
import com.finsure.mobile.data.model.ManualTransactionRequest
import com.finsure.mobile.data.model.MonteCarloRequestDto
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
import com.finsure.mobile.data.model.MfaVerifyLoginRequest
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.model.PortfolioAllocationDto
import com.finsure.mobile.data.model.PortfolioPerformanceDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.PortfolioXrayDto
import com.finsure.mobile.data.model.TargetsUpdateRequest
import com.finsure.mobile.data.model.RecurringListDto
import com.finsure.mobile.data.model.RecurringSeriesDto
import com.finsure.mobile.data.model.RecurringVerdictRequest
import com.finsure.mobile.data.model.RetirementProjectionDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import com.finsure.mobile.data.model.SmsIngestRequest
import com.finsure.mobile.data.model.SmsIngestResultDto
import com.finsure.mobile.data.model.SmsSendersDto
import com.finsure.mobile.data.model.SmsTokenDto
import com.finsure.mobile.data.model.StatementSecretsStatusDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.model.StatementDocumentDto
import com.finsure.mobile.data.model.VaultAssignRequest
import com.finsure.mobile.data.model.TransferConfirmRequest
import com.finsure.mobile.data.model.TransferConfirmResultDto
import com.finsure.mobile.data.model.TransferMatchDto
import com.finsure.mobile.data.model.TransferRejectRequest
import com.finsure.mobile.data.model.UpdateCategoryRequest
import com.finsure.mobile.data.model.UpdateNotesRequest
import com.finsure.mobile.data.model.ZerodhaLoginUrlDto
import com.finsure.mobile.data.model.DismissDuplicateRequest
import com.finsure.mobile.data.model.DuplicatePairDto
import com.finsure.mobile.data.model.ImportBackupResultDto
import com.finsure.mobile.data.model.InviteCodeCreateRequest
import com.finsure.mobile.data.model.InviteCodeCreatedDto
import com.finsure.mobile.data.model.InviteCodeDto
import com.finsure.mobile.data.model.MergeTransactionRequest
import com.finsure.mobile.data.model.RulePreviewRequest
import com.finsure.mobile.data.model.RulePreviewResultDto
import com.finsure.mobile.data.model.AppearanceSettingsDto
import com.finsure.mobile.data.model.AppearanceSettingsUpdateRequest
import com.finsure.mobile.data.model.SignupSettingsDto
import com.finsure.mobile.data.model.SignupSettingsUpdateRequest
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.Streaming
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface FinosApiService : ImportCatalogApi {

    // ── Auth ────────────────────────────────────────────────────────────────

    @POST("/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): JsonElement

    @POST("/v1/auth/mfa/verify-login")
    suspend fun verifyMfaLogin(@Body request: MfaVerifyLoginRequest): PersonInfo

    @GET("/v1/loans")
    suspend fun getLoans(): LoansSummaryDto

    @GET("/v1/insights")
    suspend fun getInsights(): List<InsightDto>

    @POST("/v1/insights/{id}/ack")
    suspend fun ackInsight(@Path("id") id: String): InsightDto

    @GET("/v1/retirement/plan")
    suspend fun getRetirementPlan(): RetirementProjectionDto

    @PUT("/v1/retirement/plan")
    suspend fun saveRetirementPlan(@Body request: RetirementPlanDto): RetirementProjectionDto

    @POST("/v1/reports/monte-carlo")
    suspend fun runMonteCarlo(@Body request: MonteCarloRequestDto): MonteCarloResponseDto

    /** The backend answers 200 with a literal `null` body when unauthenticated. */
    @GET("/v1/auth/me")
    suspend fun me(): JsonElement

    @POST("/v1/auth/logout")
    suspend fun logout(): JsonElement

    @POST("/v1/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): JsonElement

    // ── Dashboard ───────────────────────────────────────────────────────────

    @GET("/v1/dashboard/summary")
    suspend fun getDashboardSummary(): DashboardSummaryDto

    // ── Transactions ────────────────────────────────────────────────────────

    @GET("/v1/transactions")
    suspend fun getTransactions(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 50,
        @Query("search") search: String? = null,
        @Query("from_date") fromDate: String? = null,
        @Query("to_date") toDate: String? = null,
        @Query("needs_review") needsReview: Boolean? = null,
        @Query("account_id") accountId: String? = null,
        @Query("txn_id") txnId: String? = null,
        @Query("txn_type") txnType: String? = null,
        @Query("merchant") merchant: String? = null,
        @Query("amount_min") amountMin: String? = null,
        @Query("amount_max") amountMax: String? = null,
        @Query("categories") categories: List<String>? = null,
        @Query("tag_id") tagId: String? = null,
    ): PaginatedTransactionsDto

    @PATCH("/v1/transactions/{id}/category")
    suspend fun updateTransactionCategory(
        @Path("id") id: String,
        @Body request: UpdateCategoryRequest,
    ): TransactionDto

    @PATCH("/v1/transactions/{id}/notes")
    suspend fun updateTransactionNotes(
        @Path("id") id: String,
        @Body request: UpdateNotesRequest,
    ): TransactionDto

    @POST("/v1/transactions")
    suspend fun createTransaction(@Body request: ManualTransactionRequest): TransactionDto

    /** Deletes one row; the backend only allows it for `source == "manual"` transactions. */
    @DELETE("/v1/transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): Response<Unit>

    // ── Spend ───────────────────────────────────────────────────────────────

    @GET("/v1/spend/summary")
    suspend fun getSpendSummary(@Query("month") month: String): SpendSummaryDto

    @GET("/v1/spend/cashflow")
    suspend fun getCashflow(@Query("month") month: String): CashflowSummaryDto

    @GET("/v1/spend/transactions")
    suspend fun getSpendTransactions(
        @Query("month") month: String,
        @Query("category") category: String? = null,
        @Query("review") review: Boolean? = null,
        @Query("sort") sort: String? = null,
        @Query("txn_type_filter") txnTypeFilter: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 50,
    ): PaginatedTransactionsDto

    @GET("/v1/reports/spending-vs-normal")
    suspend fun getSpendingVsNormal(
        @Query("month") month: String,
        @Query("window") window: Int = 3,
    ): SpendingVsNormalDto

    // ── Bills ───────────────────────────────────────────────────────────────

    @GET("/v1/bills")
    suspend fun getBills(@Query("kind") kind: String? = null): List<BillDto>

    @GET("/v1/bills/summary")
    suspend fun getBillsSummary(): BillsSummaryDto

    @PATCH("/v1/bills/{id}")
    suspend fun patchBill(
        @Path("id") id: String,
        @Body request: BillPatchRequest,
    ): BillDto

    @POST("/v1/bills")
    suspend fun createBill(@Body request: BillCreateRequest): BillDto

    @GET("/v1/bills/calendar")
    suspend fun getBillsCalendar(
        @Query("from") from: String,
        @Query("to") to: String,
    ): List<CalendarEventDto>

    @GET("/v1/bills/{id}/payment-candidates")
    suspend fun getBillPaymentCandidates(@Path("id") id: String): List<PaymentCandidateDto>

    @POST("/v1/bills/{id}/confirm-payment")
    suspend fun confirmBillPayment(@Path("id") id: String, @Body request: TxnIdRequest): BillDto

    @POST("/v1/bills/{id}/reject-payment")
    suspend fun rejectBillPayment(@Path("id") id: String, @Body request: TxnIdRequest): JsonElement

    @GET("/v1/paychecks")
    suspend fun getPaychecks(): List<PaycheckDto>

    @POST("/v1/paychecks")
    suspend fun createPaycheck(@Body request: PaycheckCreateRequest): PaycheckDto

    @DELETE("/v1/paychecks/{id}")
    suspend fun deletePaycheck(@Path("id") id: String): Response<Unit>

    @GET("/v1/calendar/feed")
    suspend fun getCalendarFeed(): CalendarFeedDto

    @GET("/v1/investments/analytics/performance")
    suspend fun getPortfolioPerformance(@Query("period") period: String = "1Y"): PortfolioPerformanceDto

    @GET("/v1/investments/analytics/xray")
    suspend fun getPortfolioXray(): PortfolioXrayDto

    @GET("/v1/investments/analytics/allocation")
    suspend fun getPortfolioAllocation(): PortfolioAllocationDto

    @PUT("/v1/investments/analytics/targets")
    suspend fun savePortfolioTargets(@Body request: TargetsUpdateRequest): PortfolioAllocationDto

    @POST("/v1/calendar/feed")
    suspend fun createCalendarFeed(): CalendarFeedDto

    @DELETE("/v1/calendar/feed")
    suspend fun revokeCalendarFeed(): JsonElement

    // ── Recurring ───────────────────────────────────────────────────────────

    @GET("/v1/recurring")
    suspend fun getRecurring(): RecurringListDto

    @PATCH("/v1/recurring/{id}")
    suspend fun patchRecurring(
        @Path("id") id: String,
        @Body request: RecurringVerdictRequest,
    ): RecurringSeriesDto

    // ── Investments / net worth ─────────────────────────────────────────────

    @GET("/v1/investments/net-worth-history")
    suspend fun getNetWorthHistory(): List<NetWorthPointDto>

    @GET("/v1/investments/portfolio")
    suspend fun getPortfolio(): PortfolioSummaryDto

    @GET("/v1/holdings")
    suspend fun getHoldings(@Query("accounts_only") accountsOnly: Boolean = false): List<HoldingDto>

    @GET("/v1/holdings/sparklines")
    suspend fun getHoldingSparklines(@Query("days") days: Int = 90): Map<String, List<SparklinePointDto>>

    @POST("/v1/holdings")
    suspend fun createHolding(@Body request: HoldingCreateRequest): HoldingDto

    @PATCH("/v1/holdings/{id}")
    suspend fun updateHolding(
        @Path("id") id: String,
        @Body request: HoldingUpdateRequest,
    ): HoldingDto

    @DELETE("/v1/holdings/{id}")
    suspend fun deleteHolding(@Path("id") id: String): Response<Unit>

    @POST("/v1/holdings/{id}/valuations")
    suspend fun addHoldingValuation(
        @Path("id") id: String,
        @Body request: HoldingValuationRequest,
    ): HoldingDto

    @POST("/v1/holdings/{id}/valuations/auto")
    suspend fun autoValueHolding(@Path("id") id: String): HoldingDto

    // ── Categories ──────────────────────────────────────────────────────────

    @GET("/v1/categories/used")
    suspend fun getUsedCategories(): List<String>

    @GET("/v1/categories/custom")
    suspend fun getCustomCategories(): List<CustomCategoryDto>

    @GET("/v1/categories/standard")
    suspend fun getStandardCategories(): List<String>

    @GET("/v1/categories/rules")
    suspend fun getCategoryRules(): List<CategoryRuleDto>

    @POST("/v1/categories/rules")
    suspend fun createCategoryRule(@Body request: CategoryRuleCreateRequest): CategoryRuleDto

    @DELETE("/v1/categories/rules/{id}")
    suspend fun deleteCategoryRule(@Path("id") id: String): Response<Unit>

    @POST("/v1/categories/apply")
    suspend fun applyCategorization(
        @Query("use_llm") useLlm: Boolean = true,
        @Query("from_date") fromDate: String? = null,
        @Query("to_date") toDate: String? = null,
    ): ApplyCategorizationResultDto

    @POST("/v1/transactions/bulk")
    suspend fun bulkUpdateTransactions(@Body request: com.finsure.mobile.data.model.BulkEditRequest): com.finsure.mobile.data.model.BulkCountDto

    @POST("/v1/transactions/bulk-delete")
    suspend fun bulkDeleteTransactions(@Body request: com.finsure.mobile.data.model.BulkDeleteRequest): com.finsure.mobile.data.model.BulkCountDto

    @GET("/v1/transactions/{id}/transfer-candidates")
    suspend fun getTransferCandidates(@Path("id") id: String): List<TransactionDto>

    @POST("/v1/transactions/link-transfer")
    suspend fun linkTransfer(@Body request: com.finsure.mobile.data.model.LinkTransferRequest): TransactionDto

    @POST("/v1/transactions/unlink-transfer")
    suspend fun unlinkTransfer(@Body request: com.finsure.mobile.data.model.UnlinkTransferRequest): TransactionDto

    @GET("/v1/transfer-matches")
    suspend fun getTransferMatches(@Query("limit") limit: Int = 50): List<TransferMatchDto>

    @POST("/v1/transfer-matches/confirm")
    suspend fun confirmTransferMatch(@Body request: TransferConfirmRequest): TransferConfirmResultDto

    @POST("/v1/transfer-matches/reject")
    suspend fun rejectTransferMatch(@Body request: TransferRejectRequest): JsonElement

    @GET("/v1/statements/vault")
    suspend fun getStatementVault(@Query("status") status: String? = null): List<StatementDocumentDto>

    @POST("/v1/statements/vault/{id}/assign")
    suspend fun assignStatementDocument(@Path("id") id: String, @Body request: VaultAssignRequest): StatementDocumentDto

    @DELETE("/v1/statements/vault/{id}")
    suspend fun deleteStatementDocument(@Path("id") id: String): Response<Unit>

    @Streaming
    @GET("/v1/statements/vault/{id}/download")
    suspend fun downloadStatementDocument(@Path("id") id: String): Response<ResponseBody>

    @GET("/v1/transactions/{id}/splits")
    suspend fun getSplits(@Path("id") id: String): List<com.finsure.mobile.data.model.SplitItemDto>

    @PUT("/v1/transactions/{id}/splits")
    suspend fun replaceSplits(
        @Path("id") id: String,
        @Body request: com.finsure.mobile.data.model.ReplaceSplitsRequest,
    ): List<com.finsure.mobile.data.model.SplitItemDto>

    @DELETE("/v1/transactions/{id}/splits")
    suspend fun clearSplits(@Path("id") id: String): Response<Unit>

    @PUT("/v1/tags/transactions/{id}")
    suspend fun setTransactionTags(
        @Path("id") id: String,
        @Body request: com.finsure.mobile.data.model.TagIdsRequest,
    ): List<TagDto>

    @Multipart
    @POST("/v1/transactions/{id}/attachments")
    suspend fun uploadAttachment(@Path("id") id: String, @Part file: MultipartBody.Part): AttachmentDto

    @Streaming
    @GET("/v1/transactions/{id}/attachments/{attachmentId}/download")
    suspend fun downloadAttachment(
        @Path("id") id: String,
        @Path("attachmentId") attachmentId: String,
    ): Response<ResponseBody>

    @DELETE("/v1/transactions/{id}/attachments/{attachmentId}")
    suspend fun deleteAttachment(
        @Path("id") id: String,
        @Path("attachmentId") attachmentId: String,
    ): Response<Unit>

    @GET("/v1/tags")
    suspend fun getTags(): List<TagDto>

    @GET("/v1/tags/transactions/{id}")
    suspend fun getTransactionTags(@Path("id") id: String): List<TagDto>

    @GET("/v1/transactions/{id}/attachments")
    suspend fun getTransactionAttachments(@Path("id") id: String): List<AttachmentDto>

    // ── Connections ─────────────────────────────────────────────────────────

    @GET("/v1/connections")
    suspend fun getConnections(): ConnectionsResponseDto

    @PATCH("/v1/connections/{id}")
    suspend fun updateConnectionAutoSync(
        @Path("id") id: String,
        @Body request: AutoSyncUpdateRequest,
    ): ConnectionReadDto

    @POST("/v1/connections/{id}/sync")
    suspend fun syncConnection(@Path("id") id: String): JsonElement

    @DELETE("/v1/connections/{id}")
    suspend fun deleteConnection(@Path("id") id: String): JsonElement

    // ── Investment Connectors ───────────────────────────────────────────────

    @GET("/v1/connectors/{key}")
    suspend fun getConnectorStatus(@Path("key") key: String): ConnectorStatusDto

    @GET("/v1/connectors/zerodha/login-url")
    suspend fun getZerodhaLoginUrl(@Query("client") client: String = "mobile"): ZerodhaLoginUrlDto

    @POST("/v1/connectors/{key}/sync")
    suspend fun syncConnector(@Path("key") key: String): JsonElement

    @DELETE("/v1/connectors/{key}")
    suspend fun deleteConnector(@Path("key") key: String): JsonElement

    // ── Statement Secrets ───────────────────────────────────────────────────
    @GET("/v1/statement-secrets/")
    suspend fun getStatementSecretsStatus(): StatementSecretsStatusDto

    @PUT("/v1/statement-secrets/dob")
    suspend fun setStatementDob(@Body request: DobRequest): Response<Unit>

    @DELETE("/v1/statement-secrets/dob")
    suspend fun clearStatementDob(): Response<Unit>

    // ── SMS ingest ──────────────────────────────────────────────────────────

    /** The per-person ingest key, minted lazily by the backend. Never hardcoded in the app. */
    @GET("/v1/ingest/sms/token")
    suspend fun getSmsIngestToken(): SmsTokenDto

    @GET("/v1/ingest/sms/senders")
    suspend fun getSmsSenders(@Header("X-API-Key") apiKey: String): SmsSendersDto

    @POST("/v1/ingest/sms")
    suspend fun ingestSms(
        @Header("X-API-Key") apiKey: String,
        @Body request: SmsIngestRequest,
    ): SmsIngestResultDto

    @GET("/v1/ingest/activity")
    suspend fun getIngestActivity(
        @Query("channel") channel: String? = null,
        @Query("limit") limit: Int = 50,
    ): List<IngestEventDto>

    @POST("/v1/ingest/events/{eventId}/retry")
    suspend fun retryIngestEvent(@Path("eventId") eventId: String): JsonElement

    // ── #8 Duplicate Merge Review Queue ─────────────────────────────────────

    @GET("/v1/transactions/duplicates")
    suspend fun getDuplicateTransactions(@Query("limit") limit: Int = 50): List<DuplicatePairDto>

    @POST("/v1/transactions/{keepId}/merge")
    suspend fun mergeDuplicateTransaction(
        @Path("keepId") keepId: String,
        @Body request: MergeTransactionRequest,
    ): TransactionDto

    @POST("/v1/transactions/duplicates/dismiss")
    suspend fun dismissDuplicatePair(@Body request: DismissDuplicateRequest): JsonElement

    @GET("/v1/appearance")
    suspend fun getAppearanceSettings(): AppearanceSettingsDto

    @PATCH("/v1/appearance")
    suspend fun updateAppearanceSettings(@Body request: AppearanceSettingsUpdateRequest): AppearanceSettingsDto

    // ── #9 Invite Codes & Global Signup Toggle (Admin) ──────────────────────

    @GET("/v1/invites/settings")
    suspend fun getSignupSettings(): SignupSettingsDto

    @PATCH("/v1/invites/settings")
    suspend fun updateSignupSettings(@Body request: SignupSettingsUpdateRequest): SignupSettingsDto

    @GET("/v1/invites")
    suspend fun getInviteCodes(): List<InviteCodeDto>

    @POST("/v1/invites")
    suspend fun createInviteCode(@Body request: InviteCodeCreateRequest): InviteCodeCreatedDto

    @DELETE("/v1/invites/{id}")
    suspend fun revokeInviteCode(@Path("id") id: String): JsonElement

    // ── #10 Full Data Export & Restore (ZIP) ────────────────────────────────

    @Streaming
    @GET("/v1/export/zip")
    suspend fun exportBackupZip(): Response<ResponseBody>

    @Multipart
    @POST("/v1/export/import")
    suspend fun importBackupZip(@Part file: MultipartBody.Part): ImportBackupResultDto

    // ── #11 Category Rule Dry-Run Preview ───────────────────────────────────

    @POST("/v1/categories/rules/preview")
    suspend fun previewCategoryRule(@Body request: RulePreviewRequest): RulePreviewResultDto
}
