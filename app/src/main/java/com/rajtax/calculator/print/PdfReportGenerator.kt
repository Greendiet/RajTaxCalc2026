package com.rajtax.calculator.print

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.OldRegimeComputationResult
import com.rajtax.calculator.model.SelectedTaxRegime
import com.rajtax.calculator.model.TaxComputationResult
import java.io.OutputStream

object PdfReportGenerator {

    // PostScript points (1/72 inch): A4 = 595 x 842 pt
    const val A4_SHORT = 595
    const val A4_LONG = 842

    private const val COLOR_NAVY = 0xFF091B3D.toInt()
    private const val COLOR_BLUE = 0xFF003B99.toInt()
    private const val COLOR_LINK_BLUE = 0xFF0044CC.toInt()
    private const val COLOR_TAX_BLUE = 0xFF005B96.toInt()
    private const val COLOR_MAROON = 0xFFB00000.toInt()
    private const val COLOR_PURPLE = 0xFF4C1D95.toInt()
    private const val COLOR_GREEN = 0xFF007A33.toInt()
    private const val COLOR_BLACK = 0xFF000000.toInt()
    private const val COLOR_HDR_BG = 0xFFE6EEF9.toInt()
    private const val COLOR_ZEBRA_BG = 0xFFF8FAFC.toInt()
    private const val COLOR_SPECIAL_BG = 0xFFFFFBEB.toInt()
    private const val COLOR_SUBTOTAL_BG = 0xFFF1F5FD.toInt()
    private const val COLOR_PAY_BG = 0xFFFEE2E2.toInt()
    private const val COLOR_REFUND_BG = 0xFFE6F9F0.toInt()

    fun writeGa55aPdf(
        bundle: EmployeeProfileBundle,
        out: OutputStream,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_LONG, A4_SHORT, 1).create()
        val page = doc.startPage(pageInfo)
        drawGa55aPage(page.canvas, bundle, config)
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    fun writeTaxNewRegimePdf(
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult,
        out: OutputStream,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_SHORT, A4_LONG, 1).create()
        val page = doc.startPage(pageInfo)
        drawTaxNewRegimePage(page.canvas, bundle, tax, config)
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    fun writeCombinedPdf(
        bundle: EmployeeProfileBundle,
        tax: TaxComputationResult,
        out: OutputStream,
        config: BudgetConfig = BudgetConfig.default(),
        oldTax: OldRegimeComputationResult? = null,
        selectedRegime: SelectedTaxRegime = SelectedTaxRegime.NEW
    ) {
        val doc = PdfDocument()

        val p1Info = PdfDocument.PageInfo.Builder(A4_LONG, A4_SHORT, 1).create()
        val p1 = doc.startPage(p1Info)
        drawGa55aPage(p1.canvas, bundle, config)
        doc.finishPage(p1)

        val p2Info = PdfDocument.PageInfo.Builder(A4_SHORT, A4_LONG, 2).create()
        val p2 = doc.startPage(p2Info)
        if (selectedRegime == SelectedTaxRegime.OLD && oldTax != null) {
            drawTaxOldRegimePage(p2.canvas, bundle, oldTax, config)
        } else {
            drawTaxNewRegimePage(p2.canvas, bundle, tax, config)
        }
        doc.finishPage(p2)

        doc.writeTo(out)
        doc.close()
    }

