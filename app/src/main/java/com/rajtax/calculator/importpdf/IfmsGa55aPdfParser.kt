package com.rajtax.calculator.importpdf

import android.content.Context
import android.net.Uri
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.Ga55aHeadings
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ExtraIfmsBill(
    val monthDisplay: String,
    val billTypeLabel: String,
    val targetRowIndex: Int, // 18 (Other 1) or 19 (Other 2)
    val rowContribution: Ga55aRow
) {
    val grossAmount: Long get() = rowContribution.grossSalary
    val deductionAmount: Long get() = rowContribution.totalDeduction
    val netAmount: Long get() = rowContribution.netPayment
}

data class IfmsImportResult(
    val bundle: EmployeeProfileBundle,
    val parsedEntryCount: Int,
    val matchedTotalGross: Long,
    val matchedTotalDeduction: Long,
    val matchedTotalNet: Long,
    val pdfSummaryGross: Long? = null,
    val pdfSummaryDeduction: Long? = null,
    val pdfSummaryNet: Long? = null,
    val rowWarnings: List<String> = emptyList(),
    val infoNotes: List<String> = emptyList(),
    val missingMasterFields: List<String> = emptyList(),
    val customDeductionNotes: List<String> = emptyList(),
    val projectedMonthsCount: Int = 0,
    val extraOtherBills: List<ExtraIfmsBill> = emptyList(),
    val includeExtraOtherBills: Boolean = true
) {
    val effectivePdfSummaryGross: Long?
        get() = pdfSummaryGross?.let { sum ->
            if (!includeExtraOtherBills && extraOtherBills.isNotEmpty()) {
                (sum - extraOtherBills.sumOf { it.grossAmount }).coerceAtLeast(0L)
            } else {
                sum
            }
        }

    val effectivePdfSummaryDeduction: Long?
        get() = pdfSummaryDeduction?.let { sum ->
            if (!includeExtraOtherBills && extraOtherBills.isNotEmpty()) {
                (sum - extraOtherBills.sumOf { it.deductionAmount }).coerceAtLeast(0L)
            } else {
                sum
            }
        }

    val hasAnyWarning: Boolean
        get() = rowWarnings.isNotEmpty() ||
            (projectedMonthsCount == 0 && (
                (effectivePdfSummaryGross != null && effectivePdfSummaryGross != matchedTotalGross) ||
                    (effectivePdfSummaryDeduction != null && effectivePdfSummaryDeduction != matchedTotalDeduction)
                ))

    fun withExtraOtherBills(include: Boolean): IfmsImportResult {
        if (extraOtherBills.isEmpty()) return this

        val clearedMap = bundle.rows.associateBy { it.rowIndex }.toMutableMap()
        clearedMap[18] = Ga55aRow(rowIndex = 18, monthNum = null, label = "Other 1", isSpecialRow = true)
        clearedMap[19] = Ga55aRow(rowIndex = 19, monthNum = null, label = "Other 2", isSpecialRow = true)

        val extraNotes = mutableListOf<String>()
        if (include) {
            extraOtherBills.forEach { bill ->
                val target = clearedMap[bill.targetRowIndex]
                if (target != null) {
                    clearedMap[bill.targetRowIndex] = IfmsGa55aPdfParser.addRowValues(target, bill.rowContribution)
                    val targetTitle = target.label.replace("\n", " ")
                    extraNotes.add("${bill.monthDisplay} (${bill.billTypeLabel}) → '$targetTitle' रो में जोड़ा गया (₹${IndianFormat.format(bill.grossAmount)})")
                }
            }
        } else {
            val labels = extraOtherBills.joinToString(", ") { "${it.monthDisplay} (${it.billTypeLabel})" }
            extraNotes.add("वेतन से हटकर अतिरिक्त भुगतान ($labels) आपकी सहमति से नहीं जोड़ा गया।")
        }

        val updatedRows = (0..19).map { clearedMap[it]!! }
        val filteredInfo = infoNotes.filterNot {
            it.contains("→ 'Other ") || it.contains("अतिरिक्त भुगतान")
        } + extraNotes

        return copy(
            bundle = bundle.copy(rows = updatedRows),
            matchedTotalGross = updatedRows.sumOf { it.grossSalary },
            matchedTotalDeduction = updatedRows.sumOf { it.totalDeduction },
            matchedTotalNet = updatedRows.sumOf { it.netPayment },
            infoNotes = filteredInfo,
            includeExtraOtherBills = include
        )
    }

    fun missingRegularMonthLabels(): List<String> {
        return bundle.rows
            .filter { !it.isSpecialRow && it.grossSalary == 0L && it.totalDeduction == 0L }
            .map { it.label }
    }

    fun withProjectedMissingMonths(config: BudgetConfig = BudgetConfig.default()): IfmsImportResult {
        val missingIndices = bundle.rows
            .filter { !it.isSpecialRow && it.grossSalary == 0L && it.totalDeduction == 0L }
            .map { it.rowIndex }
            .toSet()
        if (missingIndices.isEmpty()) return this

        val drawnRegular = bundle.rows.filter { !it.isSpecialRow && (it.grossSalary > 0L || it.totalDeduction > 0L) }
        val lastDrawnRegularGpf = drawnRegular.lastOrNull()?.gpf ?: 0L
        val decMissing = 9 in missingIndices
        val projMaster = bundle.master.copy(
            hitkariNidhi = if (decMissing) true else bundle.master.hitkariNidhi
        )
        val systemRows = TaxCalculationEngine.generateGa55aRows(projMaster, emptyList(), config)
        val systemByIdx = systemRows.associateBy { it.rowIndex }

        val updatedRows = bundle.rows.map { row ->
            if (row.rowIndex in missingIndices) {
                val sys = systemByIdx[row.rowIndex] ?: row
                val projectedGpf = when {
                    lastDrawnRegularGpf > 0L -> maxOf(lastDrawnRegularGpf, sys.gpf)
                    drawnRegular.isNotEmpty() -> 0L
                    else -> sys.gpf
                }
                sys.copy(gpf = projectedGpf, billInfo = "")
            } else {
                row
            }
        }
        val missingLabels = bundle.rows.filter { it.rowIndex in missingIndices }.map { it.label }
        val updatedBundle = bundle.copy(master = projMaster, rows = updatedRows)
        val newGross = updatedRows.sumOf { it.grossSalary }
        val newDed = updatedRows.sumOf { it.totalDeduction }
        val newNet = updatedRows.sumOf { it.netPayment }

        return copy(
            bundle = updatedBundle,
            matchedTotalGross = newGross,
            matchedTotalDeduction = newDed,
            matchedTotalNet = newNet,
            projectedMonthsCount = missingIndices.size,
            infoNotes = infoNotes + "बाकी ${missingIndices.size} खाली माह (${missingLabels.joinToString(", ")}) सिस्टम के अनुसार ऑटो-बनाए गए हैं।"
        )
    }

    fun buildSummaryBannerText(): String {
        val sb = StringBuilder()
        val gSum = effectivePdfSummaryGross
        val dSum = effectivePdfSummaryDeduction
        if (projectedMonthsCount == 0 && (gSum != null || dSum != null)) {
            val gMatch = gSum == null || gSum == matchedTotalGross
            val dMatch = dSum == null || dSum == matchedTotalDeduction
            if (gMatch && dMatch) {
                sb.appendLine("✅ PDF कुल टोटल 100% मैच हुआ (Gross: ₹${IndianFormat.format(matchedTotalGross)}, Ded: ₹${IndianFormat.format(matchedTotalDeduction)}, Net: ₹${IndianFormat.format(matchedTotalNet)})")
            } else {
                sb.appendLine("⚠️ PDF के कुल योग से हल्का अंतर मिला — कृपया नीचे जाँचें:")
                gSum?.let {
                    if (it != matchedTotalGross) {
                        sb.appendLine("• Gross: PDF ₹${IndianFormat.format(it)} ≠ App ₹${IndianFormat.format(matchedTotalGross)}")
                    }
                }
                dSum?.let {
                    if (it != matchedTotalDeduction) {
                        sb.appendLine("• Deduction: PDF ₹${IndianFormat.format(it)} ≠ App ₹${IndianFormat.format(matchedTotalDeduction)}")
                    }
                }
            }
        }
        if (rowWarnings.isNotEmpty()) {
            sb.appendLine("⚠️ इन महीनों की एक बार जाँच करें:")
            rowWarnings.forEach { sb.appendLine("• $it") }
        }
        if (infoNotes.isNotEmpty()) {
            infoNotes.forEach { sb.appendLine("ℹ️ $it") }
        }
        if (customDeductionNotes.isNotEmpty()) {
            sb.appendLine("📝 Other Deduction में जोड़ा गया: ${customDeductionNotes.joinToString(", ")}")
        }
        if (missingMasterFields.isNotEmpty()) {
            sb.appendLine("📌 Master टैब में भरें (PDF में खाली थे): ${missingMasterFields.joinToString(", ")}")
        }
        return sb.toString().trim()
    }
}

