package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoriesRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun used(): Result<List<String>> = safeApiCall { api.getUsedCategories() }

    suspend fun standard(): Result<List<String>> = safeApiCall { api.getStandardCategories() }
}
