package com.finsure.mobile.core.report

import com.finsure.mobile.core.designsystem.maskInsightCopy
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.feature.reports.monteCarloChartPoints
import com.finsure.mobile.feature.reports.successBandLabel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Printable, self-contained HTML spend report (used with the system Print / Save-as-PDF sheet). */
object ReportHtml {
    const val MASK = "\u2022\u2022\u2022\u2022"

    fun escape(value: String?): String =
        (value ?: "")
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    fun money(amount: Double, masked: Boolean, showSign: Boolean = false): String =
        if (masked) MASK else CurrencyFormatter.formatInr(amount, showPlusSign = showSign)

    fun build(
        month: YearMonth,
        summary: SpendSummaryDto?,
        vsNormal: SpendingVsNormalDto?,
        biggestExpenses: List<TransactionDto>,
        masked: Boolean,
        generatedOn: LocalDate = LocalDate.now(),
    ): String {
        val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        val generated = generatedOn.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
        val sb = StringBuilder()
        sb.append("<!doctype html><html><head><meta charset=\"utf-8\"><title>FinSure Spend Report</title><style>")
        sb.append("body{font-family:-apple-system,'Segoe UI',Roboto,sans-serif;color:#171717;background:#fff;margin:0;padding:24px;font-size:12px;}")
        sb.append("h1{font-size:20px;margin:0 0 4px;}h2{font-size:14px;margin:20px 0 8px;}")
        sb.append(".meta{color:#555;margin:4px 0 12px;}")
        sb.append("table{width:100%;border-collapse:collapse;}th,td{padding:6px 4px;text-align:left;border-bottom:1px solid #e5e5e5;}")
        sb.append("th{color:#555;font-size:10px;text-transform:uppercase;letter-spacing:.04em;}td.num,th.num{text-align:right;}")
        sb.append(".kpis{display:flex;gap:12px;margin:12px 0;}.kpi{border:1px solid #e5e5e5;border-radius:8px;padding:10px 12px;flex:1;}")
        sb.append(".kpi .label{color:#555;font-size:10px;text-transform:uppercase;}.kpi .value{font-size:16px;font-weight:600;margin-top:2px;}")
        sb.append("@media print{body{padding:0;}}")
        sb.append("</style></head><body>")
        sb.append("<h1>FinSure \u2014 Spend Report</h1>")
        sb.append("<div class=\"meta\">").append(escape(monthLabel)).append(" \u00b7 Generated ")
            .append(escape(generated)).append("</div>")

        if (summary != null) {
            sb.append("<div class=\"kpis\">")
            kpi(sb, "Spent", money(summary.totalSpend, masked))
            kpi(sb, "Income", money(summary.totalIncome, masked))
            kpi(sb, "Net saved", money(summary.netSaved, masked, showSign = true))
            sb.append("</div>")
        }

        if (vsNormal != null && vsNormal.categories.isNotEmpty()) {
            sb.append("<h2>Spending vs normal (").append(vsNormal.window).append("-month average)</h2>")
            sb.append("<table><thead><tr><th>Category</th><th class=\"num\">Current</th>")
            sb.append("<th class=\"num\">Prior month</th><th class=\"num\">Normal</th><th class=\"num\">vs normal</th></tr></thead><tbody>")
            vsNormal.categories.take(8).forEach { c ->
                val delta = when {
                    masked -> MASK
                    c.deltaVsNormalPct != null -> {
                        val d = c.deltaVsNormalPct
                        (if (d >= 0) "+" else "") + String.format(Locale.US, "%.1f", d) + "%"
                    }
                    else -> "\u2014"
                }
                sb.append("<tr><td>").append(escape(c.category)).append("</td>")
                sb.append("<td class=\"num\">").append(money(c.current, masked)).append("</td>")
                sb.append("<td class=\"num\">").append(money(c.prior, masked)).append("</td>")
                sb.append("<td class=\"num\">").append(money(c.normal, masked)).append("</td>")
                sb.append("<td class=\"num\">").append(escape(delta)).append("</td></tr>")
            }
            sb.append("</tbody></table>")
            vsNormal.coverageNote?.let {
                sb.append("<div class=\"meta\">").append(escape(it)).append("</div>")
            }
        }

        if (biggestExpenses.isNotEmpty()) {
            sb.append("<h2>Biggest expenses</h2>")
            sb.append("<table><thead><tr><th>Date</th><th>Merchant</th><th>Category</th><th class=\"num\">Amount</th></tr></thead><tbody>")
            biggestExpenses.take(10).forEach { t ->
                sb.append("<tr><td>").append(escape(t.txnDate)).append("</td>")
                sb.append("<td>").append(escape(t.displayName)).append("</td>")
                sb.append("<td>").append(escape(t.effectiveCategory ?: "Uncategorized")).append("</td>")
                sb.append("<td class=\"num\">").append(money(t.amount, masked)).append("</td></tr>")
            }
            sb.append("</tbody></table>")
        }

        sb.append("</body></html>")
        return sb.toString()
    }

    private fun kpi(sb: StringBuilder, label: String, value: String) {
        sb.append("<div class=\"kpi\"><div class=\"label\">").append(escape(label))
            .append("</div><div class=\"value\">").append(escape(value)).append("</div></div>")
    }

    private fun percentText(value: Double, masked: Boolean): String =
        if (masked) MASK else String.format(Locale.US, "%.1f%%", value)