data class PdfWordToken(
    val pageIndex: Int,
    val xStart: Float,
    val xEnd: Float,
    val y: Float,
    val text: String
) {
    val xCenter: Float get() = (xStart + xEnd) / 2f
}

object IfmsGa55aPdfParser {

    private val MONTH_MAP = mapOf(
        "march" to 3, "mar" to 3,
        "april" to 4, "apr" to 4,
        "may" to 5,
        "june" to 6, "jun" to 6,
        "july" to 7, "jul" to 7,
        "august" to 8, "aug" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "october" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12,
        "january" to 1, "jan" to 1,
        "february" to 2, "feb" to 2
    )

    private val MONTH_LABELS = mapOf(
        3 to "Mar/2026",
        4 to "Apr/2026",
        5 to "May/2026",
        6 to "Jun/2026",
        7 to "Jul/2026",
        8 to "Aug/2026",
        9 to "Sep/2026",
        10 to "Oct/2026",
        11 to "Nov/2026",
        12 to "Dec/2026",
        1 to "Jan/2027",
        2 to "Feb/2027"
    )

    fun parseFromUri(
        context: Context,
        uri: Uri,
        baseBundle: EmployeeProfileBundle? = null,
        config: BudgetConfig = BudgetConfig.default()
    ): IfmsImportResult {
        PDFBoxResourceLoader.init(context.applicationContext)
        val tokensByPage = mutableListOf<List<PdfWordToken>>()
        val pageWidths = mutableListOf<Float>()
        val rawTextBuilder = StringBuilder()

        context.contentResolver.openInputStream(uri)?.use { input ->
            PDDocument.load(input).use { doc ->
                val pageCount = doc.numberOfPages
                for (p in 0 until pageCount) {
                    val page = doc.getPage(p)
                    val mb = page.mediaBox
                    val rot = page.rotation
                    val effectiveW = if (rot == 90 || rot == 270) (mb?.height ?: 842f) else (mb?.width ?: 842f)
                    pageWidths.add(effectiveW)
                    val glyphs = mutableListOf<TextPosition>()
                    val collector = object : PDFTextStripper() {
                        init {
                            startPage = p + 1
                            endPage = p + 1
                            sortByPosition = true
                        }

                        override fun processTextPosition(text: TextPosition) {
                            val tm = text.textMatrix
                            val isDiagonalWatermark = tm != null && abs(tm.scaleX) > 0.1f && abs(tm.shearX) > 0.1f
                            val isHugeWatermark = text.fontSizeInPt > 22f
                            if (!isDiagonalWatermark && !isHugeWatermark && text.unicode.isNotBlank()) {
                                glyphs.add(text)
                            }
                            super.processTextPosition(text)
                        }
                    }
                    rawTextBuilder.append(collector.getText(doc)).append("\n")
                    tokensByPage.add(groupGlyphsToWords(p, glyphs))
                }
            }
        } ?: throw IllegalArgumentException("PDF फाइल खोली नहीं जा सकी।")

        val rawText = rawTextBuilder.toString()
        if (rawText.isBlank()) {
            throw IllegalArgumentException("इस PDF में पढ़ने योग्य टेक्स्ट नहीं मिला। कृपया IFMS 3.0 से डाउनलोड की गई असली GA55A PDF चुनें।")
        }

        return parsePositionedPages(tokensByPage, pageWidths, rawText, baseBundle, config)
    }

    /**
     * Groups raw glyphs stably by Y-line clusters first, then sorts by X within each line
     * and splits into clean word tokens using real space width.
     */
    private fun groupGlyphsToWords(pageIndex: Int, glyphs: List<TextPosition>): List<PdfWordToken> {
        if (glyphs.isEmpty()) return emptyList()
        val yOrdered = glyphs.filter { it.unicode.isNotBlank() }.sortedBy { it.yDirAdj }
        if (yOrdered.isEmpty()) return emptyList()

        val lines = mutableListOf<MutableList<TextPosition>>()
        var lineAnchorY = yOrdered[0].yDirAdj
        var curLine = mutableListOf<TextPosition>()
        for (g in yOrdered) {
            if (abs(g.yDirAdj - lineAnchorY) <= 2.4f) {
                curLine.add(g)
            } else {
                lines.add(curLine)
                curLine = mutableListOf(g)
                lineAnchorY = g.yDirAdj
            }
        }
        if (curLine.isNotEmpty()) lines.add(curLine)

        val words = mutableListOf<PdfWordToken>()
        for (line in lines) {
            val xOrdered = line.sortedBy { it.xDirAdj }
            var curText = StringBuilder()
            var curStartX = 0f
            var curEndX = 0f
            var curY = 0f
            var active = false

            for (g in xOrdered) {
                val ch = g.unicode
                val gx = g.xDirAdj
                val gy = g.yDirAdj
                val gw = g.widthDirAdj.coerceAtLeast(1f)
                val estSpace = if (g.widthOfSpace > 0.5f) g.widthOfSpace else (g.fontSizeInPt.coerceAtLeast(6f) * 0.25f)
                val splitGap = maxOf(estSpace * 0.45f, 1.8f)

                if (!active) {
                    active = true
                    curText = StringBuilder(ch)
                    curStartX = gx
                    curEndX = gx + gw
                    curY = gy
                } else if ((gx - curEndX) <= splitGap && (gx - curEndX) >= -2.5f) {
                    curText.append(ch)
                    curEndX = maxOf(curEndX, gx + gw)
                } else {
                    val txt = curText.toString().trim()
                    if (txt.isNotEmpty() && !txt.equals("RAJ", ignoreCase = true)) {
                        words.add(PdfWordToken(pageIndex, curStartX, curEndX, curY, txt))
                    }
                    curText = StringBuilder(ch)
                    curStartX = gx
                    curEndX = gx + gw
                    curY = gy
                }
            }
            if (active) {
                val txt = curText.toString().trim()
                if (txt.isNotEmpty() && !txt.equals("RAJ", ignoreCase = true)) {
                    words.add(PdfWordToken(pageIndex, curStartX, curEndX, curY, txt))
                }
            }
        }
        return words
    }

    private data class ColumnBounds(
        val billTypeX: Float,
        val billNoX: Float,
        val billDateX: Float,
        val allowancesX: Float,
        val grossX: Float,
        val deductionsX: Float,
        val totalDedX: Float,
        val netX: Float
    )

    fun parsePositionedPages(
        tokensByPage: List<List<PdfWordToken>>,
        pageWidths: List<Float>,
        rawText: String,
        baseBundle: EmployeeProfileBundle? = null,
        config: BudgetConfig = BudgetConfig.default()
    ): IfmsImportResult {
        val allLines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val officeName = extractHeaderValue(allLines, "Office Name")
            ?: extractHeaderValue(allLines, "Group Name")
            ?: baseBundle?.master?.officeName.orEmpty()
        val tan = extractHeaderValue(allLines, "TAN")
            ?: baseBundle?.master?.officeTan.orEmpty()
        val empName = extractHeaderValue(allLines, "Employee Name")
            ?: baseBundle?.master?.employeeName.orEmpty()
        val rawDesignation = extractHeaderValue(allLines, "Designation")
        val designation = cleanDesignation(rawDesignation)
            ?: baseBundle?.master?.employeePost.orEmpty()
        val rawPayScale = extractHeaderValue(allLines, "Pay Scale")
        val payLevel = normalizePayLevel(rawPayScale)
            ?: baseBundle?.master?.payLevel ?: "L-10"
        val gpfNo = extractHeaderValue(allLines, "GPF Number")
            ?: baseBundle?.master?.gpfNumber.orEmpty()
        val accountNo = extractHeaderValue(allLines, "Account No")
            ?: baseBundle?.master?.bankAccount.orEmpty()
        val pan = extractHeaderValue(allLines, "PAN")
            ?: baseBundle?.master?.pan.orEmpty()

        val (pdfSumGross, pdfSumDed, pdfSumNet) = extractPdfSummaryTotals(allLines)

        val firstWidth = pageWidths.firstOrNull() ?: 842f
        val colBounds = detectColumnBounds(tokensByPage.firstOrNull().orEmpty(), firstWidth)

        val parsedEntries = mutableListOf<ParsedIfmsEntry>()
        for (pIdx in tokensByPage.indices) {
            val pageTokens = tokensByPage[pIdx]
            parsedEntries.addAll(extractEntriesFromPageTokens(pageTokens, colBounds))
        }

        if (parsedEntries.isEmpty()) {
            return parseRawTextFallback(rawText, baseBundle, config)
        }

        return buildImportResult(
            officeName = officeName,
            tan = tan,
            empName = empName,
            designation = designation,
            payLevel = payLevel,
            gpfNo = gpfNo,
            accountNo = accountNo,
            pan = pan,
            parsedEntries = parsedEntries,
            baseBundle = baseBundle,
            pdfSummaryGross = pdfSumGross,
            pdfSummaryDeduction = pdfSumDed,
            pdfSummaryNet = pdfSumNet,
            config = config
        )
    }

