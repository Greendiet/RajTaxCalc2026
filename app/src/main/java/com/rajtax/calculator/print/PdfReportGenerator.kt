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
import com.rajtax.calculator.model.TaxComputationResult
import java.io.OutputStream

object PdfReportGenerator {

    // PostScript points (1/72 inch): A4 = 595 x 842 pt
    const val A4_SHORT = 595
    const val A4_LONG = 842

    private const val COLOR_NAVY = 0xFF0F254D.toInt()
    private const val COLOR_BLUE = 0xFF0B4DB3.toInt()
    private const val COLOR_LINK_BLUE = 0xFF1D4ED8.toInt()
    private const val COLOR_TAX_BLUE = 0xFF0369A1.toInt()
    private const val COLOR_MAROON = 0xFFB91C1C.toInt()
    private const val COLOR_PURPLE = 0xFF5B21B6.toInt()
    private const val COLOR_GREEN = 0xFF047857.toInt()
    private const val COLOR_BLACK = 0xFF0F172A.toInt()
    private const val COLOR_HDR_BG = 0xFFE6EEF9.toInt()
    private const val COLOR_ZEBRA_BG = 0xFFF8FAFC.toInt()
    private const val COLOR_SPECIAL_BG = 0xFFFFFBEB.toInt()
    private const val COLOR_SUBTOTAL_BG = 0xFFF1F5FD.toInt()
    private const val COLOR_PAY_BG = 0xFFFEE2E2.toInt()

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
        config: BudgetConfig = BudgetConfig.default()
    ) {
        val doc = PdfDocument()

        val p1Info = PdfDocument.PageInfo.Builder(A4_LONG, A4_SHORT, 1).create()
        val p1 = doc.startPage(p1Info)
        drawGa55aPage(p1.canvas, bundle, config)
        doc.finishPage(p1)

        val p2Info = PdfDocument.PageInfo.Builder(A4_SHORT, A4_LONG, 2).create()
        val p2 = doc.startPage(p2Info)
        drawTaxNewRegimePage(p2.canvas, bundle, tax, config)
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

        // Title
        val officePaint = textPaint(13f, COLOR_MAROON, bold = true, align = Paint.Align.CENTER)
        canvas.drawText("Office of the ${m.officeName}", leftX + usableW / 2f, 22f, officePaint)

        val subPaint = textPaint(10f, COLOR_NAVY, bold = true, align = Paint.Align.CENTER)
        canvas.drawText("Salary and Deduction Detail for FY : ${config.fyLabel}", leftX + usableW / 2f, 35f, subPaint)

        // Employee Info Header (Rows 5 & 6)
        val lblP = textPaint(8.8f, COLOR_BLACK, bold = true, align = Paint.Align.RIGHT)
        val valP = textPaint(8.8f, COLOR_BLUE, bold = true, align = Paint.Align.LEFT)
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost

        val yRow1 = 47f
        val yRow2 = 58f
        canvas.drawText("Name :", leftX + 44f, yRow1, lblP)
        drawClippedLeft(canvas, m.employeeName, leftX + 48f, yRow1, 200f, valP)
        canvas.drawText("PAN :", leftX + 292f, yRow1, lblP)
        drawClippedLeft(canvas, m.pan, leftX + 296f, yRow1, 105f, valP)
        canvas.drawText("TAN :", leftX + 454f, yRow1, lblP)
        drawClippedLeft(canvas, m.officeTan, leftX + 458f, yRow1, 110f, valP)
        canvas.drawText("Bank A/c :", leftX + 634f, yRow1, lblP)
        drawClippedLeft(canvas, m.bankAccount, leftX + 638f, yRow1, 165f, valP)

        canvas.drawText("Post :", leftX + 44f, yRow2, lblP)
        drawClippedLeft(canvas, postFull, leftX + 48f, yRow2, 200f, valP)
        canvas.drawText("SI No :", leftX + 292f, yRow2, lblP)
        drawClippedLeft(canvas, m.siNumber, leftX + 296f, yRow2, 105f, valP)
        canvas.drawText("GPF No :", leftX + 454f, yRow2, lblP)
        drawClippedLeft(canvas, m.gpfNumber, leftX + 458f, yRow2, 110f, valP)
        canvas.drawText("Mobile No. :", leftX + 634f, yRow2, lblP)
        drawClippedLeft(canvas, m.mobileNo, leftX + 638f, yRow2, 165f, valP)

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
            val values = listOf(
                label,
                fmt(r.basicPay),
                fmt(r.da),
                fmt(r.hra),
                fmt(r.splPay),
                if (r.cca == 0L) "" else fmt(r.cca),
                fmt(r.washingAllow),
                fmt(r.rop),
                if (r.isSpecialRow && r.rowIndex == 15) fmt(r.bonus) else if (r.bonus == 0L) "" else fmt(r.bonus),
                if (r.otherAllowance == 0L) "" else fmt(r.otherAllowance),
                fmt(r.grossSalary),
                fmt(r.gpf),
                fmt(r.gpfLoan),
                fmt(r.si),
                fmt(r.siLoanInt),
                fmt(r.rghs),
                fmt(r.lic),
                fmt(r.groupInsurance),
                fmt(r.incomeTaxTds),
                if (r.hitkariNidhi == 0L) "" else fmt(r.hitkariNidhi),
                if (r.cmCoronaRelief == 0L) "" else fmt(r.cmCoronaRelief),
                if (r.cooperative == 0L) "" else fmt(r.cooperative),
                if (r.otherDeduction == 0L) "" else fmt(r.otherDeduction),
                fmt(r.totalDeduction),
                fmt(r.netPayment),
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
                    val fSz = if (idx == 0 && r.isSpecialRow) 6.7f else 7.3f
                    drawMultilineCenter(canvas, txt, curX, curY, w, rowH, fSz, color, bold)
                } else {
                    drawSingleLineFitCenter(canvas, txt, curX, curY, w, rowH, 7.8f, color, bold)
                }
                curX += w
            }
            curY += rowH
        }

        // TOTAL Row (Row 28) - vertical rotated totals matching reference PDF
        val totalValues = listOf(
            "TOTAL",
            fmt(rows.sumOf { it.basicPay }),
            fmt(rows.sumOf { it.da }),
            fmt(rows.sumOf { it.hra }),
            fmt(rows.sumOf { it.splPay }),
            fmt(rows.sumOf { it.cca }),
            fmt(rows.sumOf { it.washingAllow }),
            fmt(rows.sumOf { it.rop }),
            fmt(rows.sumOf { it.bonus }),
            fmt(rows.sumOf { it.otherAllowance }),
            fmt(rows.sumOf { it.grossSalary }),
            fmt(rows.sumOf { it.gpf }),
            fmt(rows.sumOf { it.gpfLoan }),
            fmt(rows.sumOf { it.si }),
            fmt(rows.sumOf { it.siLoanInt }),
            fmt(rows.sumOf { it.rghs }),
            fmt(rows.sumOf { it.lic }),
            fmt(rows.sumOf { it.groupInsurance }),
            fmt(rows.sumOf { it.incomeTaxTds }),
            fmt(rows.sumOf { it.hitkariNidhi }),
            fmt(rows.sumOf { it.cmCoronaRelief }),
            fmt(rows.sumOf { it.cooperative }),
            fmt(rows.sumOf { it.otherDeduction }),
            fmt(rows.sumOf { it.totalDeduction }),
            fmt(rows.sumOf { it.netPayment }),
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
                drawVerticalCenter(canvas, txt, curX, curY, w, totalRowH, 8.2f, color, bold = true)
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
        val sigTitleP = textPaint(9.5f, COLOR_LINK_BLUE, bold = true, align = Paint.Align.CENTER)
        val sigNameP = textPaint(8.5f, COLOR_NAVY, bold = true, align = Paint.Align.CENTER)
        val sigY = tableBottom + 42f
        canvas.drawText("Signature of Employee", leftX + 135f, sigY, sigTitleP)
        canvas.drawText("(${m.employeeName})", leftX + 135f, sigY + 11f, sigNameP)

        canvas.drawText("Signature of DDO", tableRight - 135f, sigY, sigTitleP)
        canvas.drawText("(${m.ddoName})", tableRight - 135f, sigY + 11f, sigNameP)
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
        val centerX = leftX + totalW / 2f

        val officeP = textPaint(12f, COLOR_MAROON, bold = true, align = Paint.Align.CENTER)
        val titleP = textPaint(14.5f, COLOR_PURPLE, bold = true, align = Paint.Align.CENTER)
        val subP = textPaint(11f, COLOR_GREEN, bold = true, align = Paint.Align.CENTER)

        canvas.drawText("Office of the ${m.officeName}", centerX, 22f, officeP)
        canvas.drawText("आयकर गणना प्रपत्र वित्तीय वर्ष : ${config.fyLabel}", centerX, 39f, titleP)
        canvas.drawText("New Tax Regime", centerX, 52f, subP)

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
                drawSingleLineFitLeft(canvas, r1Texts[idx], rx + 4f, y, w - 8f, r1H, 9.0f, r1Colors[idx], bold)
            } else {
                drawSingleLineFitCenter(canvas, r1Texts[idx], rx, y, w, r1H, 9.0f, r1Colors[idx], bold)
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

        // Final Payable Row (Red Highlight Color!)
        val payH = 22f
        canvas.drawRect(leftX, y, leftX + totalW, y + payH, payBg)
        canvas.drawRect(leftX, y, xAmt, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, t.payableLabel, leftX + 6f, y, (xAmt - leftX) - 12f, payH, 10.2f, COLOR_MAROON, bold = true)
        canvas.drawRect(xAmt, y, leftX + totalW, y + payH, thickBorder)
        drawSingleLineFitRight(canvas, fmt(t.payableOrRefundable), xAmt + 4f, y, colAmtW - 10f, payH, 10.5f, COLOR_MAROON, bold = true)
        y += payH

        // Outer border for clean sharp print framing
        canvas.drawRect(leftX, 59f, leftX + totalW, y, thickBorder)

        // Signatures (extra 42pt space above for pen signature / DDO stamp)
        val sigTitleP = textPaint(9.8f, COLOR_LINK_BLUE, bold = true, align = Paint.Align.CENTER)
        val sigNameP = textPaint(8.8f, COLOR_BLACK, bold = true, align = Paint.Align.CENTER)
        val sigY = y + 42f
        canvas.drawText("Signature of Employee", leftX + totalW * 0.25f, sigY, sigTitleP)
        canvas.drawText("(${m.employeeName})", leftX + totalW * 0.25f, sigY + 12f, sigNameP)

        canvas.drawText("Signature of DDO", leftX + totalW * 0.75f, sigY, sigTitleP)
        canvas.drawText("(${m.ddoName})", leftX + totalW * 0.75f, sigY + 12f, sigNameP)

        // Disclaimer box
        val discTop = sigY + 21f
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
            7.8f,
            COLOR_NAVY,
            bold = true
        )
    }

    private fun textPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
    }

    private fun drawClippedLeft(canvas: Canvas, text: String, x: Float, baselineY: Float, maxW: Float, paint: TextPaint) {
        val p = TextPaint(paint)
        while (p.measureText(text) > maxW && p.textSize > 5.5f) {
            p.textSize -= 0.4f
        }
        canvas.drawText(text, x, baselineY, p)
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
        val p = textPaint(maxSize, color, bold, Paint.Align.CENTER)
        while (p.measureText(text) > w - 3f && p.textSize > 4.6f) {
            p.textSize -= 0.3f
        }
        val fm = p.fontMetrics
        val baseY = y + h / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, x + w / 2f, baseY, p)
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
        val p = textPaint(maxSize, color, bold, Paint.Align.LEFT)
        while (p.measureText(text) > w && p.textSize > 5f) {
            p.textSize -= 0.3f
        }
        val fm = p.fontMetrics
        val baseY = y + h / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, x, baseY, p)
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
        val p = textPaint(maxSize, color, bold, Paint.Align.RIGHT)
        while (p.measureText(text) > w && p.textSize > 5f) {
            p.textSize -= 0.3f
        }
        val fm = p.fontMetrics
        val baseY = y + h / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, x + w, baseY, p)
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
