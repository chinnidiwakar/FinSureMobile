package com.finsure.mobile.core.network

import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.ConnectionsResponseDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.LoginRequest
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface FinosApiService {

    @POST("/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): PersonInfo

    @GET("/v1/auth/me")
    suspend fun me(): PersonInfo

    @POST("/v1/auth/logout")
    suspend fun logout()

    @GET("/v1/dashboard/summary")
    suspend fun getDashboardSummary(): DashboardSummaryDto

    @GET("/v1/investments/net-worth-history")
    suspend fun getNetWorthHistory(): List<NetWorthPointDto>

    @GET("/v1/investments/portfolio")
    suspend fun getPortfolio(): PortfolioSummaryDto

    @GET("/v1/bills")
    suspend fun getBills(): List<BillDto>

    @GET("/v1/recurring")
    suspend fun getRecurring(): RecurringListDto

    @GET("/v1/connections")
    suspend fun getConnections(): ConnectionsResponseDto

    @GET("/v1/categories/used")
    suspend fun getUsedCategories(): List<String>
}
