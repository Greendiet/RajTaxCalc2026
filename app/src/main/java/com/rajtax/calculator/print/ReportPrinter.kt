package com.rajtax.calculator.print

import android.app.Activity
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.model.TaxComputationResult

object ReportPrinter {

    private var activeWebView: WebView? = null

    fun printGa55a(activity: Activity, bundle: EmployeeProfileBundle) {
        val html = ReportHtmlBuilder.buildGa55aDocument(bundle)
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }.replace(" ", "_")
        printHtml(
            activity = activity,
            html = html,
            jobName = "GA55A_${safeName}_2026_27",
            landscape = true
        )
    }

    fun printTaxNewRegime(
        activity: Activity,
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult
    ) {
        val html = ReportHtmlBuilder.buildTaxNewRegimeDocument(bundle, tax)
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }.replace(" ", "_")
        printHtml(
            activity = activity,
            html = html,
            jobName = "Tax_NewRegime_${safeName}_2026_27",
            landscape = false
        )
    }

    fun printCombinedReport(
        activity: Activity,
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult
    ) {
        val html = ReportHtmlBuilder.buildCombinedTwoPageDocument(bundle, tax)
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }.replace(" ", "_")
        printHtml(
            activity = activity,
            html = html,
            jobName = "GA55A_and_Tax_${safeName}_2026_27",
            landscape = false
        )
    }

    private fun printHtml(
        activity: Activity,
        html: String,
        jobName: String,
        landscape: Boolean
    ) {
        val webView = WebView(activity)
        webView.settings.javaScriptEnabled = false
        webView.settings.allowFileAccess = false
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val printAdapter = view.createPrintDocumentAdapter(jobName)
                val mediaSize = if (landscape) {
                    PrintAttributes.MediaSize.ISO_A4.asLandscape()
                } else {
                    PrintAttributes.MediaSize.ISO_A4.asPortrait()
                }
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(mediaSize)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, printAdapter, attrs)
                activeWebView = null
            }
        }
        activeWebView = webView
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
