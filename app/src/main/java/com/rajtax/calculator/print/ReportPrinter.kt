package com.rajtax.calculator.print

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.OldRegimeComputationResult
import com.rajtax.calculator.model.SelectedTaxRegime
import com.rajtax.calculator.model.TaxComputationResult
import java.io.File
import java.io.FileOutputStream

object ReportPrinter {

    fun openOrShareCombinedPdf(
        activity: Activity,
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult,
        config: BudgetConfig = BudgetConfig.default(),
        share: Boolean = false,
        oldTax: OldRegimeComputationResult? = null,
        selectedRegime: SelectedTaxRegime = SelectedTaxRegime.NEW
    ) {
        val dir = File(activity.cacheDir, "pdfs").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }
            .replace(Regex("[^A-Za-z0-9_]"), "_")
        val stamp = System.currentTimeMillis()
        val regimeTag = if (selectedRegime == SelectedTaxRegime.OLD) "OldRegime" else "NewRegime"
        val outFile = File(dir, "GA55A_Tax_${regimeTag}_${safeName}_${config.fyFileSuffix}_${stamp}.pdf")
        FileOutputStream(outFile).use { fos ->
            PdfReportGenerator.writeCombinedPdf(bundle, tax, fos, config, oldTax, selectedRegime)
        }
        val uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            outFile
        )
        val intent = if (share) {
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        runCatching {
            activity.startActivity(Intent.createChooser(intent, if (share) "Share PDF" else "Open PDF"))
        }.onFailure {
            android.widget.Toast.makeText(
                activity,
                "PDF खोलने के लिए कोई ऐप उपलब्ध नहीं मिला।",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun printGa55a(
        activity: Activity,
        bundle: EmployeeProfileBundle,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }.replace(" ", "_")
        val jobName = "GA55A_${safeName}_${config.fyFileSuffix}"
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, VectorPdfPrintAdapter(jobName) { doc ->
            val info = PdfDocument.PageInfo.Builder(
                PdfReportGenerator.A4_LONG,
                PdfReportGenerator.A4_SHORT,
                1
            ).create()
            val page = doc.startPage(info)
            PdfReportGenerator.drawGa55aPage(page.canvas, bundle, config)
            doc.finishPage(page)
        }, attrs)
    }

    fun printTaxNewRegime(
        activity: Activity,
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult,
        config: BudgetConfig = BudgetConfig.default(),
        oldTax: OldRegimeComputationResult? = null,
        selectedRegime: SelectedTaxRegime = SelectedTaxRegime.NEW
    ) {
        val safeName = bundle.master.employeeName.ifBlank { "Employee" }.replace(" ", "_")
        val regimeTag = if (selectedRegime == SelectedTaxRegime.OLD) "OldRegime" else "NewRegime"
        val jobName = "Tax_${regimeTag}_${safeName}_${config.fyFileSuffix}"
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, VectorPdfPrintAdapter(jobName) { doc ->
            val info = PdfDocument.PageInfo.Builder(
                PdfReportGenerator.A4_SHORT,
                PdfReportGenerator.A4_LONG,
                1
            ).create()
            val page = doc.startPage(info)
            if (selectedRegime == SelectedTaxRegime.OLD && oldTax != null) {
                PdfReportGenerator.drawTaxOldRegimePage(page.canvas, bundle, oldTax, config)
            } else {
                PdfReportGenerator.drawTaxNewRegimePage(page.canvas, bundle, tax, config)
            }
            doc.finishPage(page)
        }, attrs)
    }

    private class VectorPdfPrintAdapter(
        private val jobName: String,
        private val renderPages: (PdfDocument) -> Unit
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val doc = PdfDocument()
            try {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                renderPages(doc)
                FileOutputStream(destination.fileDescriptor).use { fos ->
                    doc.writeTo(fos)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                doc.close()
            }
        }
    }
}
