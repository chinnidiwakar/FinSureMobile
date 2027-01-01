package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.ApplyCategorizationResultDto
import com.finsure.mobile.data.model.CategoryRuleCreateRequest
import com.finsure.mobile.data.model.CategoryRuleDto
import com.finsure.mobile.data.model.RulePreviewRequest
import com.finsure.mobile.data.model.RulePreviewResultDto
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoriesRepository @Inject constructor(
    private val api: FinosApiService,
) {
    suspend fun used(): Result<List<String>> = safeApiCall { api.getUsedCategories() }

    suspend fun custom(): Result<List<String>> = safeApiCall { api.getCustomCategories().map { it.name } }

    suspend fun standard(): Result<List<String>> = safeApiCall { api.getStandardCategories() }

    suspend fun rules(): Result<List<CategoryRuleDto>> = safeApiCall { api.getCategoryRules() }

    suspend fun createRule(
        pattern: String,
        category: String,
        patternType: String = "contains",
        merchantClean: String? = null,
        amountMin: String? = null,
        amountMax: String? = null,
    ): Result<CategoryRuleDto> = safeApiCall {
        api.createCategoryRule(
            CategoryRuleCreateRequest(
                pattern = pattern.trim(),
                patternType = patternType,
                merchantClean = merchantClean?.trim()?.takeIf { it.isNotEmpty() },
                category = category.trim(),
                amountMin = amountMin?.trim()?.takeIf { it.isNotEmpty() },
                amountMax = amountMax?.trim()?.takeIf { it.isNotEmpty() },
            ),
        )
    }

    suspend fun deleteRule(ruleId: String): Result<Unit> = safeApiCall {
        val resp = api.deleteCategoryRule(ruleId)
        if (!resp.isSuccessful) throw HttpException(resp)
    }

    suspend fun applyRules(useLlm: Boolean = true): Result<ApplyCategorizationResultDto> =
        safeApiCall { api.applyCategorization(useLlm) }

    suspend fun previewRule(
        pattern: String,
        patternType: String = "contains",
        merchantClean: String? = null,
        limit: Int = 5,
    ): Result<RulePreviewResultDto> = safeApiCall {
        api.previewCategoryRule(
            RulePreviewRequest(
                pattern = pattern.trim(),
                patternType = patternType,
                merchantClean = merchantClean?.trim()?.takeIf { it.isNotEmpty() },
                limit = limit,
            ),
        )
    }
}