    private fun extractPdfSummaryTotals(lines: List<String>): Triple<Long?, Long?, Long?> {
        var gross: Long? = null
        var ded: Long? = null
        var net: Long? = null
        val amtPat = Regex("""([\d,]+\.\d{2})""")
        for (line in lines) {
            if (line.contains("Total Allowances:", ignoreCase = true)) {
                val after = line.substringAfter("Total Allowances:", "")
                gross = amtPat.find(after)?.value?.replace(",", "")?.toDoubleOrNull()?.roundToLong() ?: gross
            }
            if (line.contains("Total Deductions:", ignoreCase = true)) {
                val after = line.substringAfter("Total Deductions:", "")
                ded = amtPat.find(after)?.value?.replace(",", "")?.toDoubleOrNull()?.roundToLong() ?: ded
            }
            if (line.contains("Total Net Amount", ignoreCase = true)) {
                val after = line.substringAfter("Total Net Amount", "")
                net = amtPat.find(after)?.value?.replace(",", "")?.toDoubleOrNull()?.roundToLong() ?: net
            }
        }
        return Triple(gross, ded, net)
    }

    private fun detectColumnBounds(tokens: List<PdfWordToken>, pageW: Float): ColumnBounds {
        val headerCandidate = tokens.firstOrNull {
            it.text.contains("Allowances", ignoreCase = true) &&
                !tokens.any { t -> abs(t.y - it.y) < 3f && t.text.equals("Total", ignoreCase = true) && t.xStart < it.xStart }
        }
        val hdrY = headerCandidate?.y
        val stopY = findTableStopY(tokens, hdrY?.plus(12f) ?: 0f)

        // Anchor directly to actual table body tokens (excluding summary totals at bottom of 1-page PDFs)
        val bodyTokens = tokens.filter { it.y > (hdrY?.plus(12f) ?: 0f) && it.y < stopY }
        val dateRegex = Regex("""^\d{2}/\d{2}/\d{2,4}$""")
        val dateTokens = bodyTokens.filter { dateRegex.matches(it.text.trim()) && it.xStart < pageW * 0.36f }
        val maxDateEndX = dateTokens.maxOfOrNull { it.xEnd }
        val minDateStartX = dateTokens.minOfOrNull { it.xStart }

        val basicTokens = bodyTokens.filter {
            (it.text.equals("Basic", ignoreCase = true) || it.text.equals("HRA", ignoreCase = true)) &&
                it.xStart in (pageW * 0.22f)..(pageW * 0.45f)
        }.ifEmpty {
            bodyTokens.filter {
                (it.text.equals("Bonus", ignoreCase = true) || it.text.equals("DA", ignoreCase = true)) &&
                    it.xStart in (pageW * 0.22f)..(pageW * 0.36f)
            }
        }
        val minAllowLabelX = basicTokens.minOfOrNull { it.xStart }

        val dedLabelTokens = bodyTokens.filter {
            (it.text.startsWith("GPF", ignoreCase = true) ||
                it.text.equals("SIP", ignoreCase = true) ||
                it.text.equals("SI", ignoreCase = true) ||
                it.text.equals("SIL", ignoreCase = true) ||
                it.text.equals("ITax", ignoreCase = true) ||
                it.text.equals("RGHS", ignoreCase = true) ||
                it.text.equals("LIC", ignoreCase = true) ||
                it.text.equals("GIS", ignoreCase = true) ||
                it.text.equals("NPS", ignoreCase = true)) &&
                it.xStart in (pageW * 0.50f)..(pageW * 0.78f)
        }
        val minDedLabelX = dedLabelTokens.minOfOrNull { it.xStart }

        val regBillTokens = bodyTokens.filter {
            (it.text.equals("Regular", ignoreCase = true) || it.text.equals("Salary", ignoreCase = true)) &&
                it.xStart in (pageW * 0.06f)..(pageW * 0.20f)
        }
        val minBillTypeX = regBillTokens.minOfOrNull { it.xStart }

        if (hdrY != null) {
            val hdrTokens = tokens.filter { abs(it.y - hdrY) <= 22f }
            val billHdrs = hdrTokens.filter { it.text.equals("Bill", ignoreCase = true) }.sortedBy { it.xStart }
            val billTypeHdr = billHdrs.getOrNull(0)?.xStart
                ?: hdrTokens.firstOrNull { it.text.equals("Type", ignoreCase = true) }?.xStart
            val billNoHdr = billHdrs.getOrNull(1)?.xStart
            val billDateHdr = billHdrs.getOrNull(2)?.xStart
                ?: hdrTokens.firstOrNull { it.text.equals("Date", ignoreCase = true) }?.xStart
            val grossHdr = hdrTokens.firstOrNull { it.text.equals("Gross", ignoreCase = true) }
            val grossAmountHdr = hdrTokens.firstOrNull { it.text.equals("Amount", ignoreCase = true) && it.xStart > pageW * 0.45f && it.xStart < pageW * 0.70f }
            val dedHdr = hdrTokens.firstOrNull { it.text.contains("Deductions", ignoreCase = true) && it.xStart < pageW * 0.78f }
            val totalDedHdr = hdrTokens.lastOrNull { it.text.equals("Total", ignoreCase = true) }
            val netHdr = hdrTokens.lastOrNull { it.text.equals("Net", ignoreCase = true) }

            val resolvedBillTypeX = minOf(
                minBillTypeX?.minus(6f) ?: Float.MAX_VALUE,
                (billTypeHdr ?: (pageW * 0.105f)) - 15f
            )
            val resolvedBillNoX = run {
                val billNoTokens = bodyTokens.filter {
                    Regex("""^\d{6,11}\*?$""").matches(it.text.trim()) &&
                        it.xStart in (pageW * 0.145f)..(pageW * 0.245f)
                }
                val minBillNoX = billNoTokens.minOfOrNull { it.xStart }
                when {
                    minBillNoX != null -> minBillNoX - 4f
                    else -> (billNoHdr ?: (pageW * 0.165f)) - 14f
                }
            }
            val resolvedBillDateX = minOf(
                minDateStartX?.minus(4f) ?: Float.MAX_VALUE,
                (billDateHdr ?: (pageW * 0.240f)) - 14f
            )
            val resolvedAllowancesX = when {
                minAllowLabelX != null -> minAllowLabelX - 4f
                maxDateEndX != null -> maxDateEndX + 4f
                else -> minOf(headerCandidate.xStart - 10f, resolvedBillDateX + 52f)
            }
            val grossStart = minOf(
                grossHdr?.xStart ?: Float.MAX_VALUE,
                grossAmountHdr?.xStart ?: Float.MAX_VALUE
            ).let { if (it == Float.MAX_VALUE) pageW * 0.560f else it }
            val grossEnd = maxOf(
                grossHdr?.xEnd ?: 0f,
                grossAmountHdr?.xEnd ?: 0f
            ).let { if (it == 0f) grossStart + 36f else it }

            val grossAmtTokens = bodyTokens.filter {
                Regex("""^-?[\d,]+\.\d{2}$""").matches(it.text.trim()) &&
                    it.xEnd >= (grossStart - 4f) &&
                    it.xEnd <= (grossEnd + 24f) &&
                    it.xCenter > (grossStart - 15f)
            }
            val minGrossAmtX = grossAmtTokens.minOfOrNull { it.xStart }
            val resolvedGrossX = if (minGrossAmtX != null) {
                minOf(grossStart - 3f, minGrossAmtX - 4f)
            } else {
                grossStart - 12f
            }

            val resolvedDeductionsX = run {
                val dedHdrBound = dedHdr?.let { maxOf(grossEnd + 6f, it.xStart - 18f) }
                when {
                    minDedLabelX != null && dedHdrBound != null -> minOf(minDedLabelX - 4f, dedHdrBound)
                    minDedLabelX != null -> minDedLabelX - 4f
                    dedHdrBound != null -> dedHdrBound
                    else -> maxOf(grossEnd + 6f, pageW * 0.605f)
                }
            }
            val resolvedNetX = run {
                val netAmtTokens = bodyTokens.filter {
                    Regex("""^-?[\d,]+\.\d{2}$""").matches(it.text.trim()) &&
                        it.xEnd >= ((netHdr?.xStart ?: (pageW * 0.915f)) - 4f)
                }
                val minNetAmtX = netAmtTokens.minOfOrNull { it.xStart }
                if (minNetAmtX != null) {
                    minOf(minNetAmtX - 4f, (netHdr?.xStart ?: (pageW * 0.915f)) - 6f)
                } else {
                    (netHdr?.xStart ?: (pageW * 0.915f)) - 10f
                }
            }
            val resolvedTotalDedX = run {
                val tdRefX = totalDedHdr?.xStart ?: (pageW * 0.858f)
                val tdAmtTokens = bodyTokens.filter {
                    Regex("""^-?[\d,]+\.\d{2}$""").matches(it.text.trim()) &&
                        it.xEnd >= (tdRefX - 4f) &&
                        it.xEnd < (resolvedNetX - 2f) &&
                        it.xStart > (pageW * 0.840f)
                }
                val minTdAmtX = tdAmtTokens.minOfOrNull { it.xStart }
                if (minTdAmtX != null) {
                    minOf(minTdAmtX - 4f, tdRefX - 4f)
                } else {
                    tdRefX - 5f
                }
            }

            return ColumnBounds(
                billTypeX = resolvedBillTypeX,
                billNoX = resolvedBillNoX,
                billDateX = resolvedBillDateX,
                allowancesX = resolvedAllowancesX,
                grossX = resolvedGrossX,
                deductionsX = resolvedDeductionsX,
                totalDedX = resolvedTotalDedX,
                netX = resolvedNetX
            )
        }

        return ColumnBounds(
            billTypeX = minBillTypeX?.minus(6f) ?: (pageW * 0.095f),
            billNoX = pageW * 0.155f,
            billDateX = minDateStartX?.minus(4f) ?: (pageW * 0.228f),
            allowancesX = minAllowLabelX?.minus(4f) ?: maxDateEndX?.plus(4f) ?: (pageW * 0.300f),
            grossX = pageW * 0.545f,
            deductionsX = minDedLabelX?.minus(4f) ?: (pageW * 0.605f),
            totalDedX = pageW * 0.840f,
            netX = pageW * 0.905f
        )
    }

