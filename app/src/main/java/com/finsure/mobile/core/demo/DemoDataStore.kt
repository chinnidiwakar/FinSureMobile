package com.finsure.mobile.core.demo

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.abs

/**
 * Thread-safe, date-anchored, in-memory dataset matching the FinOS `/v1/` JSON contract.
 * Completely synthetic data — zero network calls and zero personal data.
 */
class DemoDataStore {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    private val accounts = mutableListOf<MutableMap<String, JsonElement>>()
    private val investments = mutableListOf<MutableMap<String, JsonElement>>()
    private val insights = mutableListOf<MutableMap<String, JsonElement>>()
    private val loans = mutableListOf<MutableMap<String, JsonElement>>()
    private val transactions = mutableListOf<MutableMap<String, JsonElement>>()
    private val bills = mutableListOf<MutableMap<String, JsonElement>>()
    private val rules = mutableListOf<MutableMap<String, JsonElement>>()

    private val activeRecurring = mutableListOf<JsonObject>()
    private val candidateRecurring = mutableListOf<JsonObject>()

    init {
        reset()
    }

    fun reset() = synchronized(lock) {
        accounts.clear()
        investments.clear()
        insights.clear()
        loans.clear()
        transactions.clear()
        bills.clear()
        rules.clear()
        activeRecurring.clear()
        candidateRecurring.clear()

        val today = LocalDate.now()
        val todayIso = today.toString()

        // ── Accounts ────────────────────────────────────────────────────────
        accounts += acct("acc-hdfc", "HDFC Savings", "HDFC Bank", "savings_account", true, 148500.0, todayIso, "4821")
        accounts += acct("acc-icici", "ICICI Salary", "ICICI Bank", "savings_account", true, 62300.0, todayIso, "9014")
        accounts += acct("acc-wallet", "Amazon Pay Wallet", "Amazon Pay", "wallet", true, 3450.0, todayIso, null)
        accounts += acct("acc-cash", "Cash", "Physical Cash", "wallet", true, 4200.0, todayIso, null)
        accounts += acct("acc-cc-regalia", "Regalia Gold", "HDFC Bank", "credit_card", false, 18420.0, todayIso, "6520", creditLimit = 350000.0)
        accounts += acct("acc-cc-amazon", "Amazon Pay Card", "ICICI Bank", "credit_card", false, 7850.0, todayIso, "3109", creditLimit = 180000.0)
        accounts += acct("acc-fd", "Emergency FD", "HDFC Bank", "fd", true, 250000.0, todayIso, "7712")
        accounts += acct("acc-ppf", "PPF Account", "SBI", "ppf", true, 315000.0, todayIso, "2204")
        accounts += acct("acc-home", "Whitefield Flat", "Self", "property", true, 8500000.0, todayIso, null)
        accounts += acct("acc-car", "City Hatchback", "Self", "vehicle", true, 620000.0, todayIso, null)
        accounts += acct("acc-btc", "Bitcoin", "Self custody", "crypto", true, 185000.0, todayIso, null)
        accounts += acct("acc-art", "Studio prints", "Self", "other_asset", true, 45000.0, todayIso, null)
        accounts += acct("acc-family", "Family advance", "Family", "other_liability", false, 25000.0, todayIso, null)
        loans += loan("loan-home", "Home loan", "HDFC Bank", 4200000.0, 38500.0)
        insights += insight("ins-1", "idle_cash", "high", "Idle cash in savings", "HDFC Savings has sat above ₹1L for 30 days.")
        insights += insight("ins-2", "net_worth_milestone", "medium", "Net worth crossed a milestone", "Your INR net worth moved up this month.")

        // ── Investments ─────────────────────────────────────────────────────
        investments += inv("inv-1", "mutual_fund", "Nifty 50 Index Fund", "NIFTY50", 240000.0, 298400.0, 1280.4, 187.44, "Groww", todayIso)
        investments += inv("inv-2", "mutual_fund", "Parag Parikh Flexi Cap", "PPFAS", 180000.0, 226800.0, 2450.0, 73.47, "Groww", todayIso)
        investments += inv("inv-3", "stock", "Reliance Industries", "RELIANCE", 68500.0, 79200.0, 50.0, 1370.0, "Zerodha", todayIso)
        investments += inv("inv-4", "stock", "TCS", "TCS", 74000.0, 81400.0, 20.0, 3700.0, "Zerodha", todayIso)
        investments += inv("inv-5", "gold", "Sovereign Gold Bond", "SGB2031", 92000.0, 114600.0, 14.0, 6571.4, "Zerodha", todayIso)
        investments += inv("inv-6", "us_stock", "Vanguard S&P 500 ETF", "VOO", 110000.0, 131500.0, 2.5, 44000.0, "INDmoney", todayIso)
        investments += inv("inv-7", "crypto", "Bitcoin", "BTC", 140000.0, 185000.0, 0.12, 1541666.0, "Manual", todayIso)

        // ── Transactions (last 4 months) ────────────────────────────────────
        val ymNow = YearMonth.from(today)
        for (mOffset in 0..3) {
            val ym = ymNow.minusMonths(mOffset.toLong())
            val maxDay = if (mOffset == 0) today.dayOfMonth else ym.lengthOfMonth()

            fun addOn(day: Int, idSuffix: String, acctId: String, amount: Double, type: String, desc: String, merchant: String, cat: String, src: String = "email", review: Boolean = false) {
                if (day > maxDay) return
                val d = ym.atDay(day).toString()
                transactions += txn(
                    id = "txn-$ym-$idSuffix",
                    date = d,
                    amount = amount,
                    txnType = type,
                    desc = desc,
                    merchant = merchant,
                    category = cat,
                    accountId = acctId,
                    source = src,
                    needsReview = review,
                )
            }

            addOn(1, "sal", "acc-icici", 125000.0, "standard", "NEFT CR ACME TECH SALARY", "Acme Technologies", "Salary")
            addOn(2, "rent", "acc-hdfc", -26000.0, "standard", "UPI RENT LANDLORD", "House Rent", "Rent")
            addOn(5, "sip1", "acc-hdfc", -15000.0, "investment", "ACH DR NIFTY50 SIP", "Groww SIP", "Investments")
            addOn(6, "groc1", "acc-cc-amazon", -3420.0, "standard", "BIGBASKET GROCERY", "BigBasket", "Groceries")
            addOn(8, "util1", "acc-hdfc", -1890.0, "standard", "AIRTEL FIBER BROADBAND", "Airtel", "Utilities")
            addOn(10, "din1", "acc-cc-regalia", -1240.0, "standard", "SWIGGY ORDER", "Swiggy", "Dining")
            addOn(12, "sub1", "acc-cc-regalia", -649.0, "standard", "NETFLIX.COM", "Netflix", "Subscriptions")
            addOn(14, "fuel", "acc-cc-regalia", -2800.0, "standard", "INDIAN OIL FUEL", "IndianOil", "Transport")
            addOn(16, "groc2", "acc-cc-amazon", -2180.0, "standard", "BLINKIT ORDER", "Blinkit", "Groceries")
            addOn(18, "ccpay", "acc-hdfc", -18500.0, "cc_payment", "CRED CC PAYMENT", "CRED", "Credit Card Payment")
            addOn(20, "shop", "acc-cc-amazon", -4599.0, "standard", "AMAZON INDIA", "Amazon", "Shopping", review = mOffset == 0)
            addOn(22, "din2", "acc-wallet", -620.0, "standard", "ZOMATO DINING", "Zomato", "Dining", src = "sms")
            addOn(25, "elec", "acc-hdfc", -2350.0, "standard", "ELECTRICITY BILL", "Power Utility", "Utilities")
            addOn(26, "trf", "acc-icici", -25000.0, "transfer", "IMPS SELF TRANSFER", "Self Transfer", "Transfer")
            if (mOffset == 0 && today.dayOfMonth >= 3) {
                addOn(today.dayOfMonth.coerceAtLeast(3), "rev2", "acc-hdfc", -980.0, "standard", "UPI MERCHANT PAY", "Corner Cafe", "Dining", src = "sms", review = true)
            }
        }
        transactions.sortByDescending { it["txn_date"]?.jsonPrimitive?.contentOrNull.orEmpty() }

        // ── Bills ───────────────────────────────────────────────────────────
        bills += bill("bill-1", "credit_card", "Credit Card", "Regalia Gold ••6520", "acc-cc-regalia", 18420.0, 2200.0, today.plusDays(3).toString(), "open", "due_soon", 3)
        bills += bill("bill-2", "credit_card", "Credit Card", "Amazon Pay ••3109", "acc-cc-amazon", 7850.0, 800.0, today.plusDays(11).toString(), "open", "upcoming", 11)
        bills += bill("bill-3", "utility", "Broadband", "Airtel Fiber", null, 1890.0, null, today.plusDays(14).toString(), "open", "upcoming", 14)
        bills += bill("bill-4", "rent", "Rent", "Apartment Rent", "acc-hdfc", 26000.0, null, today.plusDays(9).toString(), "open", "upcoming", 9)
        bills += bill("bill-5", "utility", "Electricity", "Power Utility", "acc-hdfc", 2350.0, null, today.minusDays(5).toString(), "paid", "paid", -5)

        // ── Recurring ───────────────────────────────────────────────────────
        activeRecurring += buildJsonObject {
            put("id", "rec-1"); put("merchant_label", "Apartment Rent"); put("kind", "RENT")
            put("cadence", "monthly"); put("confidence", "high"); put("status", "active")
            put("typical_amount", 26000.0); put("amount_varies", false); put("occurrences", 12)
            put("months_seen", 12); put("next_expected", today.plusDays(9).toString()); put("suggested_category", "Rent")
        }
        activeRecurring += buildJsonObject {
            put("id", "rec-2"); put("merchant_label", "Airtel Fiber"); put("kind", "UTILITY")
            put("cadence", "monthly"); put("confidence", "high"); put("status", "active")
            put("typical_amount", 1890.0); put("amount_varies", false); put("occurrences", 10)
            put("months_seen", 10); put("next_expected", today.plusDays(14).toString()); put("suggested_category", "Utilities")
        }
        activeRecurring += buildJsonObject {
            put("id", "rec-3"); put("merchant_label", "Netflix"); put("kind", "SUBSCRIPTION")
            put("cadence", "monthly"); put("confidence", "high"); put("status", "active")
            put("typical_amount", 649.0); put("amount_varies", false); put("occurrences", 9)
            put("months_seen", 9); put("next_expected", today.plusDays(19).toString()); put("suggested_category", "Subscriptions")
        }
        candidateRecurring += buildJsonObject {
            put("id", "rec-4"); put("merchant_label", "Groww SIP"); put("kind", "INVESTMENT")
            put("cadence", "monthly"); put("confidence", "medium"); put("status", "candidate")
            put("typical_amount", 15000.0); put("amount_varies", false); put("occurrences", 6)
            put("months_seen", 6); put("next_expected", today.plusDays(12).toString()); put("suggested_category", "Investments")
        }

        // ── Category Rules ──────────────────────────────────────────────────
        rules += mutableMapOf(
            "id" to JsonPrimitive("rule-1"), "source" to JsonPrimitive("user"),
            "pattern" to JsonPrimitive("SWIGGY"), "pattern_type" to JsonPrimitive("contains"),
            "category" to JsonPrimitive("Dining"), "priority" to JsonPrimitive(10),
            "is_active" to JsonPrimitive(true), "hit_count" to JsonPrimitive(24),
        )
        rules += mutableMapOf(
            "id" to JsonPrimitive("rule-2"), "source" to JsonPrimitive("user"),
            "pattern" to JsonPrimitive("BIGBASKET"), "pattern_type" to JsonPrimitive("contains"),
            "category" to JsonPrimitive("Groceries"), "priority" to JsonPrimitive(10),
            "is_active" to JsonPrimitive(true), "hit_count" to JsonPrimitive(16),
        )
    }