    /** Combined Reports print view: cash-flow Sankey rows + Monte Carlo retirement summary. */
    fun buildReports(
        month: YearMonth,
        summary: SpendSummaryDto?,
        monteCarlo: MonteCarloResponseDto?,
        masked: Boolean,
        generatedOn: LocalDate = LocalDate.now(),
    ): String {
        val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        val generated = generatedOn.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
        val sb = StringBuilder()
        sb.append("<!doctype html><html><head><meta charset=\"utf-8\"><title>FinSure Reports</title><style>")
        sb.append("body{font-family:-apple-system,'Segoe UI',Roboto,sans-serif;color:#171717;background:#fff;margin:0;padding:24px;font-size:12px;}")
        sb.append("h1{font-size:20px;margin:0 0 4px;}h2{font-size:14px;margin:20px 0 8px;}")
        sb.append(".meta{color:#555;margin:4px 0 12px;}")
        sb.append("table{width:100%;border-collapse:collapse;}th,td{padding:6px 4px;text-align:left;border-bottom:1px solid #e5e5e5;}")
        sb.append("th{color:#555;font-size:10px;text-transform:uppercase;letter-spacing:.04em;}td.num,th.num{text-align:right;}")
        sb.append(".kpis{display:flex;gap:12px;margin:12px 0;}.kpi{border:1px solid #e5e5e5;border-radius:8px;padding:10px 12px;flex:1;}")
        sb.append(".kpi .label{color:#555;font-size:10px;text-transform:uppercase;}.kpi .value{font-size:16px;font-weight:600;margin-top:2px;}")
        sb.append("@media print{body{padding:0;}}")
        sb.append("</style></head><body>")
        sb.append("<h1>FinSure \u2014 Reports</h1>")
        sb.append("<div class=\"meta\">").append(escape(monthLabel)).append(" \u00b7 Generated ")
            .append(escape(generated)).append("</div>")

        if (summary != null) {
            sb.append("<div class=\"kpis\">")
            kpi(sb, "Income", money(summary.totalIncome, masked))
            kpi(sb, "Spent", money(summary.totalSpend, masked))
            kpi(sb, "Net saved", money(summary.netSaved, masked, showSign = true))
            sb.append("</div>")
            val flow = buildSankeyModel(
                incomeCategories = summary.incomeCategories,
                expenseCategories = summary.categories,
                totalIncome = summary.totalIncome,
                totalSpend = summary.totalSpend,
            )
            if (!flow.isEmpty) {
                sb.append("<h2>Cash flow \u2014 where your money flows</h2>")
                sb.append("<table><thead><tr><th>Side</th><th>Category</th><th class=\"num\">Amount</th><th class=\"num\">Share</th></tr></thead><tbody>")
                flow.left.forEach { node ->
                    sb.append("<tr><td>Income / funding</td><td>").append(escape(node.label)).append("</td>")
                    sb.append("<td class=\"num\">").append(money(node.value, masked)).append("</td>")
                    sb.append("<td class=\"num\">").append(percentText(flow.sharePct(node.value), masked)).append("</td></tr>")
                }
                flow.right.forEach { node ->
                    sb.append("<tr><td>Spending / saved</td><td>").append(escape(node.label)).append("</td>")
                    sb.append("<td class=\"num\">").append(money(node.value, masked)).append("</td>")
                    sb.append("<td class=\"num\">").append(percentText(flow.sharePct(node.value), masked)).append("</td></tr>")
                }
                sb.append("</tbody></table>")
            }
        }

        if (monteCarlo != null) {
            sb.append("<h2>Monte Carlo \u2014 retirement success</h2>")
            sb.append("<div class=\"kpis\">")
            kpi(
                sb,
                "Success probability",
                percentText(monteCarlo.successProbabilityPct, masked) +
                    " \u00b7 " + successBandLabel(monteCarlo.successProbabilityPct),
            )
            kpi(sb, "Median at retirement", money(monteCarlo.medianCorpusAtRetirement, masked))
            kpi(
                sb,
                "10th\u201390th percentile",
                "${money(monteCarlo.p10CorpusAtRetirement, masked)} \u2013 ${money(monteCarlo.p90CorpusAtRetirement, masked)}",
            )
            kpi(
                sb,
                "Chance of FIRE target",
                percentText(monteCarlo.probabilityReachingFireTargetPct, masked),
            )
            sb.append("</div>")
            if (monteCarlo.assumptionsNote.isNotBlank()) {
                sb.append("<div class=\"meta\">")
                    .append(escape(maskInsightCopy(monteCarlo.assumptionsNote, masked)))
                    .append("</div>")
            }
            val points = monteCarloChartPoints(monteCarlo)
            if (points.isNotEmpty()) {
                val step = maxOf(1, points.size / 6)
                val sampled = points.filterIndexed { index, _ ->
                    index == 0 || index == points.lastIndex || index % step == 0
                }.distinctBy { it.age }
                sb.append("<table><thead><tr><th>Age</th><th class=\"num\">P10</th><th class=\"num\">Median</th><th class=\"num\">P90</th><th class=\"num\">FIRE target</th></tr></thead><tbody>")
                sampled.forEach { point ->
                    sb.append("<tr><td>").append(point.age).append("</td>")
                    sb.append("<td class=\"num\">").append(money(point.p10, masked)).append("</td>")
                    sb.append("<td class=\"num\">").append(money(point.p50, masked)).append("</td>")
                    sb.append("<td class=\"num\">").append(money(point.p90, masked)).append("</td>")
                    sb.append("<td class=\"num\">").append(money(point.target, masked)).append("</td></tr>")
                }
                sb.append("</tbody></table>")
            }
        }

        sb.append("</body></html>")
        return sb.toString()
    }
}
