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

        val leftX = 18f
        val totalW = A4_SHORT - 36f // 559 pt

        val ayStart = config.endYear
        val ayEnd = (ayStart + 1) % 100
        drawSingleLineFitCenter(canvas, "Office of the ${m.officeName}", leftX, 8f, totalW, 13f, 11.2f, COLOR_MAROON, bold = true)
        drawSingleLineFitCenter(
            canvas,
            "आयकर गणना प्रपत्र वर्ष - ${config.fyLabel}  (कर निर्धारण वर्ष - $ayStart-${ayEnd.toString().padStart(2, '0')})  •  Old Tax Regime (${o.ageCategory.labelHi})",
            leftX,
            21f,
            totalW,
            15f,
            11.4f,
            COLOR_PURPLE,
            bold = true
        )

        val thinBorder = Paint().apply {
            color = 0xFF334155.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val thickBorder = Paint().apply {
            color = COLOR_BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.3f
        }
        val bgPaint = Paint().apply { color = COLOR_HDR_BG; style = Paint.Style.FILL }
        val subtotalBg = Paint().apply { color = COLOR_SUBTOTAL_BG; style = Paint.Style.FILL }
        val zebraBg = Paint().apply { color = COLOR_ZEBRA_BG; style = Paint.Style.FILL }
        val yellowBg = Paint().apply { color = COLOR_SPECIAL_BG; style = Paint.Style.FILL }

        val tableTop = 39f
        var y = tableTop
        val snW = 28f
        val amtW = 76f
        val descW = totalW - snW - amtW

        // Row 1: Employee / Post / PAN (Excel COMPUTATION Row 3)
        val r1H = 16f
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost
        val r1Widths = floatArrayOf(snW, 68f, 152f, 28f, 140f, 34f, totalW - snW - 68f - 152f - 28f - 140f - 34f)
        val r1Texts = listOf("1", "नाम कर्मचारी :", m.employeeName, "पद :", postFull, "PAN :", m.pan)
        val r1Colors = listOf(COLOR_BLACK, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_BLUE, COLOR_BLACK, COLOR_LINK_BLUE)
        canvas.drawRect(leftX, y, leftX + totalW, y + r1H, bgPaint)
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
            amt: String,
            h: Float = 12f,
            highlight: Boolean = false,
            zebra: Boolean = false,
            textColor: Int = COLOR_NAVY,
            amtColor: Int = textColor
        ) {
            when {
                highlight -> canvas.drawRect(leftX, y, leftX + totalW, y + h, subtotalBg)
                zebra -> canvas.drawRect(leftX, y, leftX + totalW, y + h, zebraBg)
            }
            canvas.drawRect(leftX, y, leftX + snW, y + h, thinBorder)
            drawSingleLineFitCenter(canvas, sn, leftX, y, snW, h, 7.6f, COLOR_BLACK, highlight || sn.isNotBlank())
            canvas.drawRect(leftX + snW, y, leftX + snW + descW, y + h, thinBorder)
            drawSingleLineFitLeft(canvas, desc, leftX + snW + 4f, y, descW - 8f, h, 7.9f, textColor, highlight)
            canvas.drawRect(leftX + snW + descW, y, leftX + totalW, y + h, thinBorder)
            drawSingleLineFitRight(canvas, amt, leftX + snW + descW + 3f, y, amtW - 7f, h, 8.1f, amtColor, true)
            y += h
        }

        // S.N. 2..6 (Salary, Sec 10, Sec 16/57)
        drawStdRow("2", "आय : वर्ष ${config.fyLabel} में प्राप्त कुल आय (कर योग्य मूल्यों सहित)", fmt(o.grossSalary), zebra = false)
        drawStdRow("3", "गृह किराया धारा 10(13-A) (₹${fmt(o.hraExemptionSec10_13A)}) व धारा 10(14) (₹${fmt(o.otherExemptSec10_14)}) कर मुक्त भत्ते", fmt(o.totalExemptionsSec10), zebra = true)
        drawStdRow("4", "शेष (2 - 3)", fmt(o.balanceSalaryAfterSec10), highlight = true, textColor = COLOR_BLUE)
        drawStdRow("5(i)", "मनोरंजन भत्ता धारा 16(ii) (अधिकतम 5,000) : ₹${fmt(o.entertainmentAllow16ii)}   |   (ii) व्यवसाय कर 16(iii) (अधिकतम 2,500) : ₹${fmt(o.professionalTax16iii)}", fmt(o.entertainmentAllow16ii + o.professionalTax16iii), h = 11.5f)
        drawStdRow("5(iii)", "पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम 15,000)", fmt(o.familyPensionDedOld), h = 11.5f, zebra = true)
        drawStdRow("5(iv)", "स्टैण्डर्ड डिडेक्शन (Standard Deduction) धारा 16(ia) 50,000 (अधिकतम)   [योग 5: ₹${fmt(o.totalSec16And57Deductions)}]", fmt(o.stdDeductionSec16), h = 11.5f)
        drawStdRow("6", "शेष (4 - 5) शुद्ध वेतन आय", fmt(o.netSalaryIncome), highlight = true, textColor = COLOR_BLUE)

        // S.N. 7 House Property (Excel Row 12-15)
        drawStdRow("7(अ)", "गृह सम्पति से प्राप्त किराया (अन्य गृह सम्पति आय: ₹${fmt(bundle.deductions.housePropertyIncome)})", fmt(o.receivedHouseRent), h = 11.5f)
        drawStdRow("7(ब)", "घटाइये: किराये का 30% (₹${fmt(o.rentThirtyPercentDed)}) + गृह ऋण ब्याज 24(b) (₹${fmt(o.homeLoan24bClaimed)}) + गृह कर (₹${fmt(o.municipalHouseTax)})", fmt(o.totalHousePropDeduction), h = 11.5f, zebra = true)
        drawStdRow("7", "शेष -/+ (7(अ) एवं योग 7(ब) का)   |   ब्याज/अन्य शेष (6+7): ₹${fmt(o.netSalaryIncome + o.housePropertyNetIncome)}", fmt(o.housePropertyNetIncome), h = 11.5f, highlight = true, textColor = COLOR_BLUE)

        // S.N. 8, 9, 10 Other Income & Gross Total Income
        drawStdRow("8", "बचत खाता ब्याज: ₹${fmt(o.savingBankInterest)}   |   अन्य स्रोत से आय: ₹${fmt(o.otherIncome)}", fmt(o.savingBankInterest + o.otherIncome), h = 11.5f)
        drawStdRow("9", "FD व अन्य जमा ब्याज: ₹${fmt(o.fdOtherInterest)}   |   Bonds ब्याज: ₹${fmt(o.bondsInterest)}   [योग 8+9]", fmt(o.totalOtherIncomeSection9), h = 11.5f, zebra = true)
        drawStdRow("10", "सकल आय (Gross Total Income)", fmt(o.grossTotalIncome), highlight = true, textColor = COLOR_MAROON)

        // S.N. 11(A) 80C 2-Column paired rows (exact Excel COMPUTATION C21:M31)
        val hdr11H = 11.5f
        canvas.drawRect(leftX, y, leftX + totalW, y + hdr11H, yellowBg)
        canvas.drawRect(leftX, y, leftX + snW, y + hdr11H, thinBorder)
        drawSingleLineFitCenter(canvas, "11", leftX, y, snW, hdr11H, 7.6f, COLOR_BLACK, true)
        canvas.drawRect(leftX + snW, y, leftX + totalW - amtW, y + hdr11H, thinBorder)
        drawSingleLineFitLeft(canvas, "(A) कटौतियाँ धारा 80C / 80CCC / 80CCD(1) — अधिकतम सीमा 1,50,000/- (धारा 80CCE)", leftX + snW + 4f, y, totalW - snW - amtW - 8f, hdr11H, 7.7f, COLOR_PURPLE, true)
        canvas.drawRect(leftX + totalW - amtW, y, leftX + totalW, y + hdr11H, thinBorder)
        drawSingleLineFitRight(canvas, "कुल ₹${fmt(o.total80cGrossRaw)}", leftX + totalW - amtW + 3f, y, amtW - 7f, hdr11H, 7.6f, COLOR_BLUE, true)
        y += hdr11H

        val left80c = listOf(
            "(i) राज्य बीमा (SI)" to o.ga55aSi,
            "(ii) वेतन L.I.C." to o.ga55aLic,
            "(iii) रा.ब.प. (NSC)" to o.nsc80C,
            "(iv) लोक भविष्य निधि (PPF)" to o.ppf80C,
            "(v) रा.ब. स्कीम (NSS)" to o.nss80C,
            "(vi) GPF / GPF-2004" to o.ga55aGpf,
            "(vii) सामूहिक बीमा (G.Ins.)" to o.ga55aGis,
            "(viii) ULIP / वार्षिक प्लान" to o.ulip80C,
            "(ix) गृह ऋण किस्त (HBA)" to o.hbaPrincipal80C,
            "(x) जीवन बीमा (Extra LIC)" to o.extraLic80C,
            "(xxi) अन्य 80C कटौती" to o.other80CItem
        )
        val right80c = listOf(
            "(xi) ECPF u/s 80CCD(1)" to o.ecpf80Ccd1,
            "(xii) पेंशन 80CCC" to o.pension80Ccc,
            "(xiii) NSC अदत ब्याज" to o.nscInterest80C,
            "(xiv) ट्यूशन फीस" to o.tuitionFee80C,
            "(xv) ELSS स्कीम" to o.elss80C,
            "(xvi) Deferred Annuity" to o.deferredAnnuity80C,
            "(xvii) पी.एल.आई. (PLI)" to o.pli80C,
            "(xviii) म्यूच्यूअल फण्ड" to o.mutualFund80C,
            "(xix) सुकन्या समृद्धि (SSY)" to o.sukanya80C,
            "(xx) 5 वर्ष FD (80C)" to o.fd5Yr80C,
            "योग (i से xxi)" to o.total80cGrossRaw
        )
        val pairW = (descW) / 2f
        val pairAmtW = 52f
        val pairLabelW = pairW - pairAmtW
        val sub80cH = 10.5f
        for (i in 0 until 11) {
            if (i % 2 == 1) canvas.drawRect(leftX + snW, y, leftX + totalW - amtW, y + sub80cH, zebraBg)
            canvas.drawRect(leftX, y, leftX + snW, y + sub80cH, thinBorder)
            val lX = leftX + snW
            val rX = lX + pairW
            canvas.drawRect(lX, y, lX + pairLabelW, y + sub80cH, thinBorder)
            canvas.drawRect(lX + pairLabelW, y, rX, y + sub80cH, thinBorder)
            drawSingleLineFitLeft(canvas, left80c[i].first, lX + 3f, y, pairLabelW - 5f, sub80cH, 7.1f, COLOR_NAVY, false)
            drawSingleLineFitRight(canvas, fmt(left80c[i].second), lX + pairLabelW + 2f, y, pairAmtW - 5f, sub80cH, 7.2f, COLOR_BLACK, left80c[i].second > 0L)

            canvas.drawRect(rX, y, rX + pairLabelW, y + sub80cH, thinBorder)
            canvas.drawRect(rX + pairLabelW, y, leftX + totalW - amtW, y + sub80cH, thinBorder)
            val isTot80c = i == 10
            drawSingleLineFitLeft(canvas, right80c[i].first, rX + 3f, y, pairLabelW - 5f, sub80cH, 7.1f, if (isTot80c) COLOR_BLUE else COLOR_NAVY, isTot80c)
            drawSingleLineFitRight(canvas, fmt(right80c[i].second), rX + pairLabelW + 2f, y, pairAmtW - 5f, sub80cH, 7.2f, if (isTot80c) COLOR_BLUE else COLOR_BLACK, isTot80c || right80c[i].second > 0L)

            canvas.drawRect(leftX + totalW - amtW, y, leftX + totalW, y + sub80cH, thinBorder)
            if (isTot80c) {
                drawSingleLineFitCenter(canvas, "अधिकतम 1.50L", leftX + totalW - amtW, y, amtW, sub80cH, 7.0f, COLOR_PURPLE, true)
            }
            y += sub80cH
        }

        drawStdRow("11A", "अधिकतम कटौती राशि 1.50 लाख तक (80C + 80CCC + 80CCD(1))", fmt(o.sec80cEligible), h = 11.5f, highlight = true, textColor = COLOR_BLUE)
        drawStdRow("11B", "(B) धारा 80CCD(2) नियोक्ता NPS: ₹${fmt(o.sec80ccd2EmployerNps)}   |   80CCD(1B) (अधिकतम 50,000): ₹${fmt(o.sec80ccd1bEligible)}", fmt(o.sec80ccd2EmployerNps + o.sec80ccd1bEligible), h = 11.5f)
        drawStdRow("11", "योग 11 (A + B)", fmt(o.totalSection11AB), h = 11.5f, highlight = true, textColor = COLOR_BLUE)

        // S.N. 12 Other Chapter VI-A (items 1..10 paired cleanly in 5 rows)
        val hdr12H = 11f
        canvas.drawRect(leftX, y, leftX + totalW, y + hdr12H, bgPaint)
        canvas.drawRect(leftX, y, leftX + snW, y + hdr12H, thinBorder)
        drawSingleLineFitCenter(canvas, "12", leftX, y, snW, hdr12H, 7.6f, COLOR_BLACK, true)
        canvas.drawRect(leftX + snW, y, leftX + totalW - amtW, y + hdr12H, thinBorder)
        drawSingleLineFitLeft(canvas, "अन्य कटौतियाँ (Chapter VI-A : धारा 80D से 80EEB)", leftX + snW + 4f, y, totalW - snW - amtW - 8f, hdr12H, 7.6f, COLOR_PURPLE, true)
        canvas.drawRect(leftX + totalW - amtW, y, leftX + totalW, y + hdr12H, thinBorder)
        y += hdr12H

        val left12 = listOf(
            "1. धारा 80D चिकित्सा बीमा" to o.sec80dEligible,
            "2. धारा 80DD विकलांग आश्रित" to o.sec80ddEligible,
            "3. धारा 80DDB विशिष्ट रोग" to o.sec80ddbEligible,
            "4. धारा 80E शिक्षा ऋण ब्याज" to o.sec80eEligible,
            "5. धारा 80G दान (क 100%+ख 50%)" to o.sec80gEligible
        )
        val right12 = listOf(
            "6. धारा 80U शारीरिक असमर्थता" to o.sec80uEligible,
            "7. धारा 80TTA/80TTB बचत ब्याज" to o.sec80ttaTtbEligible,
            "8. धारा 80GGA वैज्ञानिक/विकास दान" to o.sec80ggaEligible,
            "9. धारा 80EEA व अन्य" to o.sec80eeaOtherEligible,
            "10. धारा 80EEB इलेक्ट्रिक वाहन" to o.sec80eebEligible
        )
        val sub12H = 10.8f
        for (i in 0 until 5) {
            if (i % 2 == 1) canvas.drawRect(leftX + snW, y, leftX + totalW - amtW, y + sub12H, zebraBg)
            canvas.drawRect(leftX, y, leftX + snW, y + sub12H, thinBorder)
            val lX = leftX + snW
            val rX = lX + pairW
            canvas.drawRect(lX, y, lX + pairLabelW, y + sub12H, thinBorder)
            canvas.drawRect(lX + pairLabelW, y, rX, y + sub12H, thinBorder)
            drawSingleLineFitLeft(canvas, left12[i].first, lX + 3f, y, pairLabelW - 5f, sub12H, 7.1f, COLOR_NAVY, false)
            drawSingleLineFitRight(canvas, fmt(left12[i].second), lX + pairLabelW + 2f, y, pairAmtW - 5f, sub12H, 7.2f, COLOR_BLACK, left12[i].second > 0L)

            canvas.drawRect(rX, y, rX + pairLabelW, y + sub12H, thinBorder)
            canvas.drawRect(rX + pairLabelW, y, leftX + totalW - amtW, y + sub12H, thinBorder)
            drawSingleLineFitLeft(canvas, right12[i].first, rX + 3f, y, pairLabelW - 5f, sub12H, 7.1f, COLOR_NAVY, false)
            drawSingleLineFitRight(canvas, fmt(right12[i].second), rX + pairLabelW + 2f, y, pairAmtW - 5f, sub12H, 7.2f, COLOR_BLACK, right12[i].second > 0L)

            canvas.drawRect(leftX + totalW - amtW, y, leftX + totalW, y + sub12H, thinBorder)
            y += sub12H
        }
        drawStdRow("12", "कुल योग 12 (1 से 10 तक)", fmt(o.totalSection12Chapter6A), h = 11.5f, highlight = true, textColor = COLOR_BLUE)
        drawStdRow("13", "कुल कटौती (11 + 12)", fmt(o.totalChapter6ADeductions), h = 11.5f, highlight = true, textColor = COLOR_BLUE)
        drawStdRow("14", "कर योग्य आय (10 - 13)", fmt(o.taxableIncomeRaw), h = 11.5f, highlight = true, textColor = COLOR_MAROON)
        drawStdRow("15", "कुल आय की राशि को सम्पूर्ण करना (दस के गुणांक में) धारा 288A", fmt(o.roundedTaxableIncome288A), h = 12f, highlight = true, textColor = COLOR_MAROON)

        // S.N. 16..18 Old Regime Slabs & Computation
        val exL = fmt(o.basicExemptionLimit)
        drawStdRow("16", "पुरानी आयकर स्लैब — ${o.ageCategory.labelHi} (Up to ₹$exL : 0%)", "0", h = 11f, highlight = true, textColor = COLOR_PURPLE)
        val slab2Label = if (o.basicExemptionLimit < 500_000L) "₹${fmt(o.basicExemptionLimit + 1L)} से ₹5,00,000 (5%)" else "₹5,00,000 तक (अति-वरिष्ठ 0%)"
        drawStdRow("16(b)", slab2Label, fmt(o.slab5PercentTax), h = 11f)
        drawStdRow("16(c)", "₹5,00,001 से ₹10,00,000 (20%)   |   ₹10,00,000 से अधिक (30%): ₹${fmt(o.slab30PercentTax)}", fmt(o.slab20PercentTax + o.slab30PercentTax), h = 11f, zebra = true)
        drawStdRow("(1)", "योग आयकर (Slabs Total)", fmt(o.totalSlabTax), h = 11.5f, highlight = true, textColor = COLOR_MAROON)
        drawStdRow("(2)", "छूट धारा 87(A) (5 लाख तक कर योग्य आय पर अधिकतम ₹12,500/-)", fmt(o.rebate87A), h = 11f)
        drawStdRow("(3)", "शेष आयकर (1 - 2)", fmt(o.balanceTax), h = 11.5f, highlight = true, textColor = COLOR_MAROON)
        drawStdRow("(4)", "शिक्षा एवं चिकित्सा उपकर ${config.cessPercent}% (आयकर पर)", fmt(o.cess4Percent), h = 11f)
        drawStdRow("16", "कुल आयकर (3 + 4)", fmt(o.totalTaxWithCess), h = 11.5f, highlight = true, textColor = COLOR_MAROON)
        drawStdRow("17", "घटाइये :- राहत धारा 89 के तहत", fmt(o.reliefSec89), h = 11f)
        drawStdRow("18", "कुल शेष आयकर (Total Tax Liability)", fmt(o.totalTaxLiability), h = 12f, highlight = true, textColor = COLOR_MAROON)

        // S.N. 19 TDS Breakdown 5 columns + Total (Excel COMPUTATION Row 68-69; sums to totalW = 559f)
        val tdsHdrH = 16f
        val tdsValH = 13.5f
        val tdsColsW = floatArrayOf(snW, 91f, 94f, 88f, 88f, 94f, amtW)
        val tdsHeaders = listOf("19", "सितम्बर तक\nकुल TDS", "अक्टू–दिसम्बर\nकुल TDS", "जनवरी\n${config.endYear} TDS", "फरवरी\n${config.endYear} TDS", "अन्य बिल /\nअग्रिम TDS", "कुलयोग\nकॉलम 19")
        val tdsVals = listOf("TDS", fmt(o.tdsUptoSep), fmt(o.tdsOctToDec), fmt(o.tdsJan), fmt(o.tdsFeb), fmt(o.tdsOtherBillsAndAdvance), fmt(o.totalTaxDeposited))
        canvas.drawRect(leftX, y, leftX + totalW, y + tdsHdrH, bgPaint)
        var tx = leftX
        tdsColsW.forEachIndexed { idx, w ->
            canvas.drawRect(tx, y, tx + w, y + tdsHdrH, thinBorder)
            drawMultilineCenter(canvas, tdsHeaders[idx], tx + 2f, y, w - 4f, tdsHdrH, 6.7f, COLOR_NAVY, bold = true)
            tx += w
        }
        y += tdsHdrH
        tx = leftX
        tdsColsW.forEachIndexed { idx, w ->
            canvas.drawRect(tx, y, tx + w, y + tdsValH, thinBorder)
            val col = if (idx == 6) COLOR_TAX_BLUE else COLOR_BLACK
            drawSingleLineFitCenter(canvas, tdsVals[idx], tx, y, w, tdsValH, 7.8f, col, idx == 0 || idx == 6)
            tx += w
        }
        y += tdsValH

        // Final Payable / Refundable Row (Red if Payable, Green if Refundable/Nil)
        val payH = 18f
        val isPayable = o.payableOrRefundable > 0L
        val finalRowBg = Paint().apply {
            color = if (isPayable) COLOR_PAY_BG else COLOR_REFUND_BG
            style = Paint.Style.FILL
        }
        val finalTextColor = if (isPayable) COLOR_MAROON else COLOR_GREEN
        canvas.drawRect(leftX, y, leftX + totalW, y + payH, finalRowBg)
        canvas.drawRect(leftX, y, leftX + totalW - amtW, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, "${o.payableLabel} (Old Tax Regime)", leftX + 6f, y, (totalW - amtW) - 12f, payH, 9.4f, finalTextColor, true)
        canvas.drawRect(leftX + totalW - amtW, y, leftX + totalW, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, fmt(o.payableOrRefundable), leftX + totalW - amtW + 4f, y, amtW - 8f, payH, 9.8f, finalTextColor, true)
        y += payH

        canvas.drawRect(leftX, tableTop, leftX + totalW, y, thickBorder)

        val sigY = y + 26f
        drawSingleLineFitCenter(canvas, "Signature of Employee", leftX, sigY, totalW * 0.5f, 11f, 9.0f, COLOR_LINK_BLUE, true)
        drawSingleLineFitCenter(canvas, "(${m.employeeName})", leftX, sigY + 11f, totalW * 0.5f, 11f, 8.2f, COLOR_BLACK, true)

        drawSingleLineFitCenter(canvas, "Signature of DDO", leftX + totalW * 0.5f, sigY, totalW * 0.5f, 11f, 9.0f, COLOR_LINK_BLUE, true)
        drawSingleLineFitCenter(canvas, "(${m.ddoName})", leftX + totalW * 0.5f, sigY + 11f, totalW * 0.5f, 11f, 8.2f, COLOR_BLACK, true)

        val discTop = sigY + 25f
        val discH = 26f
        canvas.drawRect(leftX, discTop, leftX + totalW, discTop + discH, bgPaint)
        canvas.drawRect(leftX, discTop, leftX + totalW, discTop + discH, thinBorder)
        drawMultilineCenter(
            canvas,
            "यह गणना पत्रक राजस्थान के शिक्षकों की उपयोगिता के लिए तैयार किया गया है। संकलन एवं गणना में पूर्ण सावधानी रखी गई है। फिर भी त्रुटि / किसी भी प्रकार की विभिन्नता की स्थिति में आयकर विभाग के नियम ही मान्य हैं।",
            leftX + 6f,
            discTop,
            totalW - 12f,
            discH,
            7.4f,
            COLOR_BLACK,
            bold = true
        )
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