    fun handle(method: String, path: String, query: Map<String, String>, body: String?): Pair<Int, String> = synchronized(lock) {
        val clean = path.removePrefix("/api").trimEnd('/')
        val bodyObj = body?.takeIf { it.isNotBlank() }?.let {
            runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
        }

        return@synchronized when {
            method == "GET" && clean == "/v1/auth/me" -> 200 to json.encodeToString(DemoSessionState.demoPerson)
            method == "GET" && clean == "/v1/appearance" -> 200 to """{"theme_switching_enabled":true}"""
            method == "POST" && clean == "/v1/auth/logout" -> 200 to """{"ok":true}"""
            method == "POST" && clean == "/v1/auth/change-password" -> 400 to """{"detail":"Password changes are disabled in Demo Mode."}"""

            method == "GET" && clean == "/v1/dashboard/summary" -> 200 to dashboardSummary()
            method == "GET" && clean == "/v1/insights" -> 200 to jsonObjString(JsonArray(insights.map { JsonObject(it) }))
            method == "POST" && clean.matches(Regex("/v1/insights/[^/]+/ack")) -> {
                val id = clean.split("/")[3]
                val row = insights.firstOrNull { it["id"]?.jsonPrimitive?.contentOrNull == id }
                if (row == null) 404 to """{"detail":"Insight not found"}"""
                else {
                    insights.remove(row)
                    200 to JsonObject(row).toString()
                }
            }
            method == "GET" && clean == "/v1/loans" -> 200 to loansSummary()
            method == "GET" && clean == "/v1/holdings/sparklines" -> 200 to holdingsSparklines()

            method == "GET" && clean == "/v1/transactions" -> 200 to listTransactions(query)
            method == "GET" && clean == "/v1/transactions/duplicates" -> 200 to "[]"
            method == "POST" && clean == "/v1/transactions" -> createTransaction(bodyObj)
            method == "PATCH" && clean.matches(Regex("/v1/transactions/[^/]+/category")) -> {
                val id = clean.split("/")[3]
                val cat = bodyObj?.get("user_category")?.jsonPrimitive?.contentOrNull
                updateTxnField(id, "user_category", cat?.let { JsonPrimitive(it) } ?: JsonNull, clearReview = true)
            }
            method == "PATCH" && clean.matches(Regex("/v1/transactions/[^/]+/notes")) -> {
                val id = clean.split("/")[3]
                val notes = bodyObj?.get("notes")?.jsonPrimitive?.contentOrNull
                updateTxnField(id, "notes", notes?.let { JsonPrimitive(it) } ?: JsonNull)
            }
            method == "DELETE" && clean.matches(Regex("/v1/transactions/[^/]+")) -> {
                val id = clean.split("/")[3]
                transactions.removeAll { it["id"]?.jsonPrimitive?.contentOrNull == id }
                204 to ""
            }

            method == "GET" && clean == "/v1/spend/summary" -> 200 to spendSummary(query["month"])
            method == "GET" && clean == "/v1/spend/cashflow" -> 200 to cashflowSummary(query["month"])
            method == "GET" && clean == "/v1/spend/transactions" -> 200 to listSpendTransactions(query)

            method == "GET" && clean == "/v1/bills" -> 200 to jsonObjString(JsonArray(bills.map { JsonObject(it) }))
            method == "GET" && clean == "/v1/bills/summary" -> 200 to billsSummary()
            method == "PATCH" && clean.matches(Regex("/v1/bills/[^/]+")) -> patchBill(clean.split("/")[3], bodyObj)
            method == "POST" && clean == "/v1/bills" -> createBill(bodyObj)

            method == "GET" && clean == "/v1/recurring" -> 200 to buildJsonObject {
                put("active", JsonArray(activeRecurring))
                put("candidates", JsonArray(candidateRecurring))
            }.toString()
            method == "PATCH" && clean.startsWith("/v1/recurring/") -> 200 to (activeRecurring.firstOrNull()?.toString() ?: "{}")

            method == "GET" && clean == "/v1/investments/net-worth-history" -> 200 to netWorthHistory()
            method == "GET" && clean == "/v1/investments/portfolio" -> 200 to portfolioSummary()

            method == "GET" && clean == "/v1/holdings" -> 200 to jsonObjString(JsonArray(accounts.map { JsonObject(it) }))
            method == "POST" && clean == "/v1/holdings" -> 200 to JsonObject(accounts.first()).toString()
            method == "PATCH" && clean.startsWith("/v1/holdings/") -> 200 to JsonObject(accounts.first()).toString()
            method == "DELETE" && clean.startsWith("/v1/holdings/") -> 204 to ""
            method == "POST" && clean.contains("/valuations") -> 200 to JsonObject(accounts.first()).toString()

            method == "GET" && clean == "/v1/categories/standard" || method == "GET" && clean == "/v1/categories/used" ->
                200 to buildJsonArray {
                    listOf("Salary", "Rent", "Groceries", "Dining", "Utilities", "Transport", "Shopping", "Subscriptions", "Investments", "Transfer", "Credit Card Payment").forEach { add(JsonPrimitive(it)) }
                }.toString()
            method == "GET" && clean == "/v1/categories/rules" -> 200 to JsonArray(rules.map { JsonObject(it) }).toString()
            method == "POST" && clean == "/v1/categories/rules" -> {
                val r = mutableMapOf<String, JsonElement>(
                    "id" to JsonPrimitive("rule-${UUID.randomUUID().toString().take(8)}"),
                    "source" to JsonPrimitive("user"),
                    "pattern" to (bodyObj?.get("pattern") ?: JsonPrimitive("")),
                    "pattern_type" to (bodyObj?.get("pattern_type") ?: JsonPrimitive("contains")),
                    "category" to (bodyObj?.get("category") ?: JsonPrimitive("Uncategorized")),
                    "priority" to JsonPrimitive(10),
                    "is_active" to JsonPrimitive(true),
                    "hit_count" to JsonPrimitive(0),
                )
                rules.add(0, r)
                200 to JsonObject(r).toString()
            }
            method == "DELETE" && clean.startsWith("/v1/categories/rules/") -> {
                val id = clean.split("/")[4]
                rules.removeAll { it["id"]?.jsonPrimitive?.contentOrNull == id }
                204 to ""
            }
            method == "POST" && clean == "/v1/categories/apply" -> 200 to """{"rules_applied":2,"llm_applied":0,"total_updated":2}"""

            method == "GET" && clean == "/v1/connections" -> 200 to demoConnections()
            method == "GET" && clean.matches(Regex("/v1/connectors/[^/]+")) -> {
                val key = clean.split("/")[3]
                200 to when (key) {
                    "groww" -> """{"configured":true,"token_connected":true,"holdings_count":2,"last_synced_at":"${LocalDate.now()}"}"""
                    "zerodha" -> """{"configured":true,"token_connected":true,"holdings_count":3,"last_synced_at":"${LocalDate.now()}"}"""
                    else -> """{"configured":false,"token_connected":false,"holdings_count":0}"""
                }
            }
            method == "GET" && clean == "/v1/connectors/zerodha/login-url" -> 400 to """{"detail":"Live broker sign-in is disabled in Demo Mode."}"""
            method == "POST" && clean.endsWith("/sync") -> 200 to """{"ok":true}"""

            method == "GET" && clean == "/v1/statement-secrets/" -> 200 to """{"dob_set":true,"overrides_count":0}"""
            method == "GET" && clean == "/v1/ingest/sms/token" -> 400 to """{"detail":"SMS forwarding is disabled in Demo Mode."}"""
            method == "GET" && clean == "/v1/ingest/activity" -> 200 to demoSmsActivity()
            method == "POST" && clean.contains("/ingest/events/") -> 200 to """{"ok":true}"""

            else -> 200 to "{}"
        }
    }