    private fun findHeaderEndY(tokens: List<PdfWordToken>): Float {
        val colHdrEnd = tokens
            .filter {
                (it.text.equals("Pay", ignoreCase = true) ||
                    it.text.contains("--Allowances", ignoreCase = true) ||
                    it.text.equals("Gross", ignoreCase = true)) && it.y < 230f
            }
            .maxOfOrNull { it.y + 3f }
        if (colHdrEnd != null) return colHdrEnd

        return tokens
            .filter {
                it.y < 85f && (
                    it.text.contains("Financial", ignoreCase = true) ||
                        it.text.contains("Page", ignoreCase = true) ||
                        it.text.contains("GA55", ignoreCase = true) ||
                        Regex("""^20\d{2}-20\d{2}$""").matches(it.text.trim())
                    )
            }
            .maxOfOrNull { it.y + 5f } ?: 0f
    }

    private fun findTableStopY(tokens: List<PdfWordToken>, afterY: Float): Float {
        val stopTok = tokens
            .filter { it.y > afterY }
            .sortedBy { it.y }
            .firstOrNull { tok ->
                tok.text.startsWith("Total Allowances", ignoreCase = true) ||
                    (tok.text.startsWith("Total Deductions", ignoreCase = true) && tok.xStart < 450f) ||
                    (tok.text.startsWith("Allowances", ignoreCase = true) &&
                        tokens.any { t ->
                            abs(t.y - tok.y) < 3f &&
                                t.text.equals("Total", ignoreCase = true) &&
                                t.xStart < tok.xStart &&
                                t.xStart < 250f
                        }) ||
                    tok.text.startsWith("Note:", ignoreCase = true) ||
                    tok.text.startsWith("https://ifms", ignoreCase = true)
            }
        return stopTok?.y ?: Float.MAX_VALUE
    }

