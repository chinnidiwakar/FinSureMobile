package com.finsure.mobile.core.network

import com.finsure.mobile.data.model.CsvCommitRequest
import com.finsure.mobile.data.model.CsvCommitResultDto
import com.finsure.mobile.data.model.CsvParseRequest
import com.finsure.mobile.data.model.CsvParseResultDto
import com.finsure.mobile.data.model.CsvPreviewDto
import com.finsure.mobile.data.model.CsvProfileDto
import com.finsure.mobile.data.model.CsvProfileRequest
import com.finsure.mobile.data.model.CustomCategoryDto
import com.finsure.mobile.data.model.CustomCategoryWrite
import com.finsure.mobile.data.model.MerchantApplied
import com.finsure.mobile.data.model.MerchantDto
import com.finsure.mobile.data.model.MerchantMatches
import com.finsure.mobile.data.model.MerchantSelection
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ImportCatalogApi {
    @Multipart
    @POST("/v1/imports/preview")
    suspend fun previewCsvImport(
        @Query("use_ai") useAi: Boolean,
        @Part file: MultipartBody.Part,
    ): CsvPreviewDto

    @POST("/v1/imports/parse")
    suspend fun parseCsvImport(@Body request: CsvParseRequest): CsvParseResultDto

    @POST("/v1/imports/commit")
    suspend fun commitCsvImport(@Body request: CsvCommitRequest): CsvCommitResultDto

    @GET("/v1/imports/profiles")
    suspend fun getCsvProfiles(): List<CsvProfileDto>

    @POST("/v1/imports/profiles")
    suspend fun saveCsvProfile(@Body request: CsvProfileRequest): CsvProfileDto

    @DELETE("/v1/imports/profiles/{id}")
    suspend fun deleteCsvProfile(@Path("id") id: String): Response<Unit>

    @GET("/v1/merchants")
    suspend fun getMerchants(): List<MerchantDto>

    @POST("/v1/merchants")
    suspend fun createMerchant(@Body body: JsonObject): MerchantDto

    @PATCH("/v1/merchants/{id}")
    suspend fun updateMerchant(@Path("id") id: String, @Body body: JsonObject): MerchantDto

    @DELETE("/v1/merchants/{id}")
    suspend fun deleteMerchant(@Path("id") id: String): Response<Unit>

    @GET("/v1/merchants/{id}/matches")
    suspend fun getMerchantMatches(
        @Path("id") id: String,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): MerchantMatches

    @POST("/v1/merchants/{id}/apply")
    suspend fun applyMerchantMatches(@Path("id") id: String, @Body body: MerchantSelection): MerchantApplied

    @POST("/v1/categories/custom")
    suspend fun createCustomCategory(@Body body: CustomCategoryWrite): CustomCategoryDto

    @PATCH("/v1/categories/custom/{id}")
    suspend fun renameCustomCategory(@Path("id") id: String, @Body body: CustomCategoryWrite): CustomCategoryDto

    @DELETE("/v1/categories/custom/{id}")
    suspend fun deleteCustomCategory(@Path("id") id: String): Response<Unit>
}