    private fun dashboardSummary(): String {
        val today = LocalDate.now()
        val monthly = (5 downTo 0).map { offset ->
            val ym = YearMonth.from(today).minusMonths(offset.toLong()).toString()
            val spend = listOf(58200.0, 62400.0, 54900.0, 68100.0, 59300.0, currentMonthSpend(ym))[5 - offset]
            buildJsonObject {
                put("month", ym)
                put("total", spend)
                put("income", 125000.0)
                put("txn_count", 14)
            }
        }
        val totalInv = investments.sumOf { it["current_value"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val cashAssets = accounts.filter {
            it["is_asset"]?.jsonPrimitive?.contentOrNull == "true" &&
                it["holding_type"]?.jsonPrimitive?.contentOrNull != "crypto"
        }.sumOf { it["current_balance"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val liabilities = accounts.filter { it["is_asset"]?.jsonPrimitive?.contentOrNull == "false" }
            .sumOf { it["current_balance"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val loanLiabilities = loans.sumOf { it["outstanding_balance"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val nw = cashAssets + totalInv - liabilities - loanLiabilities
        return buildJsonObject {
            put("monthly_spend", JsonArray(monthly))
            put("recent_transactions", JsonArray(transactions.take(8).map { JsonObject(it) }))
            put("total_transactions", transactions.size)
            put("accounts", JsonArray(accounts.map { JsonObject(it) }))
            put("net_worth", nw)
            put("net_worth_gross", nw)
            put("net_worth_own", nw)
            put("counterparty_receivable", 0.0)
            put("counterparty_payable", 0.0)
            put("total_investments", totalInv)
            put("net_worth_as_of", today.toString())
            put("net_worth_synced_at", "${today}T09:30:00Z")
            put("fx_missing", false)
            put("unlinked_loan_liabilities", loanLiabilities)
        }.toString()
    }

    private fun currentMonthSpend(ym: String): Double =
        transactions
            .filter {
                it["txn_date"]?.jsonPrimitive?.contentOrNull?.startsWith(ym) == true &&
                    (it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) < 0 &&
                    it["txn_type"]?.jsonPrimitive?.contentOrNull !in setOf("transfer", "cc_payment", "investment")
            }
            .sumOf { abs(it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) }

    private fun listTransactions(query: Map<String, String>): String {
        val search = query["search"]?.trim()?.lowercase().orEmpty()
        val needsReview = query["needs_review"] == "true"
        val accountId = query["account_id"]
        val page = query["page"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val pageSize = query["page_size"]?.toIntOrNull()?.coerceIn(1, 100) ?: 50

        val filtered = transactions.filter { t ->
            if (needsReview && t["needs_review"]?.jsonPrimitive?.contentOrNull != "true") return@filter false
            if (!accountId.isNullOrBlank() && t["account_id"]?.jsonPrimitive?.contentOrNull != accountId) return@filter false
            if (search.isNotBlank()) {
                val hay = "${t["merchant_clean"]?.jsonPrimitive?.contentOrNull.orEmpty()} ${t["description_raw"]?.jsonPrimitive?.contentOrNull.orEmpty()} ${t["category"]?.jsonPrimitive?.contentOrNull.orEmpty()}".lowercase()
                if (!hay.contains(search)) return@filter false
            }
            true
        }
        val slice = filtered.drop((page - 1) * pageSize).take(pageSize)
        return buildJsonObject {
            put("items", JsonArray(slice.map { JsonObject(it) }))
            put("total", filtered.size)
            put("page", page)
            put("page_size", pageSize)
        }.toString()
    }

    private fun listSpendTransactions(query: Map<String, String>): String {
        val month = query["month"].orEmpty()
        val cat = query["category"]
        val reviewOnly = query["review"] == "true"
        val filtered = transactions.filter { t ->
            if (month.isNotBlank() && t["txn_date"]?.jsonPrimitive?.contentOrNull?.startsWith(month) != true) return@filter false
            if (reviewOnly && t["needs_review"]?.jsonPrimitive?.contentOrNull != "true") return@filter false
            if (!cat.isNullOrBlank()) {
                val eff = t["user_category"]?.jsonPrimitive?.contentOrNull ?: t["category"]?.jsonPrimitive?.contentOrNull
                if (eff != cat) return@filter false
            }
            true
        }
        return buildJsonObject {
            put("items", JsonArray(filtered.map { JsonObject(it) }))
            put("total", filtered.size)
            put("page", 1)
            put("page_size", 50)
        }.toString()
    }

    private fun createTransaction(body: JsonObject?): Pair<Int, String> {
        val amtRaw = body?.get("amount")?.jsonPrimitive?.doubleOrNull ?: 0.0
        val direction = body?.get("direction")?.jsonPrimitive?.contentOrNull ?: "debit"
        val signed = if (direction == "credit") abs(amtRaw) else -abs(amtRaw)
        val item = txn(
            id = "txn-manual-${UUID.randomUUID().toString().take(8)}",
            date = body?.get("txn_date")?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString(),
            amount = signed,
            txnType = body?.get("txn_type")?.jsonPrimitive?.contentOrNull ?: "standard",
            desc = body?.get("description")?.jsonPrimitive?.contentOrNull ?: "Manual entry",
            merchant = body?.get("merchant")?.jsonPrimitive?.contentOrNull ?: body?.get("description")?.jsonPrimitive?.contentOrNull ?: "Manual entry",
            category = body?.get("category")?.jsonPrimitive?.contentOrNull ?: "Uncategorized",
            accountId = body?.get("account_id")?.jsonPrimitive?.contentOrNull ?: "acc-hdfc",
            source = "manual",
            needsReview = false,
        )
        transactions.add(0, item)
        return 200 to JsonObject(item).toString()
    }

    private fun updateTxnField(id: String, key: String, value: JsonElement, clearReview: Boolean = false): Pair<Int, String> {
        val t = transactions.firstOrNull { it["id"]?.jsonPrimitive?.contentOrNull == id }
            ?: return 404 to """{"detail":"Not found"}"""
        t[key] = value
        if (clearReview) t["needs_review"] = JsonPrimitive(false)
        return 200 to JsonObject(t).toString()
    }

    private fun spendSummary(monthParam: String?): String {
        val ym = monthParam?.takeIf { it.length == 7 } ?: YearMonth.now().toString()
        val prevYm = YearMonth.parse(ym).minusMonths(1).toString()
        val monthTxns = transactions.filter {
            it["txn_date"]?.jsonPrimitive?.contentOrNull?.startsWith(ym) == true &&
                it["txn_type"]?.jsonPrimitive?.contentOrNull !in setOf("transfer", "cc_payment", "investment")
        }
        val expenses = monthTxns.filter { (it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) < 0 }
        val incomes = monthTxns.filter { (it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) > 0 }
        val totalSpend = expenses.sumOf { abs(it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) }
        val totalIncome = incomes.sumOf { it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val prevSpend = currentMonthSpend(prevYm).takeIf { it > 0.0 } ?: 59300.0
        val byCat = expenses.groupBy {
            it["user_category"]?.jsonPrimitive?.contentOrNull ?: it["category"]?.jsonPrimitive?.contentOrNull ?: "Uncategorized"
        }.map { (cat, rows) ->
            val sum = rows.sumOf { abs(it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) }
            buildJsonObject {
                put("category", cat)
                put("total", sum)
                put("txn_count", rows.size)
                put("user_set_count", rows.count { it["user_category"] != null && it["user_category"] != JsonNull })
                put("pct", if (totalSpend > 0) (sum / totalSpend) * 100.0 else 0.0)
                put("prev_total", sum * 0.92)
            }
        }
        val daily = expenses.groupBy { it["txn_date"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            .toSortedMap()
            .map { (day, rows) ->
                buildJsonObject {
                    put("day", day)
                    put("total", rows.sumOf { abs(it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0) })
                }
            }
        val reviewCount = transactions.count { it["needs_review"]?.jsonPrimitive?.contentOrNull == "true" }
        return buildJsonObject {
            put("month", ym)
            put("total_spend", totalSpend)
            put("total_income", totalIncome)
            put("prev_total_spend", prevSpend)
            put("prev_total_income", 125000.0)
            put("daily_spend", JsonArray(daily))
            put("prev_daily_spend", JsonArray(emptyList()))
            put("provisional_count", 0)
            put("provisional_spend", 0.0)
            put("uncategorized_count", 0)
            put("auto_cat_count", expenses.size)
            put("user_cat_count", 0)
            put("review_count", reviewCount)
            put("categories", JsonArray(byCat))
            put("income_categories", JsonArray(listOf(buildJsonObject {
                put("category", "Salary"); put("total", totalIncome); put("txn_count", incomes.size)
                put("user_set_count", 0); put("pct", 100.0); put("prev_total", 125000.0)
            })))
        }.toString()
    }

    private fun cashflowSummary(monthParam: String?): String {
        val ym = monthParam?.takeIf { it.length == 7 } ?: YearMonth.now().toString()
        val spend = currentMonthSpend(ym)
        return buildJsonObject {
            put("month", ym)
            put("total_in", 125000.0)
            put("total_out", spend + 15000.0)
            put("items", JsonArray(listOf(
                buildJsonObject { put("type", "income"); put("label", "Salary"); put("total", 125000.0); put("pct", 100.0); put("txn_count", 1) },
                buildJsonObject { put("type", "expense"); put("label", "Spending"); put("total", spend); put("pct", 70.0); put("txn_count", 10) },
                buildJsonObject { put("type", "investment"); put("label", "Investments"); put("total", 15000.0); put("pct", 30.0); put("txn_count", 1); put("excluded_from_total", true) },
            )))
        }.toString()
    }

    private fun billsSummary(): String {
        val open = bills.filter { it["status"]?.jsonPrimitive?.contentOrNull == "open" }
        val dueSoon = open.filter { it["display_status"]?.jsonPrimitive?.contentOrNull == "due_soon" }
        return buildJsonObject {
            put("open_count", open.size)
            put("overdue_count", 0)
            put("due_soon_count", dueSoon.size)
            put("overdue_total", 0.0)
            put("due_soon_total", dueSoon.sumOf { it["amount_due"]?.jsonPrimitive?.doubleOrNull ?: 0.0 })
        }.toString()
    }

    private fun patchBill(id: String, body: JsonObject?): Pair<Int, String> {
        val b = bills.firstOrNull { it["id"]?.jsonPrimitive?.contentOrNull == id }
            ?: return 404 to """{"detail":"Not found"}"""
        val newStatus = body?.get("status")?.jsonPrimitive?.contentOrNull
        if (newStatus != null) {
            b["status"] = JsonPrimitive(newStatus)
            b["display_status"] = JsonPrimitive(newStatus)
            if (newStatus == "paid") b["paid_at"] = JsonPrimitive(LocalDate.now().toString())
        }
        return 200 to JsonObject(b).toString()
    }

    private fun createBill(body: JsonObject?): Pair<Int, String> {
        val b = bill(
            id = "bill-${UUID.randomUUID().toString().take(8)}",
            kind = body?.get("kind")?.jsonPrimitive?.contentOrNull ?: "utility",
            category = body?.get("category")?.jsonPrimitive?.contentOrNull,
            biller = body?.get("biller")?.jsonPrimitive?.contentOrNull ?: "New Bill",
            accountId = null,
            amountDue = body?.get("amount_due")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: 0.0,
            minDue = null,
            dueDate = body?.get("due_date")?.jsonPrimitive?.contentOrNull ?: LocalDate.now().plusDays(14).toString(),
            status = "open",
            displayStatus = "upcoming",
            daysUntilDue = 14,
        )
        bills.add(0, b)
        return 200 to JsonObject(b).toString()
    }

    private fun netWorthHistory(): String {
        val today = LocalDate.now()
        val base = 1520000.0
        val points = (11 downTo 0).map { i ->
            val d = today.minusMonths(i.toLong()).toString()
            val nw = base + (11 - i) * 28500.0 + if (i % 3 == 0) -9000.0 else 6500.0
            buildJsonObject {
                put("date", d)
                put("net_worth", nw)
                put("net_worth_own", nw)
                put("total_assets", nw + 26270.0)
                put("total_liabilities", 26270.0)
            }
        }
        return JsonArray(points).toString()
    }

    private fun portfolioSummary(): String {
        val totalInv = investments.sumOf { it["invested_value"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val totalCur = investments.sumOf { it["current_value"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val totalPnl = totalCur - totalInv
        val labels = mapOf(
            "mutual_fund" to "Mutual Funds",
            "stock" to "Stocks",
            "gold" to "Gold",
            "us_stock" to "US Stocks",
            "crypto" to "Crypto",
        )
        val byType = investments.groupBy { it["holding_type"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            .map { (type, rows) ->
                val invSum = rows.sumOf { it["invested_value"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
                val curSum = rows.sumOf { it["current_value"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
                val pnl = curSum - invSum
                buildJsonObject {
                    put("holding_type", type)
                    put("label", labels[type] ?: type)
                    put("count", rows.size)
                    put("invested", invSum)
                    put("current", curSum)
                    put("pnl", pnl)
                    put("pnl_pct", if (invSum > 0) (pnl / invSum) * 100.0 else 0.0)
                    put("tracks_returns", true)
                    put("last_synced", LocalDate.now().toString())
                    put("last_synced_at", "${LocalDate.now()}T09:30:00Z")
                }
            }
        return buildJsonObject {
            put("total_invested", totalInv)
            put("total_current", totalCur)
            put("total_pnl", totalPnl)
            put("total_pnl_pct", if (totalInv > 0) (totalPnl / totalInv) * 100.0 else 0.0)
            put("last_synced", LocalDate.now().toString())
            put("last_synced_at", "${LocalDate.now()}T09:30:00Z")
            put("by_type", JsonArray(byType))
            put("holdings", JsonArray(investments.map { JsonObject(it) }))
        }.toString()
    }

    private fun demoConnections(): String = buildJsonObject {
        put("providers", JsonArray(listOf(
            buildJsonObject {
                put("key", "google"); put("display_name", "Google (Gmail)")
                put("description", "Auto-reads bank alerts & monthly statements")
                put("configured", true)
                put("connections", JsonArray(listOf(buildJsonObject {
                    put("id", "conn-demo-gmail"); put("provider", "google")
                    put("external_account", "demo@finsure.app"); put("status", "active")
                    put("auto_sync", true); put("last_synced_at", "${LocalDate.now()}T09:00:00Z")
                })))
            },
            buildJsonObject {
                put("key", "indmoney"); put("display_name", "INDmoney")
                put("description", "US stocks & ETF portfolio sync")
                put("configured", true)
                put("connections", JsonArray(emptyList()))
            },
        )))
    }.toString()

    private fun demoSmsActivity(): String {
        val today = LocalDate.now()
        return buildJsonArray {
            add(buildJsonObject {
                put("id", "sms-demo-1"); put("channel", "sms"); put("sender", "AD-HDFCBK-S")
                put("raw_body", "INR 1,240.00 spent on HDFC Bank Card XX6520 at SWIGGY.")
                put("status", "parsed"); put("received_at", "${today}T13:12:00Z")
            })
            add(buildJsonObject {
                put("id", "sms-demo-2"); put("channel", "sms"); put("sender", "AX-ICICIB-S")
                put("raw_body", "Avl Bal in A/c XX9014 is INR 62,300.00.")
                put("status", "parsed"); put("received_at", "${today.minusDays(1)}T08:45:00Z")
            })
        }.toString()
    }

    private fun acct(
        id: String, name: String, inst: String, type: String, isAsset: Boolean,
        balance: Double, asOf: String, last4: String?, creditLimit: Double? = null,
    ): MutableMap<String, JsonElement> {
        val meta = buildJsonObject {
            if (last4 != null) put("last4", last4)
            if (creditLimit != null) put("credit_limit", creditLimit)
        }
        return mutableMapOf(
            "id" to JsonPrimitive(id),
            "nickname" to JsonPrimitive(name),
            "institution" to JsonPrimitive(inst),
            "holding_type" to JsonPrimitive(type),
            "currency" to JsonPrimitive("INR"),
            "is_asset" to JsonPrimitive(isAsset),
            "is_active" to JsonPrimitive(true),
            "metadata" to meta,
            "current_balance" to JsonPrimitive(balance),
            "current_balance_inr" to JsonPrimitive(balance),
            "fx_missing" to JsonPrimitive(false),
            "balance_as_of" to JsonPrimitive(asOf),
        )
    }

    private fun insight(
        id: String, type: String, priority: String, title: String, body: String,
    ): MutableMap<String, JsonElement> = mutableMapOf(
        "id" to JsonPrimitive(id),
        "insight_type" to JsonPrimitive(type),
        "priority" to JsonPrimitive(priority),
        "status" to JsonPrimitive("open"),
        "title" to JsonPrimitive(title),
        "body" to JsonPrimitive(body),
        "dedup_key" to JsonPrimitive(id),
        "payload" to buildJsonObject { },
        "created_at" to JsonPrimitive("${LocalDate.now()}T09:00:00Z"),
    )

    private fun loan(
        id: String, name: String, lender: String, outstanding: Double, emi: Double,
    ): MutableMap<String, JsonElement> = mutableMapOf(
        "id" to JsonPrimitive(id),
        "name" to JsonPrimitive(name),
        "lender" to JsonPrimitive(lender),
        "loan_type" to JsonPrimitive("home"),
        "principal_amount" to JsonPrimitive(outstanding + 350000.0),
        "outstanding_balance" to JsonPrimitive(outstanding),
        "annual_interest_rate" to JsonPrimitive(8.4),
        "tenure_months" to JsonPrimitive(240),
        "emi_amount" to JsonPrimitive(emi),
        "emi_day" to JsonPrimitive(5),
        "paid_pct" to JsonPrimitive(12.0),
        "months_remaining" to JsonPrimitive(210),
    )

    private fun loansSummary(): String {
        val outstanding = loans.sumOf { it["outstanding_balance"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        val emi = loans.sumOf { it["emi_amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
        return buildJsonObject {
            put("loans", JsonArray(loans.map { JsonObject(it) }))
            put("total_outstanding", outstanding)
            put("total_monthly_emi", emi)
        }.toString()
    }

    private fun holdingsSparklines(): String = buildJsonObject {
        accounts.forEach { acct ->
            val id = acct["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val balance = acct["current_balance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            put(id, JsonArray((6 downTo 0).map { offset ->
                buildJsonObject {
                    put("date", LocalDate.now().minusDays(offset * 7L).toString())
                    put("value", balance * (0.94 + (6 - offset) * 0.01))
                }
            }))
        }
    }.toString()

    private fun inv(
        id: String, type: String, name: String, symbol: String, invested: Double, current: Double,
        qty: Double, avg: Double, broker: String, asOf: String,
    ): MutableMap<String, JsonElement> = mutableMapOf(
        "id" to JsonPrimitive(id),
        "holding_type" to JsonPrimitive(type),
        "nickname" to JsonPrimitive(name),
        "trading_symbol" to JsonPrimitive(symbol),
        "quantity" to JsonPrimitive(qty),
        "average_price" to JsonPrimitive(avg),
        "invested_value" to JsonPrimitive(invested),
        "current_value" to JsonPrimitive(current),
        "pnl" to JsonPrimitive(current - invested),
        "pnl_pct" to JsonPrimitive(if (invested > 0) ((current - invested) / invested) * 100.0 else 0.0),
        "broker" to JsonPrimitive(broker),
        "balance_as_of" to JsonPrimitive(asOf),
    )

    private fun txn(
        id: String, date: String, amount: Double, txnType: String, desc: String,
        merchant: String, category: String, accountId: String, source: String, needsReview: Boolean,
    ): MutableMap<String, JsonElement> = mutableMapOf(
        "id" to JsonPrimitive(id),
        "txn_date" to JsonPrimitive(date),
        "amount" to JsonPrimitive(amount),
        "txn_type" to JsonPrimitive(txnType),
        "description_raw" to JsonPrimitive(desc),
        "merchant_clean" to JsonPrimitive(merchant),
        "category" to JsonPrimitive(category),
        "account_id" to JsonPrimitive(accountId),
        "source" to JsonPrimitive(source),
        "confidence" to JsonPrimitive(if (needsReview) "low" else "confirmed"),
        "is_pending" to JsonPrimitive(false),
        "observation_count" to JsonPrimitive(1),
        "needs_review" to JsonPrimitive(needsReview),
    )

    private fun bill(
        id: String, kind: String, category: String?, biller: String, accountId: String?,
        amountDue: Double, minDue: Double?, dueDate: String, status: String, displayStatus: String, daysUntilDue: Int,
    ): MutableMap<String, JsonElement> = mutableMapOf(
        "id" to JsonPrimitive(id),
        "kind" to JsonPrimitive(kind),
        "category" to (category?.let { JsonPrimitive(it) } ?: JsonNull),
        "biller" to JsonPrimitive(biller),
        "account_id" to (accountId?.let { JsonPrimitive(it) } ?: JsonNull),
        "amount_due" to JsonPrimitive(amountDue),
        "min_due" to (minDue?.let { JsonPrimitive(it) } ?: JsonNull),
        "due_date" to JsonPrimitive(dueDate),
        "status" to JsonPrimitive(status),
        "display_status" to JsonPrimitive(displayStatus),
        "days_until_due" to JsonPrimitive(daysUntilDue),
        "source" to JsonPrimitive("auto"),
    )

    private fun jsonObjString(element: JsonElement): String = element.toString()
}