    private fun extractEntriesFromPageTokens(
        tokens: List<PdfWordToken>,
        bounds: ColumnBounds
    ): List<ParsedIfmsEntry> {
        if (tokens.isEmpty()) return emptyList()

        val headerEndY = findHeaderEndY(tokens)
        val stopY = findTableStopY(tokens, headerEndY)

        val monthStarts = tokens
            .filter {
                it.y > headerEndY &&
                    it.y < stopY &&
                    it.xStart < bounds.billTypeX &&
                    MONTH_MAP.containsKey(it.text.lowercase())
            }
            .sortedBy { it.y }

        if (monthStarts.isEmpty()) return emptyList()

        val amtRegex = Regex("""^-?[\d,]+\.\d{2}$""")
        val allGrossTokens = tokens
            .filter {
                it.y > headerEndY &&
                    it.y < stopY &&
                    it.xStart >= bounds.grossX &&
                    it.xStart < bounds.deductionsX &&
                    amtRegex.matches(it.text.trim())
            }
            .sortedBy { it.y }
        val allNetTokens = tokens
            .filter {
                it.y > headerEndY &&
                    it.y < stopY &&
                    it.xStart >= bounds.netX &&
                    amtRegex.matches(it.text.trim())
            }
            .sortedBy { it.y }

        // In IFMS GA55A PDFs, Month/Year is vertically centered inside tall multi-line rows while
        // Basic/DA/Gross/ITax/GPF/TotalDed/Net sit at the top line of each row. Anchor topY using
        // min(monthY, grossY, netY) so top-line entries are NEVER stolen by the row above.
        val rowTops = FloatArray(monthStarts.size)
        for (i in monthStarts.indices) {
            val mY = monthStarts[i].y
            val prevMonthY = if (i > 0) monthStarts[i - 1].y else headerEndY

            val rowGrossY = if (allGrossTokens.size == monthStarts.size) {
                allGrossTokens[i].y
            } else {
                allGrossTokens.lastOrNull { it.y > prevMonthY + 6f && it.y <= mY + 6f }?.y
            }
            val rowNetY = if (allNetTokens.size == monthStarts.size) {
                allNetTokens[i].y
            } else {
                allNetTokens.lastOrNull { it.y > prevMonthY + 6f && it.y <= mY + 6f }?.y
            }

            val anchorTop = minOf(mY, rowGrossY ?: mY, rowNetY ?: mY)
            var topY = anchorTop - 4.5f

            if (i == 0) {
                topY = maxOf(headerEndY, topY)
            } else {
                val minFloor = prevMonthY + 2f
                topY = maxOf(topY, minFloor)

                val gapTokens = tokens
                    .filter { it.y >= minFloor && it.y <= anchorTop + 0.5f && it.xStart >= bounds.billTypeX }
                    .sortedBy { it.y }
                val prevBeforeTop = gapTokens.lastOrNull { it.y < anchorTop - 3.5f }
                if (prevBeforeTop != null && prevBeforeTop.y >= topY) {
                    val firstCur = gapTokens.firstOrNull { it.y >= anchorTop - 3.5f }
                    if (firstCur != null) {
                        topY = (prevBeforeTop.y + firstCur.y) / 2f
                    }
                }
            }
            rowTops[i] = topY
        }

        val result = mutableListOf<ParsedIfmsEntry>()
        for (i in monthStarts.indices) {
            val mTok = monthStarts[i]
            val monthNum = MONTH_MAP[mTok.text.lowercase()] ?: continue
            val rowTopY = rowTops[i]
            val rowBotY = if (i + 1 < monthStarts.size) {
                rowTops[i + 1]
            } else {
                stopY - 1f
            }

            val rowTokens = tokens.filter { it.y >= rowTopY && it.y < rowBotY }
            val monthStr = joinTokensReadingOrder(rowTokens.filter { it.xStart < bounds.billTypeX })
            val billTypeStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billTypeX && it.xStart < bounds.billNoX })
            val billNoStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billNoX && it.xStart < bounds.billDateX })
            val billDateStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billDateX && it.xStart < bounds.allowancesX })
            val allowancesTokens = rowTokens.filter { it.xStart >= bounds.allowancesX && it.xStart < bounds.grossX }
            val grossTokens = rowTokens.filter { it.xStart >= bounds.grossX && it.xStart < bounds.deductionsX }
            val deductionsTokens = rowTokens.filter { it.xStart >= bounds.deductionsX && it.xStart < bounds.totalDedX }
            val totalDedTokens = rowTokens.filter { it.xStart >= bounds.totalDedX && it.xStart < bounds.netX }

            val pdfRowGross = parseSingleAmount(grossTokens)
            val pdfRowTotalDed = parseSingleAmount(totalDedTokens)
            val isProjectedBill = billNoStr.trim().startsWith("-") && billDateStr.isBlank()

            val (billKind, isRegular) = classifyBillType(billTypeStr)
            val billInfo = formatBillInfoFromCols(billNoStr, billDateStr)
            val allowancePairs = extractSubColumnPairs(allowancesTokens, bounds.allowancesX, bounds.grossX)
            val deductionPairs = extractSubColumnPairs(deductionsTokens, bounds.deductionsX, bounds.totalDedX)

            result.add(
                mapToParsedEntry(
                    monthNum = monthNum,
                    monthDisplay = monthStr.ifBlank { MONTH_LABELS[monthNum] ?: "" },
                    isRegular = isRegular,
                    billKind = billKind,
                    rawBillType = billTypeStr.trim(),
                    billInfo = billInfo,
                    allowances = allowancePairs,
                    deductions = deductionPairs,
                    pdfRowGross = pdfRowGross,
                    pdfRowTotalDed = pdfRowTotalDed,
                    isProjectedBill = isProjectedBill
                )
            )
        }
        return result
    }

    private fun parseSingleAmount(tokens: List<PdfWordToken>): Long? {
        val amtRegex = Regex("""-?[\d,]+\.\d{2}""")
        val found = tokens.lastOrNull { amtRegex.matches(it.text.trim()) } ?: return null
        return found.text.replace(",", "").toDoubleOrNull()?.roundToLong()
    }

    private fun joinTokensReadingOrder(tokens: List<PdfWordToken>): String {
        return tokens
            .sortedWith(compareBy<PdfWordToken> { (it.y / 3f).roundToInt() }.thenBy { it.xStart })
            .joinToString(" ") { it.text }
            .trim()
    }

    /**
     * Splits an IFMS Allowances or Deductions column cleanly into Left & Right sub-columns
     * so two side-by-side items (e.g. GPF 2004 | RGHS, or SIP | dinesh choudhary 45.00)
     * never mix even when labels wrap across multiple lines.
     */
    private fun extractSubColumnPairs(
        tokens: List<PdfWordToken>,
        colStartX: Float,
        colEndX: Float
    ): List<Pair<String, Long>> {
        if (tokens.isEmpty()) return emptyList()
        val amtRegex = Regex("""^-?[\d,]+\.\d{2}$""")

        // Detect natural split X between Left and Right sub-columns using amount tokens
        val amtXPositions = tokens.filter { amtRegex.matches(it.text.trim()) }.map { it.xEnd }.sorted()
        val splitX = if (amtXPositions.size >= 2 && (amtXPositions.last() - amtXPositions.first()) > 70f) {
            // Right after the leftmost amount cluster
            val leftClusterMax = amtXPositions.filter { it <= amtXPositions.first() + 12f }.max()
            val rightMinLabel = tokens.filter { !amtRegex.matches(it.text.trim()) && it.xStart >= leftClusterMax - 1f }
                .minOfOrNull { it.xStart }
            if (rightMinLabel != null) (leftClusterMax + rightMinLabel) / 2f else (colStartX + colEndX) / 2f
        } else {
            colEndX + 10f // Only 1 sub-column in this cell
        }

        val leftTokens = tokens.filter { it.xCenter < splitX }
        val rightTokens = tokens.filter { it.xCenter >= splitX }

        return parseSingleSubColumn(leftTokens, amtRegex) + parseSingleSubColumn(rightTokens, amtRegex)
    }

    private fun parseSingleSubColumn(
        tokens: List<PdfWordToken>,
        amtRegex: Regex
    ): List<Pair<String, Long>> {
        if (tokens.isEmpty()) return emptyList()
        // Sort by Y lines cleanly (group tokens within 3pt vertically), then by X
        val ySorted = tokens.sortedBy { it.y }
        val lines = mutableListOf<MutableList<PdfWordToken>>()
        var anchorY = ySorted[0].y
        var cur = mutableListOf<PdfWordToken>()
        for (t in ySorted) {
            if (abs(t.y - anchorY) <= 3.2f) {
                cur.add(t)
            } else {
                lines.add(cur)
                cur = mutableListOf(t)
                anchorY = t.y
            }
        }
        if (cur.isNotEmpty()) lines.add(cur)

        val pairs = mutableListOf<Pair<String, Long>>()
        val pendingWords = mutableListOf<String>()

        for (lineIdx in lines.indices) {
            val line = lines[lineIdx]
            val ordered = line.sortedBy { it.xStart }
            val amtToken = ordered.lastOrNull { amtRegex.matches(it.text.trim()) }
            val textWords = ordered.filter { it != amtToken }.map { it.text.trim() }.filter { it.isNotEmpty() }

            if (amtToken != null) {
                pendingWords.addAll(textWords)
                val amt = amtToken.text.replace(",", "").toDoubleOrNull()?.roundToLong() ?: 0L
                val lbl = pendingWords.joinToString(" ").trim()
                pendingWords.clear()
                if (lbl.isNotEmpty() || amt != 0L) {
                    pairs.add(lbl to amt)
                }
            } else if (textWords.isNotEmpty()) {
                // Keep wrapped continuation lines (e.g. DINESH 45.00 -> CHOUDHAR / Y ILD / DEDUCTION)
                // attached to pairs.last() when the next amount line already has its own label.
                val nextAmtLineWords = (lineIdx + 1 until lines.size)
                    .asSequence()
                    .map { j ->
                        val o = lines[j].sortedBy { it.xStart }
                        val a = o.lastOrNull { amtRegex.matches(it.text.trim()) }
                        a to o.filter { it != a }.map { it.text.trim() }.filter { it.isNotEmpty() }
                    }
                    .firstOrNull { it.first != null }

                val attachToPrevious = pairs.isNotEmpty() && (nextAmtLineWords == null || nextAmtLineWords.second.isNotEmpty())
                if (attachToPrevious) {
                    val last = pairs.removeAt(pairs.lastIndex)
                    val joined = "${last.first} ${textWords.joinToString(" ")}".trim()
                    pairs.add(joined to last.second)
                } else {
                    pendingWords.addAll(textWords)
                }
            }
        }
        return pairs
    }

    private fun classifyBillType(billTypeRaw: String): Pair<BillKind, Boolean> {
        val bt = billTypeRaw.trim()
        return when {
            bt.contains("Regular", ignoreCase = true) -> BillKind.REGULAR to true
            bt.contains("Surrender", ignoreCase = true) && bt.contains("Arrear", ignoreCase = true) -> BillKind.SURRENDER_ARREAR to false
            bt.contains("Surrender", ignoreCase = true) || bt.contains("Encash", ignoreCase = true) -> BillKind.SURRENDER to false
            bt.contains("Bonus", ignoreCase = true) -> BillKind.BONUS to false
            Regex("""\bD\.?A\.?\b""", RegexOption.IGNORE_CASE).containsMatchIn(bt) -> BillKind.DA_ARREAR to false
            bt.contains("Fixation", ignoreCase = true) ||
                bt.contains("Arrear", ignoreCase = true) ||
                Regex("""\bACP\b""", RegexOption.IGNORE_CASE).containsMatchIn(bt) -> BillKind.SALARY_ARREAR to false
            bt.isBlank() -> BillKind.REGULAR to true
            else -> BillKind.OTHER to false
        }
    }

    private fun formatBillInfoFromCols(billNoStr: String, billDateStr: String): String {
        val ids = billNoStr.split(Regex("""\s+""")).filter { it.isNotBlank() }
        val dates = Regex("""\d{2}/\d{2}/\d{2,4}""").findAll(billDateStr).map { it.value }.toList()
        if (dates.isEmpty() && ids.size == 1 && ids[0].startsWith("-")) {
            return ""
        }
        val billNo = ids.getOrNull(0)?.trimEnd('*')
        val tvNo = ids.getOrNull(1)
        val billDate = dates.getOrNull(0)
        val tvDate = dates.getOrNull(1)

        return buildString {
            if (!billNo.isNullOrBlank()) {
                append(billNo)
                if (!billDate.isNullOrBlank()) append("-$billDate")
            }
            if (!tvNo.isNullOrBlank()) {
                if (isNotEmpty()) append(" / ")
                append("TV:$tvNo")
                if (!tvDate.isNullOrBlank()) append("-$tvDate")
            }
        }
    }

    private fun mapToParsedEntry(
        monthNum: Int,
        monthDisplay: String,
        isRegular: Boolean,
        billKind: BillKind,
        rawBillType: String = "",
        billInfo: String,
        allowances: List<Pair<String, Long>>,
        deductions: List<Pair<String, Long>>,
        pdfRowGross: Long? = null,
        pdfRowTotalDed: Long? = null,
        isProjectedBill: Boolean = false
    ): ParsedIfmsEntry {
        var basic = 0L
        var da = 0L
        var hra = 0L
        var splPay = 0L
        var cca = 0L
        var washing = 0L
        var rop = 0L
        var bonus = 0L
        var otherAllow = 0L

        var gpf = 0L
        var gpfLoan = 0L
        var si = 0L
        var siLoanInt = 0L
        var rghs = 0L
        var lic = 0L
        var gis = 0L
        var tds = 0L
        var hitkari = 0L
        var cmCorona = 0L
        var coop = 0L
        var otherDed = 0L
        val customLabels = mutableListOf<String>()

        allowances.forEach { (rawLbl, amt) ->
            val lbl = rawLbl.lowercase()
            when {
                lbl.contains("basic") -> basic += amt
                lbl == "da" || lbl.contains("dearness") -> da += amt
                lbl.contains("hra") || lbl.contains("house rent") -> hra += amt
                lbl.contains("spl") || lbl.contains("special") -> splPay += amt
                lbl.contains("cca") -> cca += amt
                lbl.contains("wash") -> washing += amt
                lbl.contains("rop") -> rop += amt
                lbl.contains("bonus") -> bonus += amt
                else -> otherAllow += amt
            }
        }

        deductions.forEach { (rawLbl, amt) ->
            val lbl = rawLbl.lowercase().trim()
            when {
                lbl == "gpfl" || lbl == "gpf-l" || (lbl.contains("gpf") && lbl.contains("loan")) -> gpfLoan += amt
                lbl.contains("gpf") -> gpf += amt
                lbl == "sil" || lbl == "si loan" || ((lbl.contains("si") || lbl.contains("state insurance")) && lbl.contains("loan")) -> siLoanInt += amt
                lbl == "si" || lbl == "sip" || lbl.contains("state insurance") -> si += amt
                lbl.contains("rghs") -> rghs += amt
                Regex("""\blic\w*""").containsMatchIn(lbl) || lbl.contains("life ins") -> lic += amt
                lbl.contains("gis") || lbl.contains("group ins") -> gis += amt
                lbl == "itax" || lbl == "it" || lbl.contains("i.tax") || lbl.contains("income tax") || lbl.contains("tds") -> tds += amt
                lbl == "hkn" || lbl.contains("hitkari") -> hitkari += amt
                lbl.contains("corona") || lbl.contains("cm relief") -> cmCorona += amt
                lbl.contains("coop") || lbl.contains("co-op") -> coop += amt
                else -> {
                    otherDed += amt
                    if (rawLbl.isNotBlank()) customLabels.add("$rawLbl (₹${IndianFormat.format(amt)})")
                }
            }
        }

        return ParsedIfmsEntry(
            monthNum = monthNum,
            monthDisplay = monthDisplay,
            isRegularSalary = isRegular,
            billKind = billKind,
            rawBillType = rawBillType,
            billInfo = billInfo,
            basicPay = basic,
            da = da,
            hra = hra,
            splPay = splPay,
            cca = cca,
            washingAllow = washing,
            rop = rop,
            bonus = bonus,
            otherAllowance = otherAllow,
            gpf = gpf,
            gpfLoan = gpfLoan,
            si = si,
            siLoanInt = siLoanInt,
            rghs = rghs,
            lic = lic,
            groupInsurance = gis,
            incomeTaxTds = tds,
            hitkariNidhi = hitkari,
            cmCoronaRelief = cmCorona,
            cooperative = coop,
            otherDeduction = otherDed,
            customDedLabels = customLabels,
            pdfRowGross = pdfRowGross,
            pdfRowTotalDed = pdfRowTotalDed,
            isProjectedBill = isProjectedBill
        )
    }

    private fun buildImportResult(
        officeName: String,
        tan: String,
        empName: String,
        designation: String,
        payLevel: String,
        gpfNo: String,
        accountNo: String,
        pan: String,
        parsedEntries: List<ParsedIfmsEntry>,
        baseBundle: EmployeeProfileBundle?,
        pdfSummaryGross: Long? = null,
        pdfSummaryDeduction: Long? = null,
        pdfSummaryNet: Long? = null,
        config: BudgetConfig = BudgetConfig.default()
    ): IfmsImportResult {
        val monthLabels = config.monthDefs().toMap()
        val rowMap = linkedMapOf<Int, Ga55aRow>()
        val monthOrder = listOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 1, 2)
        monthOrder.forEachIndexed { idx, mNum ->
            rowMap[idx] = Ga55aRow(
                rowIndex = idx,
                monthNum = mNum,
                label = monthLabels[mNum] ?: MONTH_LABELS[mNum] ?: ""
            )
        }

        val specialDefaults = listOf(
            12 to config.daArrear1To4Label(),
            13 to config.daArrear7To10Label(),
            14 to config.surrenderLabel(),
            15 to config.bonusLabel(),
            16 to "Surrender Arrear",
            17 to "Salary Arrear",
            18 to "Other 1",
            19 to "Other 2"
        )
        specialDefaults.forEach { (idx, lbl) ->
            rowMap[idx] = Ga55aRow(
                rowIndex = idx,
                monthNum = null,
                label = lbl,
                isSpecialRow = true
            )
        }

        val customNotes = mutableListOf<String>()
        val rowWarnings = mutableListOf<String>()
        val infoNotes = mutableListOf<String>()
        val projectedMonths = mutableListOf<String>()
        val extraOtherBills = mutableListOf<ExtraIfmsBill>()
        var daArrearSlotUsed1 = false
        var daArrearSlotUsed2 = false
        var other1Used = false

        parsedEntries.forEach { entry ->
            if (entry.customDedLabels.isNotEmpty()) {
                customNotes.addAll(entry.customDedLabels)
            }
            if (entry.isProjectedBill) {
                projectedMonths.add(entry.monthDisplay)
            }

            val parsedGross = entry.basicPay + entry.da + entry.hra + entry.splPay +
                entry.cca + entry.washingAllow + entry.rop + entry.bonus + entry.otherAllowance
            val parsedDed = entry.gpf + entry.gpfLoan + entry.si + entry.siLoanInt +
                entry.rghs + entry.lic + entry.groupInsurance + entry.incomeTaxTds +
                entry.hitkariNidhi + entry.cmCoronaRelief + entry.cooperative + entry.otherDeduction

            if (entry.pdfRowGross != null && entry.pdfRowGross != parsedGross) {
                rowWarnings.add("${entry.monthDisplay} Gross: PDF ₹${IndianFormat.format(entry.pdfRowGross)} ≠ पढ़ा गया ₹${IndianFormat.format(parsedGross)}")
            }
            if (entry.pdfRowTotalDed != null && entry.pdfRowTotalDed != parsedDed) {
                rowWarnings.add("${entry.monthDisplay} Deduction: PDF ₹${IndianFormat.format(entry.pdfRowTotalDed)} ≠ पढ़ा गया ₹${IndianFormat.format(parsedDed)}")
            }

            if (entry.isRegularSalary) {
                val idx = monthOrder.indexOf(entry.monthNum)
                if (idx >= 0) {
                    rowMap[idx] = mergeIntoRow(rowMap[idx]!!, entry)
                }
            } else {
                val isExtraNonSalary = entry.billKind == BillKind.SALARY_ARREAR || entry.billKind == BillKind.OTHER
                val targetIdx = when (entry.billKind) {
                    BillKind.DA_ARREAR -> {
                        if (!daArrearSlotUsed1 && entry.monthNum in listOf(3, 4, 5, 6)) {
                            daArrearSlotUsed1 = true
                            12
                        } else if (!daArrearSlotUsed2) {
                            daArrearSlotUsed2 = true
                            13
                        } else if (!daArrearSlotUsed1) {
                            daArrearSlotUsed1 = true
                            12
                        } else if (!other1Used) {
                            other1Used = true
                            18
                        } else 19
                    }
                    BillKind.SURRENDER -> 14
                    BillKind.BONUS -> 15
                    BillKind.SURRENDER_ARREAR -> 16
                    BillKind.SALARY_ARREAR, BillKind.REGULAR, BillKind.OTHER -> {
                        if (!other1Used) {
                            other1Used = true
                            18
                        } else 19
                    }
                }
                val targetRow = rowMap[targetIdx]!!
                rowMap[targetIdx] = mergeIntoRow(targetRow, entry)
                val targetTitle = targetRow.label.replace("\n", " ")
                val billLabel = entry.rawBillType.ifBlank { entry.billKind.name.replace('_', ' ') }
                if (isExtraNonSalary) {
                    val contrib = mergeIntoRow(
                        Ga55aRow(rowIndex = targetIdx, monthNum = null, label = targetRow.label, isSpecialRow = true),
                        entry
                    )
                    extraOtherBills.add(
                        ExtraIfmsBill(
                            monthDisplay = entry.monthDisplay,
                            billTypeLabel = billLabel,
                            targetRowIndex = targetIdx,
                            rowContribution = contrib
                        )
                    )
                }
                infoNotes.add("${entry.monthDisplay} ($billLabel) → '$targetTitle' रो में जोड़ा गया (₹${IndianFormat.format(parsedGross)})")
            }
        }

        if (projectedMonths.isNotEmpty()) {
            infoNotes.add("${projectedMonths.joinToString(", ")} के बिल अभी अस्थायी/अनुमानित (-YYYYMM) हैं — भुगतान होने पर मिला लें।")
        }

        val finalRows = (0..19).map { rowMap[it]!! }

        val marchRow = finalRows[0]
        val marchBasic = marchRow.basicPay.takeIf { it > 0L }
            ?: finalRows.firstOrNull { !it.isSpecialRow && it.basicPay > 0L }?.basicPay
            ?: baseBundle?.master?.marchBasicPay ?: 0L

        val hraRefRow = finalRows.firstOrNull { !it.isSpecialRow && it.basicPay > 0L && it.hra > 0L } ?: marchRow
        val hraRate = if (hraRefRow.basicPay > 0L && hraRefRow.hra > 0L) {
            val pct = ((hraRefRow.hra.toDouble() / hraRefRow.basicPay.toDouble()) * 100.0).roundToInt()
            when {
                pct in 8..12 -> "10%"
                pct in 18..22 -> "20%"
                pct in 28..32 -> "30%"
                else -> "${pct}%"
            }
        } else if (marchBasic > 0L && marchRow.hra == 0L) {
            "NA"
        } else {
            baseBundle?.master?.hraRate ?: "10%"
        }

        val hasParsedSalary = parsedEntries.isNotEmpty()
        val siMonthly = finalRows.firstOrNull { !it.isSpecialRow && it.si > 0L }?.si
            ?: if (hasParsedSalary) 0L else (baseBundle?.master?.siMonthlyDeduction ?: 0L)
        val licMonthly = finalRows.firstOrNull { !it.isSpecialRow && it.lic > 0L }?.lic
            ?: if (hasParsedSalary) 0L else (baseBundle?.master?.licMonthly ?: 0L)
        val gisAmount = finalRows.firstOrNull { it.groupInsurance > 0L }?.groupInsurance
            ?: if (hasParsedSalary) 0L else (baseBundle?.master?.groupInsuranceAccidental ?: 0L)
        val ccaAmount = finalRows.firstOrNull { !it.isSpecialRow && it.cca > 0L }?.cca?.toString()
            ?: if (hasParsedSalary) "NA" else (baseBundle?.master?.ccaAmount ?: "NA")

        val julBasic = finalRows[4].basicPay
        val junBasic = finalRows[3].basicPay
        val janBasic = finalRows[10].basicPay
        val decBasic = finalRows[9].basicPay
        val incrementMonth = when {
            julBasic > junBasic && junBasic > 0L -> "July"
            janBasic > decBasic && decBasic > 0L -> "January"
            else -> baseBundle?.master?.incrementMonth ?: "July"
        }

        val updatedMaster = (baseBundle?.master ?: MasterData()).copy(
            officeName = officeName,
            officeTan = tan,
            employeeName = empName,
            employeePost = designation,
            payLevel = payLevel,
            pan = pan,
            bankAccount = accountNo,
            gpfNumber = gpfNo,
            siMonthlyDeduction = siMonthly,
            marchBasicPay = marchBasic,
            hraRate = hraRate,
            surrenderTaken = finalRows[14].grossSalary > 0L,
            licMonthly = licMonthly,
            groupInsuranceAccidental = gisAmount,
            bonusReceived = finalRows[15].bonus > 0L || finalRows[15].grossSalary > 0L,
            hitkariNidhi = finalRows.any { it.hitkariNidhi > 0L },
            incrementMonth = incrementMonth,
            ccaAmount = ccaAmount,
            importedFromPdf = true
        )

        val missingMaster = buildList {
            if (updatedMaster.pan.isBlank()) add("PAN")
            if (updatedMaster.bankAccount.isBlank()) add("Bank A/c")
            if (updatedMaster.officeTan.isBlank()) add("TAN")
            if (updatedMaster.ddoName.isBlank()) add("DDO Name")
            if (updatedMaster.siNumber.isBlank()) add("SI Number")
            if (updatedMaster.mobileNo.isBlank()) add("Mobile No")
        }

        val bundle = EmployeeProfileBundle(
            id = baseBundle?.id ?: 0L,
            master = updatedMaster,
            rows = finalRows,
            headings = baseBundle?.headings ?: Ga55aHeadings(),
            deductions = baseBundle?.deductions ?: IncomeDeductionInputs(),
            updatedAt = System.currentTimeMillis()
        )

        return IfmsImportResult(
            bundle = bundle,
            parsedEntryCount = parsedEntries.size,
            matchedTotalGross = finalRows.sumOf { it.grossSalary },
            matchedTotalDeduction = finalRows.sumOf { it.totalDeduction },
            matchedTotalNet = finalRows.sumOf { it.netPayment },
            pdfSummaryGross = pdfSummaryGross,
            pdfSummaryDeduction = pdfSummaryDeduction,
            pdfSummaryNet = pdfSummaryNet,
            rowWarnings = rowWarnings,
            infoNotes = infoNotes,
            missingMasterFields = missingMaster,
            customDeductionNotes = customNotes.distinct(),
            extraOtherBills = extraOtherBills
        )
    }

    fun parseRawTextFallback(
        rawText: String,
        baseBundle: EmployeeProfileBundle? = null,
        config: BudgetConfig = BudgetConfig.default()
    ): IfmsImportResult {
        val allLines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val officeName = extractHeaderValue(allLines, "Office Name")
            ?: extractHeaderValue(allLines, "Group Name")
            ?: baseBundle?.master?.officeName.orEmpty()
        val tan = extractHeaderValue(allLines, "TAN") ?: baseBundle?.master?.officeTan.orEmpty()
        val empName = extractHeaderValue(allLines, "Employee Name") ?: baseBundle?.master?.employeeName.orEmpty()
        val designation = cleanDesignation(extractHeaderValue(allLines, "Designation"))
            ?: baseBundle?.master?.employeePost.orEmpty()
        val payLevel = normalizePayLevel(extractHeaderValue(allLines, "Pay Scale"))
            ?: baseBundle?.master?.payLevel ?: "L-10"
        val gpfNo = extractHeaderValue(allLines, "GPF Number") ?: baseBundle?.master?.gpfNumber.orEmpty()
        val accountNo = extractHeaderValue(allLines, "Account No") ?: baseBundle?.master?.bankAccount.orEmpty()
        val pan = extractHeaderValue(allLines, "PAN") ?: baseBundle?.master?.pan.orEmpty()
        val (pdfSumGross, pdfSumDed, pdfSumNet) = extractPdfSummaryTotals(allLines)

        val tableLines = mutableListOf<String>()
        var inTable = false
        for (line in allLines) {
            if (line.startsWith("Total Allowances", ignoreCase = true) ||
                line.startsWith("Total Deductions", ignoreCase = true) ||
                line.startsWith("Total Net Amount", ignoreCase = true)
            ) break
            if (!inTable) {
                val firstWord = line.split(Regex("""\s+""")).firstOrNull()?.lowercase() ?: ""
                if (MONTH_MAP.containsKey(firstWord)) inTable = true else continue
            }
            if (!line.equals("RAJ IFMS 3.0", ignoreCase = true)) {
                tableLines.add(line)
            }
        }

        val entries = mutableListOf<StringBuilder>()
        var cur: StringBuilder? = null
        var i = 0
        while (i < tableLines.size) {
            val line = tableLines[i]
            val words = line.split(Regex("""\s+"""))
            val fw = words.firstOrNull()?.lowercase().orEmpty()
            val isStart = MONTH_MAP.containsKey(fw) && (
                (words.size >= 2 && words[1].matches(Regex("""20\d{2}"""))) ||
                    (i + 1 < tableLines.size && tableLines[i + 1].split(Regex("""\s+""")).firstOrNull()?.matches(Regex("""20\d{2}""")) == true)
                )
            if (isStart) {
                cur?.let { entries.add(it) }
                cur = StringBuilder(line)
            } else {
                cur?.append(" ")?.append(line)
            }
            i++
        }
        cur?.let { entries.add(it) }

        val parsed = entries.mapNotNull { sb ->
            val raw = sb.toString().replace(Regex("""\s+"""), " ").trim()
            val m = Regex("""^([A-Za-z]+)\s+(20\d{2})\s+(.*)$""").matchEntire(raw) ?: return@mapNotNull null
            val mNum = MONTH_MAP[m.groupValues[1].lowercase()] ?: return@mapNotNull null
            val mDisp = "${m.groupValues[1]} ${m.groupValues[2]}"
            val rest = m.groupValues[3].trim()
            val rawBillStr = rest.take(30)
            val (kind, isReg) = classifyBillType(rawBillStr)
            val firstAllowIdx = Regex("""\b(Basic|DA|HRA|Spl\.?\s*Pay|CCA|Washing|ROP|Bonus)\b""", RegexOption.IGNORE_CASE)
                .find(rest)?.range?.first ?: -1
            val meta = if (firstAllowIdx >= 0) rest.substring(0, firstAllowIdx) else ""
            val money = if (firstAllowIdx >= 0) rest.substring(firstAllowIdx) else rest
            val dates = Regex("""\d{2}/\d{2}/\d{2,4}""").findAll(meta).map { it.value }.toList()
            val ids = meta.replace(Regex("""\d{2}/\d{2}/\d{2,4}"""), " ").trim()
                .split(Regex("""\s+""")).filter { it.isNotBlank() }
                .filterNot { it.equals("Regular", true) || it.equals("Salary", true) || it.equals("DA", true) }
            val billInfo = formatBillInfoFromCols(ids.joinToString(" "), dates.joinToString(" "))
            val cleanBillLabel = meta.replace(Regex("""\d{2}/\d{2}/\d{2,4}"""), " ")
                .replace(Regex("""\b\d{6,11}\*?\b"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

            val amtRegex = Regex("""(-?\d[\d,]*\.\d{2})""")
            val matches = amtRegex.findAll(money).toList()
            val pairs = mutableListOf<Pair<String?, Long>>()
            var lastEnd = 0
            for (mt in matches) {
                val lbl = money.substring(lastEnd, mt.range.first).trim().replace(Regex("""\s+"""), " ")
                val v = mt.value.replace(",", "").toDoubleOrNull()?.roundToLong() ?: 0L
                pairs.add((lbl.takeIf { it.isNotBlank() }) to v)
                lastEnd = mt.range.last + 1
            }
            val unlab = pairs.mapIndexedNotNull { idx, p -> if (p.first == null) idx else null }
            val grossIdx = unlab.firstOrNull()
            val totDedIdx = if (unlab.size >= 2) unlab[unlab.size - 2] else null
            val allows = pairs.withIndex().filter { (idx, p) -> p.first != null && (grossIdx == null || idx < grossIdx) }
                .map { it.value.first!! to it.value.second }
            val deds = pairs.withIndex().filter { (idx, p) -> p.first != null && grossIdx != null && idx > grossIdx && (totDedIdx == null || idx < totDedIdx) }
                .map { it.value.first!! to it.value.second }
            mapToParsedEntry(mNum, mDisp, isReg, kind, cleanBillLabel, billInfo, allows, deds)
        }

        if (parsed.isEmpty()) {
            throw IllegalArgumentException("PDF में GA55A वेतन की पंक्तियाँ नहीं मिलीं। कृपया सही IFMS 3.0 GA55A PDF चुनें।")
        }

        return buildImportResult(
            officeName, tan, empName, designation, payLevel, gpfNo, accountNo, pan,
            parsed, baseBundle, pdfSumGross, pdfSumDed, pdfSumNet, config
        )
    }

    private fun extractHeaderValue(lines: List<String>, label: String): String? {
        val regex = Regex("""\b${Regex.escape(label)}\s*:\s*([^:\r\n]*)""", RegexOption.IGNORE_CASE)
        val knownKeys = listOf(
            "DDO Code", "Office Name", "TAN", "Employee Name", "Employee ID",
            "Designation", "Pay Scale", "GPF Number", "Account No", "PAN",
            "Group Name", "Print Date", "Page No.", "Financial Year"
        )
        for (line in lines.take(45)) {
            val match = regex.find(line) ?: continue
            var raw = match.groupValues[1].trim()
            for (k in knownKeys) {
                if (!k.equals(label, ignoreCase = true)) {
                    val idx = raw.indexOf(k, ignoreCase = true)
                    if (idx >= 0) {
                        raw = raw.substring(0, idx).trim()
                    }
                }
            }
            if (raw.isNotBlank() && raw != ":" && raw != "-") {
                return raw
            }
        }
        return null
    }

    private fun cleanDesignation(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val dupRegex = Regex("""^(.+?)\s*\(\1\)$""", RegexOption.IGNORE_CASE)
        val m = dupRegex.matchEntire(raw.trim())
        return m?.groupValues?.get(1)?.trim() ?: raw.trim()
    }

    private fun normalizePayLevel(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val m = Regex("""L-?(\d{1,2})""", RegexOption.IGNORE_CASE).find(raw)
        return if (m != null) "L-${m.groupValues[1]}" else raw.trim()
    }

    fun addRowValues(existing: Ga55aRow, delta: Ga55aRow): Ga55aRow {
        val mergedBill = when {
            existing.billInfo.isBlank() -> delta.billInfo
            delta.billInfo.isBlank() -> existing.billInfo
            else -> "${existing.billInfo}; ${delta.billInfo}"
        }
        return existing.copy(
            basicPay = existing.basicPay + delta.basicPay,
            da = existing.da + delta.da,
            hra = existing.hra + delta.hra,
            splPay = existing.splPay + delta.splPay,
            cca = existing.cca + delta.cca,
            washingAllow = existing.washingAllow + delta.washingAllow,
            rop = existing.rop + delta.rop,
            bonus = existing.bonus + delta.bonus,
            otherAllowance = existing.otherAllowance + delta.otherAllowance,
            gpf = existing.gpf + delta.gpf,
            gpfLoan = existing.gpfLoan + delta.gpfLoan,
            si = existing.si + delta.si,
            siLoanInt = existing.siLoanInt + delta.siLoanInt,
            rghs = existing.rghs + delta.rghs,
            lic = existing.lic + delta.lic,
            groupInsurance = existing.groupInsurance + delta.groupInsurance,
            incomeTaxTds = existing.incomeTaxTds + delta.incomeTaxTds,
            hitkariNidhi = existing.hitkariNidhi + delta.hitkariNidhi,
            cmCoronaRelief = existing.cmCoronaRelief + delta.cmCoronaRelief,
            cooperative = existing.cooperative + delta.cooperative,
            otherDeduction = existing.otherDeduction + delta.otherDeduction,
            billInfo = mergedBill
        )
    }

    private fun mergeIntoRow(existing: Ga55aRow, entry: ParsedIfmsEntry): Ga55aRow {
        val mergedBill = when {
            existing.billInfo.isBlank() -> entry.billInfo
            entry.billInfo.isBlank() -> existing.billInfo
            else -> "${existing.billInfo}; ${entry.billInfo}"
        }
        return existing.copy(
            basicPay = existing.basicPay + entry.basicPay,
            da = existing.da + entry.da,
            hra = existing.hra + entry.hra,
            splPay = existing.splPay + entry.splPay,
            cca = existing.cca + entry.cca,
            washingAllow = existing.washingAllow + entry.washingAllow,
            rop = existing.rop + entry.rop,
            bonus = existing.bonus + entry.bonus,
            otherAllowance = existing.otherAllowance + entry.otherAllowance,
            gpf = existing.gpf + entry.gpf,
            gpfLoan = existing.gpfLoan + entry.gpfLoan,
            si = existing.si + entry.si,
            siLoanInt = existing.siLoanInt + entry.siLoanInt,
            rghs = existing.rghs + entry.rghs,
            lic = existing.lic + entry.lic,
            groupInsurance = existing.groupInsurance + entry.groupInsurance,
            incomeTaxTds = existing.incomeTaxTds + entry.incomeTaxTds,
            hitkariNidhi = existing.hitkariNidhi + entry.hitkariNidhi,
            cmCoronaRelief = existing.cmCoronaRelief + entry.cmCoronaRelief,
            cooperative = existing.cooperative + entry.cooperative,
            otherDeduction = existing.otherDeduction + entry.otherDeduction,
            billInfo = mergedBill
        )
    }

    private enum class BillKind {
        REGULAR, DA_ARREAR, SURRENDER, BONUS, SURRENDER_ARREAR, SALARY_ARREAR, OTHER
    }

    private data class ParsedIfmsEntry(
        val monthNum: Int,
        val monthDisplay: String,
        val isRegularSalary: Boolean,
        val billKind: BillKind,
        val rawBillType: String = "",
        val billInfo: String,
        val basicPay: Long = 0L,
        val da: Long = 0L,
        val hra: Long = 0L,
        val splPay: Long = 0L,
        val cca: Long = 0L,
        val washingAllow: Long = 0L,
        val rop: Long = 0L,
        val bonus: Long = 0L,
        val otherAllowance: Long = 0L,
        val gpf: Long = 0L,
        val gpfLoan: Long = 0L,
        val si: Long = 0L,
        val siLoanInt: Long = 0L,
        val rghs: Long = 0L,
        val lic: Long = 0L,
        val groupInsurance: Long = 0L,
        val incomeTaxTds: Long = 0L,
        val hitkariNidhi: Long = 0L,
        val cmCoronaRelief: Long = 0L,
        val cooperative: Long = 0L,
        val otherDeduction: Long = 0L,
        val customDedLabels: List<String> = emptyList(),
        val pdfRowGross: Long? = null,
        val pdfRowTotalDed: Long? = null,
        val isProjectedBill: Boolean = false
    )
}