    fun drawGa55aPage(
        canvas: Canvas,
        bundle: EmployeeProfileBundle,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        canvas.drawColor(Color.WHITE)
        val m = bundle.master
        val h = bundle.headings
        val rows = bundle.rows

        val leftX = 18f
        val rightX = A4_LONG - 18f
        val usableW = rightX - leftX // 806 pt

        // Title (rendered via StaticLayout for crisp English & Hindi matra shaping)
        drawSingleLineFitCenter(canvas, "Office of the ${m.officeName}", leftX, 10f, usableW, 16f, 13.2f, COLOR_MAROON, bold = true)
        drawSingleLineFitCenter(canvas, "Salary and Deduction Detail for FY : ${config.fyLabel}", leftX, 25f, usableW, 13f, 10.2f, COLOR_BLACK, bold = true)

        // Employee Info Header (Rows 5 & 6)
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost
        val yBox1 = 38f
        val yBox2 = 50f
        val rowInfoH = 12f
        drawSingleLineFitRight(canvas, "Name :", leftX, yBox1, 44f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.employeeName, leftX + 48f, yBox1, 200f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "PAN :", leftX + 250f, yBox1, 42f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.pan, leftX + 296f, yBox1, 105f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "TAN :", leftX + 404f, yBox1, 50f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.officeTan, leftX + 458f, yBox1, 110f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "Bank A/c :", leftX + 570f, yBox1, 64f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.bankAccount, leftX + 638f, yBox1, 165f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)

        drawSingleLineFitRight(canvas, "Post :", leftX, yBox2, 44f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, postFull, leftX + 48f, yBox2, 200f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "SI No :", leftX + 250f, yBox2, 42f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.siNumber, leftX + 296f, yBox2, 105f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "GPF No :", leftX + 404f, yBox2, 50f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.gpfNumber, leftX + 458f, yBox2, 110f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)
        drawSingleLineFitRight(canvas, "Mobile No. :", leftX + 570f, yBox2, 64f, rowInfoH, 9.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitLeft(canvas, m.mobileNo, leftX + 638f, yBox2, 165f, rowInfoH, 9.0f, COLOR_BLUE, bold = true)

        // 26 Column widths summing to 806 pt
        val colWidths = floatArrayOf(
            52f, // Month
            36f, // Basic Pay
            35f, // D.A.
            31f, // H.R.A.
            23f, // Spl. Pay
            22f, // CCA
            23f, // Washing Allow.
            24f, // ROP
            22f, // BONUS
            24f, // Other Allowance
            40f, // Gross Salary
            34f, // GPF/GPF 2004
            23f, // GPF LOAN
            31f, // SI
            24f, // SI LOAN + INT
            24f, // RGHS
            29f, // LIC
            24f, // Group Insurance Accidental
            34f, // Income Tax / TDS
            22f, // Hitkari nidhi
            23f, // CM Corona Relief
            22f, // Cooperative
            24f, // Other Deduction
            38f, // Total Deduction
            40f, // Net Payment
            62f  // Bill No. - Date / TV No. - Date
        )

        val headers = listOf(
            "Month",
            "Basic Pay",
            "D.A.",
            "H.R.A.",
            "Spl. Pay",
            "CCA",
            "Washing Allow.",
            "ROP (If any, put\nthe value in minus)",
            "BONUS",
            h.otherAllowanceTitle,
            "Gross Salary",
            "GPF/GPF 2004",
            "GPF LOAN",
            "SI",
            "SI LOAN + INT",
            "RGHS",
            "LIC",
            "Group Insurance\nAccidental",
            "Income Tax / TDS",
            "Hitkari nidhi",
            "CM Corona Relief",
            "Cooperative",
            h.otherDeductionTitle,
            "Total\nDeduction",
            "Net Payment",
            "Bill No. - Date\n/\nTV No. - Date"
        )

        val tableTop = 64f
        val hdrH = 84f
        val monthlyRowH = 14.5f
        val specialRowH = 17.5f
        val totalRowH = 48f

        val thinBorder = Paint().apply {
            color = 0xFF334155.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
        }
        val thickBorder = Paint().apply {
            color = COLOR_BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val bgPaint = Paint().apply {
            color = COLOR_HDR_BG
            style = Paint.Style.FILL
        }
        val zebraPaint = Paint().apply {
            color = COLOR_ZEBRA_BG
            style = Paint.Style.FILL
        }
        val specialBgPaint = Paint().apply {
            color = COLOR_SPECIAL_BG
            style = Paint.Style.FILL
        }

        // Header Row
        canvas.drawRect(leftX, tableTop, leftX + colWidths.sum(), tableTop + hdrH, bgPaint)
        var curX = leftX
        headers.forEachIndexed { idx, title ->
            val w = colWidths[idx]
            canvas.drawRect(curX, tableTop, curX + w, tableTop + hdrH, thinBorder)
            val color = when {
                idx == 9 || idx == 22 -> COLOR_BLUE
                idx == 10 || idx == 24 -> COLOR_MAROON
                else -> COLOR_BLACK
            }
            if (idx == 0 || idx == 25) {
                drawMultilineCenter(canvas, title, curX, tableTop, w, hdrH, 8.0f, color, bold = true)
            } else {
                drawVerticalCenter(canvas, title, curX, tableTop, w, hdrH, 7.9f, color, bold = true)
            }
            curX += w
        }

        // Data Rows (12 monthly + 8 special)
        var curY = tableTop + hdrH
        val fmt = IndianFormat::format
        rows.forEachIndexed { rIdx, r ->
            val rowH = if (r.isSpecialRow) specialRowH else monthlyRowH
            if (r.isSpecialRow) {
                canvas.drawRect(leftX, curY, leftX + colWidths.sum(), curY + rowH, specialBgPaint)
            } else if (rIdx % 2 == 1) {
                canvas.drawRect(leftX, curY, leftX + colWidths.sum(), curY + rowH, zebraPaint)
            }
            val label = when (r.rowIndex) {
                15 -> h.bonusTitle
                16 -> h.surrenderArrearTitle
                17 -> h.salaryArrearTitle
                18 -> h.other1Title
                19 -> h.other2Title
                else -> r.label
            }
            val fmtNonZero: (Long) -> String = { v -> if (v == 0L) "" else fmt(v) }
            val isRowActive = r.grossSalary != 0L || r.totalDeduction != 0L
            val fmtSummary: (Long) -> String = { v ->
                when {
                    !isRowActive -> ""
                    v == 0L -> "-"
                    else -> fmt(v)
                }
            }
            val values = listOf(
                label,
                fmtNonZero(r.basicPay),
                fmtNonZero(r.da),
                fmtNonZero(r.hra),
                fmtNonZero(r.splPay),
                fmtNonZero(r.cca),
                fmtNonZero(r.washingAllow),
                fmtNonZero(r.rop),
                fmtNonZero(r.bonus),
                fmtNonZero(r.otherAllowance),
                fmtSummary(r.grossSalary),
                fmtNonZero(r.gpf),
                fmtNonZero(r.gpfLoan),
                fmtNonZero(r.si),
                fmtNonZero(r.siLoanInt),
                fmtNonZero(r.rghs),
                fmtNonZero(r.lic),
                fmtNonZero(r.groupInsurance),
                fmtNonZero(r.incomeTaxTds),
                fmtNonZero(r.hitkariNidhi),
                fmtNonZero(r.cmCoronaRelief),
                fmtNonZero(r.cooperative),
                fmtNonZero(r.otherDeduction),
                fmtSummary(r.totalDeduction),
                fmtSummary(r.netPayment),
                r.billInfo
            )

            curX = leftX
            values.forEachIndexed { idx, txt ->
                val w = colWidths[idx]
                canvas.drawRect(curX, curY, curX + w, curY + rowH, thinBorder)
                val color = when (idx) {
                    0 -> COLOR_BLACK
                    1, 18, 23 -> COLOR_BLUE
                    10, 24 -> COLOR_MAROON
                    else -> COLOR_NAVY
                }
                val bold = idx in listOf(0, 1, 10, 18, 23, 24)
                if (idx == 0 || idx == 25) {
                    val fSz = if (idx == 0 && r.isSpecialRow) 7.0f else 7.6f
                    drawMultilineCenter(canvas, txt, curX, curY, w, rowH, fSz, color, bold)
                } else {
                    drawSingleLineFitCenter(canvas, txt, curX, curY, w, rowH, 8.2f, color, bold)
                }
                curX += w
            }
            curY += rowH
        }

        // TOTAL Row (Row 28) - vertical rotated totals matching reference PDF
        val fmtTotalCell: (Long) -> String = { v -> if (v == 0L) "" else fmt(v) }
        val fmtTotalSummary: (Long) -> String = { v -> if (v == 0L) "-" else fmt(v) }
        val totalValues = listOf(
            "TOTAL",
            fmtTotalCell(rows.sumOf { it.basicPay }),
            fmtTotalCell(rows.sumOf { it.da }),
            fmtTotalCell(rows.sumOf { it.hra }),
            fmtTotalCell(rows.sumOf { it.splPay }),
            fmtTotalCell(rows.sumOf { it.cca }),
            fmtTotalCell(rows.sumOf { it.washingAllow }),
            fmtTotalCell(rows.sumOf { it.rop }),
            fmtTotalCell(rows.sumOf { it.bonus }),
            fmtTotalCell(rows.sumOf { it.otherAllowance }),
            fmtTotalSummary(rows.sumOf { it.grossSalary }),
            fmtTotalCell(rows.sumOf { it.gpf }),
            fmtTotalCell(rows.sumOf { it.gpfLoan }),
            fmtTotalCell(rows.sumOf { it.si }),
            fmtTotalCell(rows.sumOf { it.siLoanInt }),
            fmtTotalCell(rows.sumOf { it.rghs }),
            fmtTotalCell(rows.sumOf { it.lic }),
            fmtTotalCell(rows.sumOf { it.groupInsurance }),
            fmtTotalCell(rows.sumOf { it.incomeTaxTds }),
            fmtTotalCell(rows.sumOf { it.hitkariNidhi }),
            fmtTotalCell(rows.sumOf { it.cmCoronaRelief }),
            fmtTotalCell(rows.sumOf { it.cooperative }),
            fmtTotalCell(rows.sumOf { it.otherDeduction }),
            fmtTotalSummary(rows.sumOf { it.totalDeduction }),
            fmtTotalSummary(rows.sumOf { it.netPayment }),
            ""
        )

        canvas.drawRect(leftX, curY, leftX + colWidths.sum(), curY + totalRowH, bgPaint)
        curX = leftX
        totalValues.forEachIndexed { idx, txt ->
            val w = colWidths[idx]
            canvas.drawRect(curX, curY, curX + w, curY + totalRowH, thinBorder)
            val color = when (idx) {
                0, 10, 24 -> COLOR_MAROON
                1, 23 -> COLOR_BLUE
                else -> COLOR_NAVY
            }
            if (txt.isNotEmpty()) {
                drawVerticalCenter(canvas, txt, curX, curY, w, totalRowH, 8.4f, color, bold = true)
            }
            curX += w
        }

        // Outer & Header/Total Thick Borders
        val tableRight = leftX + colWidths.sum()
        val tableBottom = curY + totalRowH
        canvas.drawRect(leftX, tableTop, tableRight, tableBottom, thickBorder)
        canvas.drawLine(leftX, tableTop + hdrH, tableRight, tableTop + hdrH, thickBorder)
        canvas.drawLine(leftX, curY, tableRight, curY, thickBorder)

        // Footer Signatures (extra space above for pen signature / DDO stamp)
        val sigY = tableBottom + 34f
        drawSingleLineFitCenter(canvas, "Signature of Employee", leftX + 25f, sigY, 220f, 12f, 9.5f, COLOR_LINK_BLUE, bold = true)
        drawSingleLineFitCenter(canvas, "(${m.employeeName})", leftX + 25f, sigY + 12f, 220f, 12f, 8.8f, COLOR_BLACK, bold = true)

        drawSingleLineFitCenter(canvas, "Signature of DDO", tableRight - 245f, sigY, 220f, 12f, 9.5f, COLOR_LINK_BLUE, bold = true)
        drawSingleLineFitCenter(canvas, "(${m.ddoName})", tableRight - 245f, sigY + 12f, 220f, 12f, 8.8f, COLOR_BLACK, bold = true)
    }

    fun drawTaxNewRegimePage(
        canvas: Canvas,
        bundle: EmployeeProfileBundle,
        t: TaxComputationResult,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        canvas.drawColor(Color.WHITE)
        val m = bundle.master
        val fmt = IndianFormat::format
        val slabDescs = config.slabDescriptions(fmt)

        val leftX = 20f
        val totalW = A4_SHORT - 40f // 555 pt

        drawSingleLineFitCenter(canvas, "Office of the ${m.officeName}", leftX, 11f, totalW, 15f, 12.2f, COLOR_MAROON, bold = true)
        drawSingleLineFitCenter(canvas, "आयकर गणना प्रपत्र वित्तीय वर्ष : ${config.fyLabel}", leftX, 27f, totalW, 18f, 14.5f, COLOR_PURPLE, bold = true)
        drawSingleLineFitCenter(canvas, "New Tax Regime", leftX, 44f, totalW, 13f, 11.2f, COLOR_GREEN, bold = true)

        val colSnW = 26f
        val colDescW = 371f
        val colMidW = 76f
        val colAmtW = 82f // 26 + 371 + 76 + 82 = 555 pt

        val thinBorder = Paint().apply {
            color = 0xFF334155.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
        }
        val thickBorder = Paint().apply {
            color = COLOR_BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val bgPaint = Paint().apply {
            color = COLOR_HDR_BG
            style = Paint.Style.FILL
        }
        val subtotalBg = Paint().apply {
            color = COLOR_SUBTOTAL_BG
            style = Paint.Style.FILL
        }
        val zebraBg = Paint().apply {
            color = COLOR_ZEBRA_BG
            style = Paint.Style.FILL
        }
        val payBg = Paint().apply {
            color = COLOR_PAY_BG
            style = Paint.Style.FILL
        }

        var y = 59f
        // Row 1: Employee Header (SN + 6 fields across 555 pt)
        val r1H = 21f
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost
        val r1Widths = floatArrayOf(colSnW, 74f, 152f, 30f, 134f, 35f, 104f) // sum = 555f
        val r1Texts = listOf("1", "नाम कर्मचारी :", m.employeeName, "पद :", postFull, "PAN :", m.pan)
        val r1Colors = listOf(COLOR_BLACK, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_LINK_BLUE)
        canvas.drawRect(leftX, y, leftX + totalW, y + r1H, bgPaint)
        var rx = leftX
        r1Widths.forEachIndexed { idx, w ->
            canvas.drawRect(rx, y, rx + w, y + r1H, thinBorder)
            val bold = true
            val alignLeft = idx == 2 || idx == 4 || idx == 1
            if (alignLeft) {
                drawSingleLineFitLeft(canvas, r1Texts[idx], rx + 4f, y, w - 8f, r1H, 9.2f, r1Colors[idx], bold)
            } else {
                drawSingleLineFitCenter(canvas, r1Texts[idx], rx, y, w, r1H, 9.2f, r1Colors[idx], bold)
            }
            rx += w
        }
        y += r1H

        data class TaxPdfRow(
            val sn: String,
            val desc: String,
            val midText: String = "",
            val amtText: String = "",
            val descColor: Int = COLOR_NAVY,
            val descBold: Boolean = false,
            val descRight: Boolean = false,
            val amtColor: Int = COLOR_NAVY,
            val amtBold: Boolean = true,
            val midColor: Int = COLOR_NAVY,
            val spanMidAndDesc: Boolean = true,
            val spanAllDescCols: Boolean = false
        )

        val rowsSpec = listOf(
            TaxPdfRow("2", "आय : वित्तीय वर्ष :- ${config.fyLabel} में प्राप्त कुल वेतन (कर योग्य सुविधाओं के मूल्य सहित)", amtText = fmt(t.row2GrossSalary), amtColor = COLOR_BLUE),
            TaxPdfRow("3", "घटायें- धारा 10(14) के अन्तर्गत अन्य भत्ते जो कर मुक्त है।", amtText = fmt(t.row3ExemptSec10_14)),
            TaxPdfRow("4", "शेष (2-3)", amtText = fmt(t.row4Balance), descColor = COLOR_BLUE, descBold = true, descRight = true, amtColor = COLOR_BLUE),

            TaxPdfRow("5", "स्टैण्डर्ड डिडक्शन (Standard Deduction) ${fmt(config.stdDeductionDefault)} (अधिकतम) धारा 16 (ia)", midText = fmt(t.row5StdDeduction), spanMidAndDesc = false),
            TaxPdfRow("6", "एनपीएस योजना में नियोक्ता द्वारा पेंशन अंशदान की राशि धारा 80CCD(2) upto ${config.npsMaxPercent}%", midText = fmt(t.row6NpsEmployer), spanMidAndDesc = false),
            TaxPdfRow("7", "पारिवारिक पेंशन पर मानक कटौती धारा 57 अधिकतम ${fmt(config.familyPensionMaxLimit)} रूपये", midText = fmt(t.row7FamilyPensionDed), spanMidAndDesc = false),
            TaxPdfRow("8", "नई कर व्यवस्था के तहत कोई अन्य कटौती", midText = fmt(t.row8OtherDeduction), spanMidAndDesc = false),
            TaxPdfRow("9", "कुल कटौती ( 5 + 6 + 7 + 8)", amtText = fmt(t.row9TotalDeduction), descColor = COLOR_BLUE, descBold = true, descRight = true),
            TaxPdfRow("10", "शेष (4-9)", amtText = fmt(t.row10Balance), descColor = COLOR_BLUE, descBold = true, descRight = true, amtColor = COLOR_BLUE),

            TaxPdfRow("11", "गृह सम्पति से आय", midText = fmt(t.row11HousePropertyIncome), spanMidAndDesc = false),
            TaxPdfRow("12", "अन्य आय (बचत खाते पर ब्याज/एफ.डी/आवर्ती जमा/एमआईएस/अन्य)", midText = fmt(t.row12OtherIncome), spanMidAndDesc = false),
            TaxPdfRow("13", "योग (11+12)", amtText = fmt(t.row13TotalOtherIncome), descColor = COLOR_BLUE, descBold = true, descRight = true),
            TaxPdfRow("14", "कर योग्य आय (10 + 13)", amtText = fmt(t.row14TaxableIncome), descColor = COLOR_MAROON, descBold = true, descRight = true, amtColor = COLOR_MAROON),
            TaxPdfRow("15", "कुल आय की राशि को सम्पूर्ण करना ( दस के गुणक में ) धारा 288A", amtText = fmt(t.row15RoundedIncome288A), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_MAROON),
            TaxPdfRow("16", "आयकर की गणना उपरोक्त कॉलम 15 के आधार पर", descBold = true),
            TaxPdfRow("17", "नई कर व्यवस्था की स्लैब (For Individuals & HUFs)", midText = "दर", descColor = COLOR_BLUE, descBold = true, midColor = COLOR_BLACK, spanMidAndDesc = false),
            TaxPdfRow("18", slabDescs[0].first, midText = slabDescs[0].second, amtText = fmt(t.slab0To4L), spanMidAndDesc = false),
            TaxPdfRow("19", slabDescs[1].first, midText = slabDescs[1].second, amtText = fmt(t.slab4LTo8L), spanMidAndDesc = false),
            TaxPdfRow("20", slabDescs[2].first, midText = slabDescs[2].second, amtText = fmt(t.slab8LTo12L), spanMidAndDesc = false),
            TaxPdfRow("21", slabDescs[3].first, midText = slabDescs[3].second, amtText = fmt(t.slab12LTo16L), spanMidAndDesc = false),
            TaxPdfRow("22", slabDescs[4].first, midText = slabDescs[4].second, amtText = fmt(t.slab16LTo20L), spanMidAndDesc = false),
            TaxPdfRow("23", slabDescs[5].first, midText = slabDescs[5].second, amtText = fmt(t.slab20LTo24L), spanMidAndDesc = false),
            TaxPdfRow("24", slabDescs[6].first, midText = slabDescs[6].second, amtText = fmt(t.slabAbove24L), spanMidAndDesc = false),
            TaxPdfRow("25", "योग आयकर", amtText = fmt(t.row25TotalIncomeTax), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_MAROON),
            TaxPdfRow("26", "छूट धारा 87(A) / Marginal Relief U/S 115 BAC (1A)", amtText = fmt(t.row26Rebate87AOrMarginalRelief), amtColor = COLOR_BLACK),
            TaxPdfRow("27", "शेष आयकर (25-26)", amtText = fmt(t.row27BalanceTax), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_MAROON),
            TaxPdfRow("28", "आयकर पर उपकर (शिक्षा उपकर 2% एवं उच्च शिक्षा के लिए अधिभार 2%) कुल ${config.cessPercent}%", amtText = fmt(t.row28Cess4Percent), amtColor = COLOR_BLACK),
            TaxPdfRow("29", "कुल आयकर (27 + 28)", amtText = fmt(t.row29TotalTaxWithCess), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_MAROON),
            TaxPdfRow("30", "घटाइये :- धारा 89 के तहत राहत", amtText = fmt(t.row30ReliefSec89), amtColor = COLOR_BLACK),
            TaxPdfRow("31", "कुल आयकर देयता (Total Income Tax Liability)", amtText = fmt(t.row31TotalTaxLiability), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_MAROON),
            TaxPdfRow("32", "वेतन बिल से आयकर कटौती का विवरण", descColor = COLOR_BLUE, descBold = true, spanAllDescCols = true),
            TaxPdfRow("33", "नवम्बर ${config.startYear} तक आयकर कटौती", midText = fmt(t.row33TdsUptoNov), spanMidAndDesc = false),
            TaxPdfRow("34", "दिसम्बर ${config.startYear} में आयकर कटौती", midText = fmt(t.row34TdsDec), spanMidAndDesc = false),
            TaxPdfRow("35", "जनवरी ${config.endYear} में आयकर कटौती", midText = fmt(t.row35TdsJan), spanMidAndDesc = false),
            TaxPdfRow("36", "फरवरी ${config.endYear} में आयकर कटौती", midText = fmt(t.row36TdsFeb), spanMidAndDesc = false),
            TaxPdfRow("37", "अन्य बिलों से आयकर कटौती ( बोनस, एरियर, सरेण्डर आदि से)", midText = fmt(t.row37TdsOtherBills), spanMidAndDesc = false),
            TaxPdfRow("38", "वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर आदि)", midText = fmt(t.row38TdsOtherThanSalary), spanMidAndDesc = false),
            TaxPdfRow("39", "कुल आयकर जमा (Total of 33 to 38)", amtText = fmt(t.row39TotalTaxDeposited), descColor = COLOR_MAROON, descBold = true, amtColor = COLOR_TAX_BLUE)
        )

        val rowH = 16.5f
        val xDesc = leftX + colSnW
        val xMid = xDesc + colDescW
        val xAmt = xMid + colMidW
        val headerRows = setOf("17", "32")
        val milestoneRows = setOf("4", "9", "10", "13", "14", "15", "25", "27", "29", "31", "39")

        // Track merged blank right cells for rows 5..8, 11..12, 33..38
        var idx = 0
        while (idx < rowsSpec.size) {
            val r = rowsSpec[idx]
            when {
                r.sn in headerRows -> canvas.drawRect(leftX, y, leftX + totalW, y + rowH, bgPaint)
                r.sn in milestoneRows -> canvas.drawRect(leftX, y, leftX + totalW, y + rowH, subtotalBg)
                idx % 2 == 1 -> canvas.drawRect(leftX, y, xAmt, y + rowH, zebraBg)
            }

            canvas.drawRect(leftX, y, leftX + colSnW, y + rowH, thinBorder)
            drawSingleLineFitCenter(canvas, r.sn, leftX, y, colSnW, rowH, 8.6f, COLOR_BLACK, bold = true)

            if (r.spanAllDescCols) {
                canvas.drawRect(xDesc, y, leftX + totalW, y + rowH, thinBorder)
                drawSingleLineFitLeft(canvas, r.desc, xDesc + 5f, y, colDescW + colMidW + colAmtW - 10f, rowH, 9.1f, r.descColor, r.descBold)
            } else if (r.spanMidAndDesc) {
                val descTotalW = colDescW + colMidW
                canvas.drawRect(xDesc, y, xAmt, y + rowH, thinBorder)
                if (r.descRight) {
                    drawSingleLineFitRight(canvas, r.desc, xDesc + 5f, y, descTotalW - 10f, rowH, 9.0f, r.descColor, r.descBold)
                } else {
                    drawSingleLineFitLeft(canvas, r.desc, xDesc + 5f, y, descTotalW - 10f, rowH, 9.0f, r.descColor, r.descBold)
                }
                canvas.drawRect(xAmt, y, leftX + totalW, y + rowH, thinBorder)
                drawSingleLineFitRight(canvas, r.amtText, xAmt + 4f, y, colAmtW - 10f, rowH, 9.2f, r.amtColor, r.amtBold)
            } else {
                canvas.drawRect(xDesc, y, xMid, y + rowH, thinBorder)
                drawSingleLineFitLeft(canvas, r.desc, xDesc + 5f, y, colDescW - 10f, rowH, 8.9f, r.descColor, r.descBold)
                canvas.drawRect(xMid, y, xAmt, y + rowH, thinBorder)
                val midIsNumeric = r.midText.any { it.isDigit() } && !r.midText.contains("%")
                if (midIsNumeric) {
                    drawSingleLineFitRight(canvas, r.midText, xMid + 4f, y, colMidW - 10f, rowH, 9.0f, r.midColor, bold = true)
                } else {
                    drawSingleLineFitCenter(canvas, r.midText, xMid, y, colMidW, rowH, 9.0f, r.midColor, bold = true)
                }

                // Draw amount cell or merged vertical blank cell for groups (5-8, 11-12, 33-38)
                when (r.sn) {
                    "5" -> canvas.drawRect(xAmt, y, leftX + totalW, y + rowH * 4f, thinBorder)
                    "6", "7", "8" -> Unit
                    "11" -> canvas.drawRect(xAmt, y, leftX + totalW, y + rowH * 2f, thinBorder)
                    "12" -> Unit
                    "33" -> canvas.drawRect(xAmt, y, leftX + totalW, y + rowH * 6f, thinBorder)
                    "34", "35", "36", "37", "38" -> Unit
                    else -> {
                        canvas.drawRect(xAmt, y, leftX + totalW, y + rowH, thinBorder)
                        drawSingleLineFitRight(canvas, r.amtText, xAmt + 4f, y, colAmtW - 10f, rowH, 9.2f, r.amtColor, r.amtBold)
                    }
                }
            }
            y += rowH
            idx++
        }

        // Final Payable / Refundable Row (Red if Payable > 0, Green if Refundable/Nil <= 0)
        val payH = 22f
        val isPayable = t.payableOrRefundable > 0L
        val finalRowBg = Paint().apply {
            color = if (isPayable) COLOR_PAY_BG else COLOR_REFUND_BG
            style = Paint.Style.FILL
        }
        val finalTextColor = if (isPayable) COLOR_MAROON else COLOR_GREEN
        canvas.drawRect(leftX, y, leftX + totalW, y + payH, finalRowBg)
        canvas.drawRect(leftX, y, xAmt, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, t.payableLabel, leftX + 6f, y, (xAmt - leftX) - 12f, payH, 10.2f, finalTextColor, bold = true)
        canvas.drawRect(xAmt, y, leftX + totalW, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, fmt(t.payableOrRefundable), xAmt + 4f, y, colAmtW - 10f, payH, 10.5f, finalTextColor, bold = true)
        y += payH

        // Outer border for clean sharp print framing
        canvas.drawRect(leftX, 59f, leftX + totalW, y, thickBorder)

        // Signatures (extra 42pt space above for pen signature / DDO stamp)
        val sigY = y + 34f
        drawSingleLineFitCenter(canvas, "Signature of Employee", leftX, sigY, totalW * 0.5f, 12f, 9.8f, COLOR_LINK_BLUE, bold = true)
        drawSingleLineFitCenter(canvas, "(${m.employeeName})", leftX, sigY + 12f, totalW * 0.5f, 12f, 8.8f, COLOR_BLACK, bold = true)

        drawSingleLineFitCenter(canvas, "Signature of DDO", leftX + totalW * 0.5f, sigY, totalW * 0.5f, 12f, 9.8f, COLOR_LINK_BLUE, bold = true)
        drawSingleLineFitCenter(canvas, "(${m.ddoName})", leftX + totalW * 0.5f, sigY + 12f, totalW * 0.5f, 12f, 8.8f, COLOR_BLACK, bold = true)

        // Disclaimer box
        val discTop = sigY + 28f
        val discH = 31f
        canvas.drawRect(leftX, discTop, leftX + totalW, discTop + discH, bgPaint)
        canvas.drawRect(leftX, discTop, leftX + totalW, discTop + discH, thinBorder)
        drawMultilineCenter(
            canvas,
            "यह गणना पत्रक राजस्थान के शिक्षकों की उपयोगिता के लिए तैयार किया गया है। संकलन एवं गणना में पूर्ण सावधानी रखी गई है। फिर भी त्रुटि / किसी भी प्रकार की विभिन्नता की स्थिति में आयकर विभाग के नियम ही मान्य हैं।",
            leftX + 6f,
            discTop,
            totalW - 12f,
            discH,
            8.0f,
            COLOR_BLACK,
            bold = true
        )
    }

    fun drawTaxOldRegimePage(
        canvas: Canvas,
        bundle: EmployeeProfileBundle,
        o: OldRegimeComputationResult,
        config: BudgetConfig = BudgetConfig.default()
    ) {
        canvas.drawColor(Color.WHITE)
        val m = bundle.master
        val fmt = IndianFormat::format

        val leftX = 24f
        val totalW = A4_SHORT - 48f // 547 pt (24pt clean margin on both sides)
        val snW = 20f
        val rsW = 19f
        val amtW = 69f
        val mainX = leftX + snW
        val rsX = leftX + totalW - rsW - amtW
        val amtX = leftX + totalW - amtW
        val mainW = rsX - mainX // 439 pt

        val ayStart = config.endYear
        val ayEndStr = ((ayStart + 1) % 100).toString().padStart(2, '0')
        drawSingleLineFitCenter(canvas, "Office of the ${m.officeName}", leftX, 10f, totalW, 13f, 11.0f, COLOR_BLACK, bold = true)
        drawSingleLineFitCenter(
            canvas,
            "आयकर गणना प्रपत्र वर्ष - ${config.fyLabel}   ( कर निर्धारण वर्ष - $ayStart-$ayEndStr )",
            leftX,
            23f,
            totalW - 92f,
            13f,
            10.2f,
            COLOR_BLACK,
            bold = true
        )
        drawSingleLineFitRight(canvas, "Old Tax Regime", leftX + totalW - 92f, 23f, 90f, 13f, 10.2f, COLOR_MAROON, bold = true)

        val thinBorder = Paint().apply { color = COLOR_BLACK; style = Paint.Style.STROKE; strokeWidth = 0.6f }
        val thickBorder = Paint().apply { color = COLOR_BLACK; style = Paint.Style.STROKE; strokeWidth = 1.25f }
        val subtotalBg = Paint().apply { color = 0xFFF4F6FA.toInt(); style = Paint.Style.FILL }

        val tableTop = 38f
        var y = tableTop

        // Row 1: Employee / Post / PAN (Excel COMPUTATION Row 3)
        val r1H = 15f
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost
        val r1Widths = floatArrayOf(snW, 65f, 138f, 26f, 118f, 30f, totalW - snW - 65f - 138f - 26f - 118f - 30f)
        val r1Texts = listOf("1", "नाम कर्मचारी :-", m.employeeName, "पद :-", postFull, "PAN :", m.pan)
        val r1Colors = listOf(COLOR_BLACK, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_LINK_BLUE)
        var rx = leftX
        r1Widths.forEachIndexed { idx, w ->
            canvas.drawRect(rx, y, rx + w, y + r1H, thinBorder)
            if (idx == 1 || idx == 2 || idx == 4) {
                drawSingleLineFitLeft(canvas, r1Texts[idx], rx + 3f, y, w - 6f, r1H, 8.2f, r1Colors[idx], true)
            } else {
                drawSingleLineFitCenter(canvas, r1Texts[idx], rx, y, w, r1H, 8.2f, r1Colors[idx], true)
            }
            rx += w
        }
        y += r1H

        fun drawStdRow(
            sn: String,
            desc: String,
            amt: Long,
            h: Float = 11f,
            alignRightDesc: Boolean = false,
            shade: Boolean = false,
            boldDesc: Boolean = false,
            amtColor: Int = COLOR_BLACK
        ) {
            if (shade) canvas.drawRect(leftX, y, leftX + totalW, y + h, subtotalBg)
            canvas.drawRect(leftX, y, mainX, y + h, thinBorder)
            if (sn.isNotEmpty()) drawSingleLineFitCenter(canvas, sn, leftX, y, snW, h, 7.5f, COLOR_BLACK, true)
            canvas.drawRect(mainX, y, rsX, y + h, thinBorder)
            if (alignRightDesc) {
                drawSingleLineFitRight(canvas, desc, mainX + 3f, y, mainW - 8f, h, 7.7f, COLOR_BLACK, boldDesc)
            } else {
                drawSingleLineFitLeft(canvas, desc, mainX + 4f, y, mainW - 8f, h, 7.7f, COLOR_BLACK, boldDesc)
            }
            canvas.drawRect(rsX, y, amtX, y + h, thinBorder)
            drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, h, 7.4f, COLOR_BLACK, false)
            canvas.drawRect(amtX, y, leftX + totalW, y + h, thinBorder)
            drawSingleLineFitRight(canvas, fmt(amt), amtX + 2f, y, amtW - 5f, h, 8.0f, amtColor, true)
            y += h
        }

        // Rows 2, 3, 4
        drawStdRow("2", "आय : वर्ष ${config.fyLabel} में प्राप्त कुल आय ( कर योग्य मूल्यों सहित )", o.grossSalary)
        drawStdRow("3", "गृह किराया धारा 10(13-A) ₹${fmt(o.hraExemptionSec10_13A)} व धारा 10(14) ₹${fmt(o.otherExemptSec10_14)} कर मुक्त भत्ते", o.totalExemptionsSec10)
        drawStdRow("4", "शेष ( 2 - 3 )", o.balanceSalaryAfterSec10, alignRightDesc = true, shade = true, boldDesc = true)

        // Row 5 (spanning S.N. 5 & Right Total across 4 sub-rows)
        val r5Top = y
        val r5H = 10f
        val r5SubValW = 64f
        val r5SubLabelW = mainW - r5SubValW
        val r5Items = listOf(
            "(i) मनोरंजन भत्ता धारा 16 (ii) के अंतर्गत ( अधिकतम सीमा रु. 5,000 )" to o.entertainmentAllow16ii,
            "(ii) व्यवसाय कर धारा 16 (iii) के अंतर्गत ( अधिकतम सीमा रु. 2,500 )" to o.professionalTax16iii,
            "(iii) पारिवारिक पेंशन मानक कटौती धारा 57 के अंतर्गत ( अधिकतम सीमा रु. 15,000 )" to o.familyPensionDedOld,
            "(iv) स्टैण्डर्ड डिडेक्शन (Standard Deduction) 50,000 (अधिकतम)" to o.stdDeductionSec16
        )
        r5Items.forEachIndexed { idx, (lbl, v) ->
            canvas.drawRect(mainX, y, mainX + r5SubLabelW, y + r5H, thinBorder)
            drawSingleLineFitLeft(canvas, lbl, mainX + 4f, y, r5SubLabelW - 8f, r5H, 7.2f, COLOR_BLACK, idx == 3)
            canvas.drawRect(mainX + r5SubLabelW, y, rsX, y + r5H, thinBorder)
            drawSingleLineFitCenter(canvas, fmt(v), mainX + r5SubLabelW, y, r5SubValW, r5H, 7.5f, COLOR_BLACK, v > 0L)
            if (idx < 3) {
                canvas.drawRect(rsX, y, leftX + totalW, y + r5H, thinBorder)
            } else {
                canvas.drawRect(rsX, y, amtX, y + r5H, thinBorder)
                drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r5H, 7.4f, COLOR_BLACK, false)
                canvas.drawRect(amtX, y, leftX + totalW, y + r5H, thinBorder)
                drawSingleLineFitRight(canvas, fmt(o.totalSec16And57Deductions), amtX + 2f, y, amtW - 5f, r5H, 7.9f, COLOR_BLACK, true)
            }
            y += r5H
        }
        canvas.drawRect(leftX, r5Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "5", leftX, r5Top, snW, y - r5Top, 7.5f, COLOR_BLACK, true)

        // Row 6
        drawStdRow("6", "शेष ( 4 - 5 )", o.netSalaryIncome, alignRightDesc = true, shade = true, boldDesc = true)

        // Row 7 (House Property matching Excel Rows 12-15)
        val r7Top = y
        val r7_1H = 10.5f
        val r7Split1 = mainX + 244f
        val r7Split2 = mainX + 349f
        canvas.drawRect(mainX, y, r7Split1, y + r7_1H, thinBorder)
        drawSingleLineFitLeft(canvas, "गृह सम्पति से आय : (1) स्वयं के उपभोग में शून्य :-", mainX + 4f, y, 238f, r7_1H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(r7Split1, y, r7Split2, y + r7_1H, thinBorder)
        drawSingleLineFitCenter(canvas, "(2) प्राप्त किराया रु.", r7Split1, y, 105f, r7_1H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(r7Split2, y, rsX, y + r7_1H, thinBorder)
        drawSingleLineFitCenter(canvas, fmt(o.receivedHouseRent), r7Split2, y, rsX - r7Split2, r7_1H, 7.6f, COLOR_BLACK, true)
        y += r7_1H

        val r7_2Top = y
        val r7_2H = 9.5f
        val r7_3H = 10f
        val hpLblW = 62f
        val hpColsW = floatArrayOf(94f, 96f, 93f, mainW - hpLblW - 94f - 96f - 93f) // 94f
        val hpHdrs = listOf("किराये का 30%", "गृह ऋण पर ब्याज", "गृह कर", "योग 7 (ब)")
        val hpVals = listOf(fmt(o.rentThirtyPercentDed), fmt(o.homeLoan24bClaimed), fmt(o.municipalHouseTax), fmt(o.totalHousePropDeduction))
        var hx = mainX + hpLblW
        hpColsW.forEachIndexed { idx, w ->
            canvas.drawRect(hx, y, hx + w, y + r7_2H, thinBorder)
            drawSingleLineFitCenter(canvas, hpHdrs[idx], hx, y, w, r7_2H, 6.9f, COLOR_BLACK, false)
            hx += w
        }
        y += r7_2H
        hx = mainX + hpLblW
        hpColsW.forEachIndexed { idx, w ->
            canvas.drawRect(hx, y, hx + w, y + r7_3H, thinBorder)
            drawSingleLineFitCenter(canvas, hpVals[idx], hx, y, w, r7_3H, 7.5f, COLOR_BLACK, true)
            hx += w
        }
        y += r7_3H
        canvas.drawRect(mainX, r7_2Top, mainX + hpLblW, y, thinBorder)
        drawSingleLineFitCenter(canvas, "(ब) घटाइये", mainX, r7_2Top, hpLblW, y - r7_2Top, 7.1f, COLOR_BLACK, false)
        // Merged right box for 7.1..7.3
        canvas.drawRect(rsX, r7Top, leftX + totalW, y, thinBorder)

        val r7_4H = 10.5f
        canvas.drawRect(mainX, y, rsX, y + r7_4H, thinBorder)
        drawSingleLineFitRight(canvas, "शेष -/+ ( 7(अ) एवं योग 7(ब) का ) :-", mainX + 3f, y, mainW - 8f, r7_4H, 7.4f, COLOR_BLACK, false)
        canvas.drawRect(rsX, y, amtX, y + r7_4H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r7_4H, 7.4f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + r7_4H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.housePropertyNetIncome), amtX + 2f, y, amtW - 5f, r7_4H, 7.8f, COLOR_BLACK, true)
        y += r7_4H
        canvas.drawRect(leftX, r7Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "7", leftX, r7Top, snW, y - r7Top, 7.5f, COLOR_BLACK, true)

        // Row 8 & 9: Other Income inline boxes (Excel Rows 16-17)
        val r89H = 11f
        val r8Cols = floatArrayOf(82f, 48f, 76f, 52f, mainW - 82f - 48f - 76f - 52f)
        val r8Texts = listOf("बचत खाते पर ब्याज :", fmt(o.savingBankInterest), "अन्य स्रोत से आय :", fmt(o.otherIncome), "कुल शेष -/+ ( 6 एवं 7 ) :-")
        canvas.drawRect(leftX, y, mainX, y + r89H, thinBorder)
        drawSingleLineFitCenter(canvas, "8", leftX, y, snW, r89H, 7.5f, COLOR_BLACK, true)
        rx = mainX
        r8Cols.forEachIndexed { idx, w ->
            canvas.drawRect(rx, y, rx + w, y + r89H, thinBorder)
            when (idx) {
                0, 2 -> drawSingleLineFitLeft(canvas, r8Texts[idx], rx + 3f, y, w - 5f, r89H, 7.1f, COLOR_BLACK, false)
                1, 3 -> drawSingleLineFitCenter(canvas, r8Texts[idx], rx, y, w, r89H, 7.5f, COLOR_BLACK, true)
                4 -> drawSingleLineFitRight(canvas, r8Texts[idx], rx + 2f, y, w - 6f, r89H, 7.2f, COLOR_BLACK, false)
            }
            rx += w
        }
        canvas.drawRect(rsX, y, amtX, y + r89H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r89H, 7.4f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + r89H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.netSalaryIncome + o.housePropertyNetIncome), amtX + 2f, y, amtW - 5f, r89H, 7.9f, COLOR_BLACK, true)
        y += r89H

        val r9Cols = floatArrayOf(126f, 48f, 80f, 48f, mainW - 126f - 48f - 80f - 48f)
        val r9Texts = listOf("एफडी व अन्य आय पर प्राप्त ब्याज राशि", fmt(o.fdOtherInterest), "Bonds से प्राप्त ब्याज", fmt(o.bondsInterest), "योग ( 8 + 9 )")
        canvas.drawRect(leftX, y, mainX, y + r89H, thinBorder)
        drawSingleLineFitCenter(canvas, "9", leftX, y, snW, r89H, 7.5f, COLOR_BLACK, true)
        rx = mainX
        r9Cols.forEachIndexed { idx, w ->
            canvas.drawRect(rx, y, rx + w, y + r89H, thinBorder)
            when (idx) {
                0, 2 -> drawSingleLineFitLeft(canvas, r9Texts[idx], rx + 3f, y, w - 5f, r89H, 7.1f, COLOR_BLACK, false)
                1, 3 -> drawSingleLineFitCenter(canvas, r9Texts[idx], rx, y, w, r89H, 7.5f, COLOR_BLACK, true)
                4 -> drawSingleLineFitRight(canvas, r9Texts[idx], rx + 2f, y, w - 6f, r89H, 7.2f, COLOR_BLACK, false)
            }
            rx += w
        }
        canvas.drawRect(rsX, y, amtX, y + r89H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r89H, 7.4f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + r89H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.totalOtherIncomeSection9), amtX + 2f, y, amtW - 5f, r89H, 7.9f, COLOR_BLACK, true)
        y += r89H

        // Row 10: Gross Total Income
        drawStdRow("10", "सकल आय", o.grossTotalIncome, h = 11f, shade = true, boldDesc = true)

        // Row 11: Section 80C/80CCC/80CCD(1) 2-column grid matching Excel COMPUTATION Rows 19-35
        val r11Top = y
        val r11HdrH = 9.5f
        canvas.drawRect(mainX, y, leftX + totalW, y + r11HdrH, thinBorder)
        drawSingleLineFitLeft(canvas, "घटाए कटौतियाँ :- धारा US 80C, 80CCC, 80CCD (1)", mainX + 4f, y, totalW - snW - 8f, r11HdrH, 7.4f, COLOR_BLACK, true)
        y += r11HdrH

        canvas.drawRect(mainX, y, leftX + totalW, y + r11HdrH, thinBorder)
        drawSingleLineFitLeft(canvas, "(A) अधिकतम सीमा 1,50,000/- (धारा 80CCE), धारा 80CCD(2), तथा धारा 80CCD(1B) के अतिरिक्त", mainX + 4f, y, totalW - snW - 8f, r11HdrH, 7.1f, COLOR_BLACK, true)
        y += r11HdrH

        val left80c = listOf(
            "(i)" to ("राज्य बीमा (SI)" to o.ga55aSi),
            "(ii)" to ("L.I.C." to o.ga55aLic),
            "(iii)" to ("राष्ट्रीय बचत पत्र (NSC)" to o.nsc80C),
            "(iv)" to ("लोक भविष्य निधि (PPF)" to o.ppf80C),
            "(v)" to ("राष्ट्रीय बचत पत्र स्कीम (NSS)" to o.nss80C),
            "(vi)" to ("सामान्य प्रावधायी निधि GPF / GPF-2004" to o.ga55aGpf),
            "(vii)" to ("सामूहिक बीमा प्रीमियम (G.Ins.)" to o.ga55aGis),
            "(viii)" to ("यू एल आई पी / वार्षिक प्लान" to o.ulip80C),
            "(ix)" to ("गृह ऋण किस्त (HBA Principal)" to o.hbaPrincipal80C),
            "(x)" to ("जीवन बीमा (Extra LIC)" to o.extraLic80C),
            "(xxi)" to ("उपरोक्त के अलावा अन्य कटौती (Other Ded.)" to o.other80CItem)
        )
        val right80c = listOf(
            "(xi)" to ("पेंशन योजना योगदान ECPF 80CCD(1)" to o.ecpf80Ccd1),
            "(xii)" to ("पेंशन प्लान हेतु योगदान (80CCC)" to o.pension80Ccc),
            "(xiii)" to ("राष्ट्रीय बचत पत्र पर अदत ब्याज" to o.nscInterest80C),
            "(xiv)" to ("ट्यूशन फीस" to o.tuitionFee80C),
            "(xv)" to ("इक्विटी लिंक सेविंग स्कीम (ELSS)" to o.elss80C),
            "(xvi)" to ("स्थगत वार्षिकी (Deferred Annuity)" to o.deferredAnnuity80C),
            "(xvii)" to ("पी.एल.आई. (PLI)" to o.pli80C),
            "(xviii)" to ("म्यूच्यूअल फण्ड व अन्य 80C राशि" to o.mutualFund80C),
            "(xix)" to ("सुकन्या समृद्धि योजना में जमा राशि" to o.sukanya80C),
            "(xx)" to ("अन्य व 5 वर्ष फिक्स डिपोजिट" to o.fd5Yr80C),
            "" to ("योग ( i से xxi )" to o.total80cGrossRaw)
        )
        val gridTop = y
        val sub80cH = 9.5f
        val halfW = mainW / 2f // 219.5f
        val pNoW = 19f
        val pRsW = 14f
        val pAmtW = 46f
        val pDescW = halfW - pNoW - pRsW - pAmtW // 140.5f

        for (i in 0 until 11) {
            val lx = mainX
            val rxHalf = mainX + halfW
            canvas.drawRect(lx, y, lx + pNoW, y + sub80cH, thinBorder)
            drawSingleLineFitCenter(canvas, left80c[i].first, lx, y, pNoW, sub80cH, 6.7f, COLOR_BLACK, false)
            canvas.drawRect(lx + pNoW, y, lx + pNoW + pDescW, y + sub80cH, thinBorder)
            drawSingleLineFitLeft(canvas, left80c[i].second.first, lx + pNoW + 2f, y, pDescW - 4f, sub80cH, 6.8f, COLOR_BLACK, false)
            canvas.drawRect(lx + pNoW + pDescW, y, lx + pNoW + pDescW + pRsW, y + sub80cH, thinBorder)
            drawSingleLineFitCenter(canvas, "रु.", lx + pNoW + pDescW, y, pRsW, sub80cH, 6.7f, COLOR_BLACK, false)
            canvas.drawRect(lx + pNoW + pDescW + pRsW, y, rxHalf, y + sub80cH, thinBorder)
            drawSingleLineFitRight(canvas, fmt(left80c[i].second.second), lx + pNoW + pDescW + pRsW + 1f, y, pAmtW - 4f, sub80cH, 7.1f, COLOR_BLACK, left80c[i].second.second > 0L)

            val isTot = i == 10
            canvas.drawRect(rxHalf, y, rxHalf + pNoW, y + sub80cH, thinBorder)
            if (!isTot) drawSingleLineFitCenter(canvas, right80c[i].first, rxHalf, y, pNoW, sub80cH, 6.7f, COLOR_BLACK, false)
            canvas.drawRect(rxHalf + pNoW, y, rxHalf + pNoW + pDescW, y + sub80cH, thinBorder)
            if (isTot) {
                drawSingleLineFitRight(canvas, right80c[i].second.first, rxHalf + pNoW + 2f, y, pDescW - 4f, sub80cH, 7.0f, COLOR_BLACK, true)
            } else {
                drawSingleLineFitLeft(canvas, right80c[i].second.first, rxHalf + pNoW + 2f, y, pDescW - 4f, sub80cH, 6.8f, COLOR_BLACK, false)
            }
            canvas.drawRect(rxHalf + pNoW + pDescW, y, rxHalf + pNoW + pDescW + pRsW, y + sub80cH, thinBorder)
            drawSingleLineFitCenter(canvas, "रु.", rxHalf + pNoW + pDescW, y, pRsW, sub80cH, 6.7f, COLOR_BLACK, false)
            canvas.drawRect(rxHalf + pNoW + pDescW + pRsW, y, rsX, y + sub80cH, thinBorder)
            drawSingleLineFitRight(canvas, fmt(right80c[i].second.second), rxHalf + pNoW + pDescW + pRsW + 1f, y, pAmtW - 4f, sub80cH, 7.1f, COLOR_BLACK, isTot || right80c[i].second.second > 0L)

            y += sub80cH
        }
        canvas.drawRect(rsX, gridTop, leftX + totalW, y, thinBorder)

        val r11SubH = 10.5f
        fun draw11Footer(label: String, amt: Long, alignR: Boolean = false, shade: Boolean = false) {
            if (shade) canvas.drawRect(mainX, y, leftX + totalW, y + r11SubH, subtotalBg)
            canvas.drawRect(mainX, y, rsX, y + r11SubH, thinBorder)
            if (alignR) drawSingleLineFitRight(canvas, label, mainX + 3f, y, mainW - 8f, r11SubH, 7.4f, COLOR_BLACK, true)
            else drawSingleLineFitLeft(canvas, label, mainX + 4f, y, mainW - 8f, r11SubH, 7.2f, COLOR_BLACK, false)
            canvas.drawRect(rsX, y, amtX, y + r11SubH, thinBorder)
            drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r11SubH, 7.3f, COLOR_BLACK, false)
            canvas.drawRect(amtX, y, leftX + totalW, y + r11SubH, thinBorder)
            drawSingleLineFitRight(canvas, fmt(amt), amtX + 2f, y, amtW - 5f, r11SubH, 7.8f, COLOR_BLACK, true)
            y += r11SubH
        }
        draw11Footer("अधिकतम कटौती राशि 1.50 लाख तक :-", o.sec80cEligible, alignR = true, shade = true)
        draw11Footer("(B) घटाइये धारा 80CCD(2) नियोक्ता द्वारा पेंशन अंशदान की राशि (अधिकतम वेतन का ${config.npsMaxPercent}%) पृथक से छूट", o.sec80ccd2EmployerNps)
        draw11Footer("(B) घटाइये - धारा 80CCD(1B) नवीन पेंशन योजना में अतिरिक्त अंशदान (अधिकतम 50,000 रु.)", o.sec80ccd1bEligible)
        draw11Footer("योग 11 ( A + B )", o.totalSection11AB, alignR = true, shade = true)

