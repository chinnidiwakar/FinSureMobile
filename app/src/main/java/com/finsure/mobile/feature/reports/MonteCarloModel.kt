package com.finsure.mobile.feature.reports

import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
import com.finsure.mobile.core.report.ReportHtml
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val DEFAULT_MONTE_CARLO_SIMULATIONS = 2000
internal const val DEFAULT_MONTE_CARLO_SEED = 42
internal val SIMULATION_OPTIONS = listOf(500, 2000, 5000)

data class MonteCarloForm(
    val currentAge: Int = 30,
    val retirementAge: Int = 55,
    val lifeExpectancy: Int = 85,
    val currentCorpus: Double = 0.0,
    val monthlyContribution: Double = 25000.0,
    val monthlyExpenseToday: Double = 50000.0,
    val expectedReturnPct: Double = 10.0,
    val returnVolatilityPct: Double = 12.0,
    val inflationPct: Double = 6.0,
    val safeWithdrawalPct: Double = 4.0,
    val simulations: Int = DEFAULT_MONTE_CARLO_SIMULATIONS,
) {
    fun toPlanDto(): RetirementPlanDto = RetirementPlanDto(
        currentAge = currentAge,
        retirementAge = retirementAge,
        lifeExpectancy = lifeExpectancy,
        currentCorpus = currentCorpus,
        monthlyContribution = monthlyContribution,
        monthlyExpenseToday = monthlyExpenseToday,
        expectedReturnPct = expectedReturnPct,
        returnVolatilityPct = returnVolatilityPct,
        inflationPct = inflationPct,
        safeWithdrawalPct = safeWithdrawalPct,
    )
}

internal fun formFromPlan(
    plan: RetirementPlanDto,
    simulations: Int = DEFAULT_MONTE_CARLO_SIMULATIONS,
): MonteCarloForm = MonteCarloForm(
    currentAge = plan.currentAge,
    retirementAge = plan.retirementAge,
    lifeExpectancy = plan.lifeExpectancy,
    currentCorpus = plan.currentCorpus,
    monthlyContribution = plan.monthlyContribution,
    monthlyExpenseToday = plan.monthlyExpenseToday,
    expectedReturnPct = plan.expectedReturnPct,
    returnVolatilityPct = plan.returnVolatilityPct,
    inflationPct = plan.inflationPct,
    safeWithdrawalPct = plan.safeWithdrawalPct,
    simulations = simulations,
)

internal data class MonteCarloFormText(
    val currentAge: String = "30",
    val retirementAge: String = "55",
    val lifeExpectancy: String = "85",
    val currentCorpus: String = "0",
    val monthlyContribution: String = "25000",
    val monthlyExpenseToday: String = "50000",
    val expectedReturnPct: String = "10",
    val returnVolatilityPct: String = "12",
    val inflationPct: String = "6",
    val safeWithdrawalPct: String = "4",
    val simulations: Int = DEFAULT_MONTE_CARLO_SIMULATIONS,
) {
    fun toForm(): MonteCarloForm = MonteCarloForm(
        currentAge = currentAge.trim().toDoubleOrNull()?.roundToInt() ?: 0,
        retirementAge = retirementAge.trim().toDoubleOrNull()?.roundToInt() ?: 0,
        lifeExpectancy = lifeExpectancy.trim().toDoubleOrNull()?.roundToInt() ?: 0,
        currentCorpus = currentCorpus.trim().toDoubleOrNull() ?: 0.0,
        monthlyContribution = monthlyContribution.trim().toDoubleOrNull() ?: 0.0,
        monthlyExpenseToday = monthlyExpenseToday.trim().toDoubleOrNull() ?: 0.0,
        expectedReturnPct = expectedReturnPct.trim().toDoubleOrNull() ?: 0.0,
        returnVolatilityPct = returnVolatilityPct.trim().toDoubleOrNull() ?: 0.0,
        inflationPct = inflationPct.trim().toDoubleOrNull() ?: 0.0,
        safeWithdrawalPct = safeWithdrawalPct.trim().toDoubleOrNull() ?: 0.0,
        simulations = simulations,
    )
}

private fun editableNumber(value: Double): String {
    val rounded = value.roundToInt()
    return if (abs(value - rounded) < 0.0001) rounded.toString() else value.toString()
}

internal fun MonteCarloForm.toText(): MonteCarloFormText = MonteCarloFormText(
    currentAge = currentAge.toString(),
    retirementAge = retirementAge.toString(),
    lifeExpectancy = lifeExpectancy.toString(),
    currentCorpus = editableNumber(currentCorpus),
    monthlyContribution = editableNumber(monthlyContribution),
    monthlyExpenseToday = editableNumber(monthlyExpenseToday),
    expectedReturnPct = editableNumber(expectedReturnPct),
    returnVolatilityPct = editableNumber(returnVolatilityPct),
    inflationPct = editableNumber(inflationPct),
    safeWithdrawalPct = editableNumber(safeWithdrawalPct),
    simulations = simulations,
)

internal fun successBandLabel(successPct: Double): String = when {
    successPct >= 85.0 -> "Strong"
    successPct >= 60.0 -> "Moderate"
    else -> "At risk"
}

internal data class MonteCarloChartPoint(
    val age: Int,
    val p10: Double,
    val p25: Double,
    val p50: Double,
    val p75: Double,
    val p90: Double,
    val target: Double,
    val phase: String,
)

internal fun monteCarloChartPoints(response: MonteCarloResponseDto): List<MonteCarloChartPoint> =
    response.projection.map { point ->
        MonteCarloChartPoint(
            age = point.age,
            p10 = point.p10.coerceAtLeast(0.0),
            p25 = point.p25.coerceAtLeast(0.0),
            p50 = point.p50.coerceAtLeast(0.0),
            p75 = point.p75.coerceAtLeast(0.0),
            p90 = point.p90.coerceAtLeast(0.0),
            target = point.fireTarget.coerceAtLeast(0.0),
            phase = point.phase,
        )
    }

internal fun compactInr(value: Double): String {
    val absValue = abs(value)
    val sign = if (value < 0) "-" else ""
    return when {
        absValue >= 1e7 -> "${sign}₹${String.format(java.util.Locale.US, "%.2f", absValue / 1e7)}Cr"
        absValue >= 1e5 -> "${sign}₹${String.format(java.util.Locale.US, "%.2f", absValue / 1e5)}L"
        absValue >= 1e3 -> "${sign}₹${String.format(java.util.Locale.US, "%.1f", absValue / 1e3)}k"
        else -> "${sign}₹${absValue.roundToInt()}"
    }
}

internal fun maskedValueText(value: Double, masked: Boolean, showSign: Boolean = false): String =
    if (masked) ReportHtml.MASK else compactInr(value).let { if (showSign && value > 0) "+" + it else it }
