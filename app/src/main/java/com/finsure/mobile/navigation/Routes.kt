package com.finsure.mobile.navigation

object Routes {
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val SPEND = "spend"
    const val BILLS = "bills"
    const val BILLS_CALENDAR = "bills_calendar"
    const val WEALTH = "wealth"
    const val WEALTH_ANALYTICS = "wealth_analytics"
    const val REPORTS = "reports"
    const val ACCOUNTS = "accounts"
    const val SETTINGS = "settings"
    const val ACCOUNT_SETTINGS = "account_settings"
    const val CONNECTIONS = "connections"
    const val CATEGORY_RULES = "category_rules"
    const val IMPORT_CATALOG = "import_catalog"
    const val STATEMENT_VAULT = "statement_vault"
    const val SMS_ACTIVITY = "sms_activity"
    const val INVITE_CODES = "invite_codes"

    val tabRoutes = listOf(TRANSACTIONS, SPEND, DASHBOARD, BILLS, WEALTH)
}