        canvas.drawRect(leftX, r11Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "11", leftX, r11Top, snW, y - r11Top, 7.5f, COLOR_BLACK, true)

        // Row 12: Other Chapter VI-A items 1..10 (single column wide lines matching Sample PDF!)
        val r12Top = y
        val r12HdrH = 9.5f
        canvas.drawRect(mainX, y, leftX + totalW, y + r12HdrH, thinBorder)
        drawSingleLineFitLeft(canvas, "अन्य कटौतियाँ", mainX + 4f, y, totalW - snW - 8f, r12HdrH, 7.4f, COLOR_BLACK, true)
        y += r12HdrH

        val ch12Items = listOf(
            "1. धारा 80 D चिकित्सा बीमा प्रीमियम (स्वयं/पत्नी/बच्चे रु. 25,000, माता-पिता रु. 25,000, सीनियर रु. 50,000)" to o.sec80dEligible,
            "2. धारा 80DD विकलांग आश्रितों के चिकित्सा उपचार (अधिकतम 75,000 तथा 80% या अधिक विकलांगता पर 1,25,000)" to o.sec80ddEligible,
            "3. धारा 80DDB विशिष्ट रोगों के उपचार हेतु छूट (अधिकतम रु. 40,000, सीनियर सिटीजन हेतु रु. 1,00,000)" to o.sec80ddbEligible,
            "4. धारा 80E उच्च शिक्षा हेतु लिए गए ऋण का ब्याज" to o.sec80eEligible,
            "5. धारा 80G धर्मार्थ संस्थाओं आदि को दिए दान (क श्रेणी में 100% एवं ख श्रेणी में 50%)" to o.sec80gEligible,
            "6. धारा 80U स्थाई रूप से शारीरिक असमर्थता की दशा में (अधिकतम 75,000 / 1,25,000)" to o.sec80uEligible,
            "7. धारा 80TTA बचत खाते पर ब्याज 10,000 तक एवं धारा 80TTB (वरिष्ठ नागरिकों हेतु 50,000 तक)" to o.sec80ttaTtbEligible,
            "8. धारा 80GGA अनुमोदित वैज्ञानिक, सामाजिक, ग्रामीण विकास आदि हेतु दिया गया दान" to o.sec80ggaEligible,
            "9. US 80EEA (Home Loan Interest) & Others" to o.sec80eeaOtherEligible,
            "10. US 80EEB Deduction in respect of purchase of electric vehicle." to o.sec80eebEligible
        )
        val r12RowH = 9.8f
        ch12Items.forEach { (lbl, v) ->
            canvas.drawRect(mainX, y, rsX, y + r12RowH, thinBorder)
            drawSingleLineFitLeft(canvas, lbl, mainX + 4f, y, mainW - 8f, r12RowH, 7.0f, COLOR_BLACK, false)
            canvas.drawRect(rsX, y, amtX, y + r12RowH, thinBorder)
            drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r12RowH, 7.0f, COLOR_BLACK, false)
            canvas.drawRect(amtX, y, leftX + totalW, y + r12RowH, thinBorder)
            drawSingleLineFitRight(canvas, fmt(v), amtX + 2f, y, amtW - 5f, r12RowH, 7.5f, COLOR_BLACK, true)
            y += r12RowH
        }
        canvas.drawRect(mainX, y, leftX + totalW, y + 10.5f, subtotalBg)
        canvas.drawRect(mainX, y, rsX, y + 10.5f, thinBorder)
        drawSingleLineFitRight(canvas, "कुल योग 12 ( 1 से 10 तक )", mainX + 3f, y, mainW - 8f, 10.5f, 7.3f, COLOR_BLACK, true)
        canvas.drawRect(rsX, y, amtX, y + 10.5f, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, 10.5f, 7.3f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + 10.5f, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.totalSection12Chapter6A), amtX + 2f, y, amtW - 5f, 10.5f, 7.8f, COLOR_BLACK, true)
        y += 10.5f
        canvas.drawRect(leftX, r12Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "12", leftX, r12Top, snW, y - r12Top, 7.5f, COLOR_BLACK, true)

        // Rows 13, 14, 15
        drawStdRow("13", "कुल कटौती ( 11 + 12 )", o.totalChapter6ADeductions, h = 10.5f, boldDesc = true)
        drawStdRow("14", "कर योग्य आय ( 10 - 13 )", o.taxableIncomeRaw, h = 10.5f, boldDesc = true)
        drawStdRow("15", "कुल आय की राशि को सम्पूर्ण करना ( दस के गुणांक में ) धारा 288A", o.roundedTaxableIncome288A, h = 10.5f, shade = true, boldDesc = true)

        // Row 16: Old & New Slabs Side-by-Side (matching Sample PDF) + Tax Calculation
        val r16Top = y
        val r16HdrH = 9.5f
        canvas.drawRect(mainX, y, leftX + totalW, y + r16HdrH, thinBorder)
        drawSingleLineFitLeft(canvas, "आयकर की गणना उपर्युक्त कॉलम 15 के आधार पर", mainX + 4f, y, totalW - snW - 8f, r16HdrH, 7.3f, COLOR_BLACK, true)
        y += r16HdrH

        val oldBoxW = 220f
        val newBoxW = mainW - oldBoxW // 219f
        val oldPctW = 36f
        val newPctW = 36f
        val oldLblW = oldBoxW - oldPctW
        val newLblW = newBoxW - newPctW

        val slabHdrH = 10f
        canvas.drawRect(mainX, y, mainX + oldBoxW, y + slabHdrH, thinBorder)
        drawSingleLineFitCenter(canvas, "पुरानी आयकर स्लैब (${o.ageCategory.labelHi})", mainX, y, oldBoxW, slabHdrH, 7.1f, COLOR_BLACK, true)
        canvas.drawRect(mainX + oldBoxW, y, rsX, y + slabHdrH, thinBorder)
        drawSingleLineFitCenter(canvas, "नयी आयकर स्लैब (संदर्भ)", mainX + oldBoxW, y, newBoxW, slabHdrH, 7.1f, COLOR_BLACK, true)
        canvas.drawRect(rsX, y, leftX + totalW, y + slabHdrH, thinBorder)
        y += slabHdrH

        val oldSlabsUi = when (o.ageCategory) {
            OldRegimeAgeCategory.UNDER_60 -> listOf(
                Triple("Up to Rs. 2,50,000", "0%", o.slab0ToExemptionTax),
                Triple("2,50,001 to 5,00,000", "5%", o.slab5PercentTax),
                Triple("5,00,001 to 10,00,000", "20%", o.slab20PercentTax),
                Triple("Above 10,00,000", "30%", o.slab30PercentTax),
                Triple("", "", -1L), Triple("", "", -1L), Triple("", "", -1L)
            )
            OldRegimeAgeCategory.SENIOR_60_80 -> listOf(
                Triple("Up to Rs. 3,00,000", "0%", o.slab0ToExemptionTax),
                Triple("3,00,001 to 5,00,000", "5%", o.slab5PercentTax),
                Triple("5,00,001 to 10,00,000", "20%", o.slab20PercentTax),
                Triple("Above 10,00,000", "30%", o.slab30PercentTax),
                Triple("", "", -1L), Triple("", "", -1L), Triple("", "", -1L)
            )
            OldRegimeAgeCategory.SUPER_SENIOR_80_PLUS -> listOf(
                Triple("Up to Rs. 5,00,000", "0%", o.slab0ToExemptionTax),
                Triple("5,00,001 to 10,00,000", "20%", o.slab20PercentTax),
                Triple("Above 10,00,000", "30%", o.slab30PercentTax),
                Triple("", "", -1L), Triple("", "", -1L), Triple("", "", -1L), Triple("", "", -1L)
            )
        }
        val newSlabsRef = listOf(
            "Up to Rs. 4,00,000" to "0%",
            "4,00,001 to 8,00,000" to "5%",
            "8,00,001 to 12,00,000" to "10%",
            "12,00,001 to 16,00,000" to "15%",
            "16,00,001 to 20,00,000" to "20%",
            "20,00,001 to 24,00,000" to "25%",
            "Above 24,00,000" to "30%"
        )
        val slabRowH = 9.2f
        for (i in 0 until 7) {
            val (oLbl, oPct, oTax) = oldSlabsUi[i]
            val (nLbl, nPct) = newSlabsRef[i]
            canvas.drawRect(mainX, y, mainX + oldLblW, y + slabRowH, thinBorder)
            if (oLbl.isNotEmpty()) drawSingleLineFitCenter(canvas, oLbl, mainX, y, oldLblW, slabRowH, 6.8f, COLOR_BLACK, false)
            canvas.drawRect(mainX + oldLblW, y, mainX + oldBoxW, y + slabRowH, thinBorder)
            if (oPct.isNotEmpty()) drawSingleLineFitCenter(canvas, oPct, mainX + oldLblW, y, oldPctW, slabRowH, 6.8f, COLOR_BLACK, false)

            canvas.drawRect(mainX + oldBoxW, y, mainX + oldBoxW + newLblW, y + slabRowH, thinBorder)
            drawSingleLineFitCenter(canvas, nLbl, mainX + oldBoxW, y, newLblW, slabRowH, 6.8f, COLOR_BLACK, false)
            canvas.drawRect(mainX + oldBoxW + newLblW, y, rsX, y + slabRowH, thinBorder)
            drawSingleLineFitCenter(canvas, nPct, mainX + oldBoxW + newLblW, y, newPctW, slabRowH, 6.8f, COLOR_BLACK, false)

            canvas.drawRect(rsX, y, amtX, y + slabRowH, thinBorder)
            canvas.drawRect(amtX, y, leftX + totalW, y + slabRowH, thinBorder)
            if (oTax >= 0L) {
                drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, slabRowH, 6.8f, COLOR_BLACK, false)
                drawSingleLineFitRight(canvas, fmt(oTax), amtX + 2f, y, amtW - 5f, slabRowH, 7.3f, COLOR_BLACK, oTax > 0L)
            }
            y += slabRowH
        }

        // (1) योग आयकर
        val s16H = 10.5f
        canvas.drawRect(mainX, y, rsX, y + s16H, thinBorder)
        drawSingleLineFitLeft(canvas, "(1) योग आयकर", mainX + 4f, y, mainW - 8f, s16H, 7.3f, COLOR_BLACK, true)
        canvas.drawRect(rsX, y, amtX, y + s16H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, s16H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + s16H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.totalSlabTax), amtX + 2f, y, amtW - 5f, s16H, 7.8f, COLOR_BLACK, true)
        y += s16H

        // (2) छूट धारा 87(A) box
        val r87H = 18f
        val r87Cols = floatArrayOf(182f, 38f, 175f, mainW - 182f - 38f - 175f)
        canvas.drawRect(mainX, y, mainX + r87Cols[0], y + r87H, thinBorder)
        drawMultilineCenter(canvas, "(2) छूट धारा 87(A) (पुरानी स्लैब में 5 लाख तक की कर योग्य आय पर अधिकतम रु. 12,500/-)", mainX + 3f, y, r87Cols[0] - 6f, r87H, 6.3f, COLOR_BLACK, false)
        canvas.drawRect(mainX + r87Cols[0], y, mainX + r87Cols[0] + r87Cols[1], y + r87H, thinBorder)
        drawSingleLineFitCenter(canvas, fmt(o.rebate87A), mainX + r87Cols[0], y, r87Cols[1], r87H, 7.5f, COLOR_BLACK, true)
        val mx = mainX + r87Cols[0] + r87Cols[1]
        canvas.drawRect(mx, y, mx + r87Cols[2], y + r87H, thinBorder)
        drawMultilineCenter(canvas, "Marginal relief benefit under section 115BAC(1)", mx + 3f, y, r87Cols[2] - 6f, r87H, 6.6f, COLOR_BLACK, false)
        canvas.drawRect(mx + r87Cols[2], y, rsX, y + r87H, thinBorder)
        drawSingleLineFitCenter(canvas, "0", mx + r87Cols[2], y, r87Cols[3], r87H, 7.5f, COLOR_BLACK, false)
        canvas.drawRect(rsX, y, amtX, y + r87H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, r87H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + r87H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.rebate87A), amtX + 2f, y, amtW - 5f, r87H, 7.8f, COLOR_BLACK, true)
        y += r87H

        // (3), (4), कुल आयकर
        canvas.drawRect(mainX, y, rsX, y + s16H, thinBorder)
        drawSingleLineFitLeft(canvas, "(3) शेष आयकर ( 1 - 2 )", mainX + 4f, y, mainW - 8f, s16H, 7.3f, COLOR_BLACK, true)
        canvas.drawRect(rsX, y, amtX, y + s16H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, s16H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + s16H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.balanceTax), amtX + 2f, y, amtW - 5f, s16H, 7.8f, COLOR_BLACK, true)
        y += s16H

        val cessNoW = 16f
        canvas.drawRect(mainX, y, mainX + cessNoW, y + s16H, thinBorder)
        drawSingleLineFitCenter(canvas, "4)", mainX, y, cessNoW, s16H, 7.1f, COLOR_BLACK, false)
        canvas.drawRect(mainX + cessNoW, y, rsX, y + s16H, thinBorder)
        drawSingleLineFitLeft(canvas, "शिक्षा एवं चिकित्सा उपकर ${config.cessPercent}% (आयकर पर)", mainX + cessNoW + 4f, y, mainW - cessNoW - 8f, s16H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(rsX, y, amtX, y + s16H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, s16H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + s16H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.cess4Percent), amtX + 2f, y, amtW - 5f, s16H, 7.8f, COLOR_BLACK, true)
        y += s16H

        canvas.drawRect(mainX, y, leftX + totalW, y + s16H, subtotalBg)
        canvas.drawRect(mainX, y, rsX, y + s16H, thinBorder)
        drawSingleLineFitRight(canvas, "कुल आयकर ( 3 + 4 )", mainX + 3f, y, mainW - 8f, s16H, 7.4f, COLOR_BLACK, true)
        canvas.drawRect(rsX, y, amtX, y + s16H, thinBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, s16H, 7.2f, COLOR_BLACK, false)
        canvas.drawRect(amtX, y, leftX + totalW, y + s16H, thinBorder)
        drawSingleLineFitRight(canvas, fmt(o.totalTaxWithCess), amtX + 2f, y, amtW - 5f, s16H, 8.0f, COLOR_BLACK, true)
        y += s16H

        canvas.drawRect(leftX, r16Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "16", leftX, r16Top, snW, y - r16Top, 7.5f, COLOR_BLACK, true)

        // Rows 17 & 18
        drawStdRow("17", "घटाइये :- राहत धारा 89 के तहत", o.reliefSec89, h = 10.5f)
        drawStdRow("18", "कुल शेष आयकर", o.totalTaxLiability, h = 10.5f, shade = true, boldDesc = true)

        // Row 19: TDS Breakdown 2-row table matching Excel Row 68-69
        val r19Top = y
        val tdsHdrH = 21f
        val tdsValH = 12f
        val tdsCols = floatArrayOf(95f, 72f, 78f, 64f, 64f, 66f, rsW + amtW) // sums to mainW + rsW + amtW = 527f
        val tdsHdrs = listOf(
            "आयकर कटौती\nका विवरण",
            "सितम्बर ${config.startYear}\nतक कुल राशि",
            "अक्टूम्बर ${config.yyStart} से\nदिसम्बर ${config.yyStart} कुल",
            "जनवरी ${config.endYear}\nराशि",
            "फरवरी ${config.endYear}\nराशि",
            "टी.डी.एस.\nकी राशि",
            "कुलयोग कॉलम 19"
        )
        val tdsVals = listOf("", fmt(o.tdsUptoSep), fmt(o.tdsOctToDec), fmt(o.tdsJan), fmt(o.tdsFeb), fmt(o.tdsOtherBillsAndAdvance), fmt(o.totalTaxDeposited))
        var tx = mainX
        tdsCols.forEachIndexed { idx, w ->
            if (idx == 0) {
                canvas.drawRect(tx, y, tx + w, y + tdsHdrH + tdsValH, thinBorder)
                drawMultilineCenter(canvas, tdsHdrs[0], tx + 2f, y, w - 4f, tdsHdrH + tdsValH, 7.0f, COLOR_BLACK, bold = true)
            } else {
                canvas.drawRect(tx, y, tx + w, y + tdsHdrH, thinBorder)
                drawMultilineCenter(canvas, tdsHdrs[idx], tx + 2f, y, w - 4f, tdsHdrH, 6.4f, COLOR_BLACK, bold = true)
                canvas.drawRect(tx, y + tdsHdrH, tx + w, y + tdsHdrH + tdsValH, thinBorder)
                drawSingleLineFitCenter(canvas, tdsVals[idx], tx, y + tdsHdrH, w, tdsValH, 7.8f, if (idx == 6) COLOR_TAX_BLUE else COLOR_BLACK, true)
            }
            tx += w
        }
        y += tdsHdrH + tdsValH
        canvas.drawRect(leftX, r19Top, mainX, y, thinBorder)
        drawSingleLineFitCenter(canvas, "19", leftX, r19Top, snW, y - r19Top, 7.5f, COLOR_BLACK, true)

        // Final Payable / Refundable Row (Red if Payable, Green if Refundable/Nil)
        val payH = 15.5f
        val isPayable = o.payableOrRefundable > 0L
        val finalRowBg = Paint().apply {
            color = if (isPayable) COLOR_PAY_BG else COLOR_REFUND_BG
            style = Paint.Style.FILL
        }
        val finalTextColor = if (isPayable) COLOR_MAROON else COLOR_GREEN
        canvas.drawRect(leftX, y, leftX + totalW, y + payH, finalRowBg)
        canvas.drawRect(leftX, y, rsX, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, o.payableLabel, leftX + 6f, y, (rsX - leftX) - 12f, payH, 8.8f, finalTextColor, true)
        canvas.drawRect(rsX, y, amtX, y + payH, thickBorder)
        drawSingleLineFitCenter(canvas, "रु.", rsX, y, rsW, payH, 7.8f, finalTextColor, true)
        canvas.drawRect(amtX, y, leftX + totalW, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, fmt(o.payableOrRefundable), amtX + 2f, y, amtW - 5f, payH, 9.0f, finalTextColor, true)
        y += payH

        // Crisp outer frame
        canvas.drawRect(leftX, tableTop, leftX + totalW, y, thickBorder)

        // Note below table + Employee & DDO Signatures
        drawSingleLineFitLeft(
            canvas,
            "नोट :- पुरानी कर व्यवस्था में मानक कटौती 50,000/- तथा धारा 80C, HRA 10(13A), 80D, 24(b) व Chapter VI-A छूट मान्य हैं।",
            leftX,
            y + 3f,
            totalW,
            11f,
            6.9f,
            COLOR_BLACK,
            bold = false
        )

        val sigY = y + 32f
        drawSingleLineFitCenter(canvas, "हस्ताक्षर कार्मिक / Employee Signature", leftX, sigY, totalW * 0.5f, 11f, 8.2f, COLOR_LINK_BLUE, true)
        drawSingleLineFitCenter(canvas, "(${m.employeeName})", leftX, sigY + 11f, totalW * 0.5f, 11f, 7.8f, COLOR_BLACK, true)

        drawSingleLineFitCenter(canvas, "हस्ताक्षर DDO / Signature of DDO", leftX + totalW * 0.5f, sigY, totalW * 0.5f, 11f, 8.2f, COLOR_LINK_BLUE, true)
        drawSingleLineFitCenter(canvas, "(${m.ddoName})", leftX + totalW * 0.5f, sigY + 11f, totalW * 0.5f, 11f, 7.8f, COLOR_BLACK, true)
    }

    private fun textPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = align
        }
    }

    private fun buildSingleLineLayout(
        text: String,
        maxWidth: Float,
        maxSize: Float,
        minSize: Float,
        color: Int,
        bold: Boolean,
        alignment: Layout.Alignment
    ): StaticLayout {
        var sz = maxSize
        val boxW = maxWidth.toInt().coerceAtLeast(10)
        while (true) {
            val p = textPaint(sz, color, bold, Paint.Align.LEFT)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, boxW)
                .setAlignment(alignment)
                .setIncludePad(false)
                .build()
            if ((layout.lineCount <= 1 && layout.getLineWidth(0) <= boxW.toFloat()) || sz <= minSize) {
                return layout
            }
            sz -= 0.25f
        }
    }

    private fun drawSingleLineFitCenter(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        maxSize: Float,
        color: Int,
        bold: Boolean
    ) {
        if (text.isEmpty()) return
        val usableW = (w - 3f).coerceAtLeast(8f)
        val layout = buildSingleLineLayout(text, usableW, maxSize, 4.6f, color, bold, Layout.Alignment.ALIGN_CENTER)
        val dy = y + ((h - layout.height) / 2f).coerceAtLeast(0.5f)
        canvas.save()
        canvas.translate(x + (w - usableW) / 2f, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawSingleLineFitLeft(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        maxSize: Float,
        color: Int,
        bold: Boolean
    ) {
        if (text.isEmpty()) return
        val layout = buildSingleLineLayout(text, w, maxSize, 5.0f, color, bold, Layout.Alignment.ALIGN_NORMAL)
        val dy = y + ((h - layout.height) / 2f).coerceAtLeast(0.5f)
        canvas.save()
        canvas.translate(x, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawSingleLineFitRight(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        maxSize: Float,
        color: Int,
        bold: Boolean
    ) {
        if (text.isEmpty()) return
        val layout = buildSingleLineLayout(text, w, maxSize, 5.0f, color, bold, Layout.Alignment.ALIGN_OPPOSITE)
        val dy = y + ((h - layout.height) / 2f).coerceAtLeast(0.5f)
        canvas.save()
        canvas.translate(x, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    @Suppress("DEPRECATION")
    private fun drawMultilineCenter(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        maxSize: Float,
        color: Int,
        bold: Boolean
    ) {
        if (text.isBlank()) return
        val availW = (w - 3f).coerceAtLeast(10f).toInt()
        var sz = maxSize
        var layout: StaticLayout
        while (true) {
            val p = textPaint(sz, color, bold, Paint.Align.LEFT)
            layout = StaticLayout.Builder.obtain(text, 0, text.length, p, availW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 0.95f)
                .setIncludePad(false)
                .build()
            if (layout.height <= h - 2f || sz <= 4.5f) break
            sz -= 0.4f
        }
        val dy = y + ((h - layout.height) / 2f).coerceAtLeast(1f)
        canvas.save()
        canvas.translate(x + (w - availW) / 2f, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawVerticalCenter(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        maxSize: Float,
        color: Int,
        bold: Boolean
    ) {
        if (text.isBlank()) return
        // After -90deg rotation: horizontal width becomes h, vertical height becomes w
        val availW = (h - 4f).coerceAtLeast(10f).toInt()
        var sz = maxSize
        var layout: StaticLayout
        while (true) {
            val p = textPaint(sz, color, bold, Paint.Align.LEFT)
            layout = StaticLayout.Builder.obtain(text, 0, text.length, p, availW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 0.95f)
                .setIncludePad(false)
                .build()
            if (layout.height <= w - 2f || sz <= 4.5f) break
            sz -= 0.4f
        }
        canvas.save()
        // Rotate -90 deg around cell bottom-left, then draw along length h with thickness w
        canvas.translate(x + (w - layout.height) / 2f, y + h - (h - availW) / 2f)
        canvas.rotate(-90f)
        layout.draw(canvas)
        canvas.restore()
    }
}
