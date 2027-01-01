package com.finsure.mobile.core.report

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient

/** Hands an HTML report to Android's system print sheet (printer or Save as PDF). */
object ReportPrinter {
    private var activeView: WebView? = null

    fun print(context: Context, html: String) {
        val webView = WebView(context)
        activeView = webView
        webView.settings.javaScriptEnabled = false
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager =
                    context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = view?.createPrintDocumentAdapter("FinSure Report") ?: return
                printManager.print("FinSure Report", adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
