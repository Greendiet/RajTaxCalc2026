package com.rajtax.calculator.importpdf

import android.content.Context
import android.net.Uri
import com.rajtax.calculator.data.EmployeeProfileBundle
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

data class IfmsImportResult(
    val bundle: EmployeeProfileBundle,
    val parsedEntryCount: Int,
    val matchedTotalGross: Long,
    val matchedTotalDeduction: Long,
    val matchedTotalNet: Long,
    val customDeductionNotes: List<String> = emptyList()
)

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
        baseBundle: EmployeeProfileBundle? = null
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
                    pageWidths.add(page.mediaBox?.width ?: 842f)
                    val glyphs = mutableListOf<TextPosition>()
                    val collector = object : PDFTextStripper() {
                        init {
                            startPage = p + 1
                            endPage = p + 1
                            sortByPosition = true
                        }

                        override fun processTextPosition(text: TextPosition) {
                            // Ignore diagonal watermark ("RAJ IFMS 3.0") by filtering rotated glyphs
                            val tm = text.textMatrix
                            val isRotated = tm != null && (abs(tm.shearX) > 0.1f || abs(tm.shearY) > 0.1f)
                            if (!isRotated && text.unicode.isNotBlank()) {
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

        return parsePositionedPages(tokensByPage, pageWidths, rawText, baseBundle)
    }

    private fun groupGlyphsToWords(pageIndex: Int, glyphs: List<TextPosition>): List<PdfWordToken> {
        if (glyphs.isEmpty()) return emptyList()
        val sorted = glyphs.sortedWith(compareBy<TextPosition> { (it.yDirAdj / 2f).roundToInt() }.thenBy { it.xDirAdj })
        val words = mutableListOf<PdfWordToken>()
        var curText = StringBuilder()
        var curStartX = 0f
        var curEndX = 0f
        var curY = 0f
        var active = false

        for (g in sorted) {
            val ch = g.unicode
            if (ch.isBlank()) continue
            val gx = g.xDirAdj
            val gy = g.yDirAdj
            val gw = g.widthDirAdj.coerceAtLeast(1f)
            val spaceGap = maxOf(g.widthOfSpace * 0.55f, 3.2f)

            if (!active) {
                active = true
                curText = StringBuilder(ch)
                curStartX = gx
                curEndX = gx + gw
                curY = gy
            } else if (abs(gy - curY) <= 2.6f && (gx - curEndX) <= spaceGap && (gx - curEndX) >= -2f) {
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
            if (txt.isNotEmpty()) {
                words.add(PdfWordToken(pageIndex, curStartX, curEndX, curY, txt))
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
        baseBundle: EmployeeProfileBundle? = null
    ): IfmsImportResult {
        val allLines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        // 1. Header metadata from raw lines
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

        // 2. Detect table column bounds from Page 1 headers (or proportional fallback)
        val firstWidth = pageWidths.firstOrNull() ?: 842f
        val colBounds = detectColumnBounds(tokensByPage.firstOrNull().orEmpty(), firstWidth)

        // 3. Extract structured entries across all pages using column X & row Y bands
        val parsedEntries = mutableListOf<ParsedIfmsEntry>()
        for (pIdx in tokensByPage.indices) {
            val pageTokens = tokensByPage[pIdx]
            val entriesOnPage = extractEntriesFromPageTokens(pageTokens, colBounds)
            parsedEntries.addAll(entriesOnPage)
        }

        // Fallback to raw text parser if coordinate parser yielded nothing
        if (parsedEntries.isEmpty()) {
            return parseRawTextFallback(rawText, baseBundle)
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
            baseBundle = baseBundle
        )
    }

    private fun detectColumnBounds(tokens: List<PdfWordToken>, pageW: Float): ColumnBounds {
        // Find header row Y containing "Allowances" or "Pay" + "Month"
        val headerCandidate = tokens.firstOrNull { it.text.contains("Allowances", ignoreCase = true) }
        val hdrY = headerCandidate?.y
        if (hdrY != null) {
            val hdrTokens = tokens.filter { abs(it.y - hdrY) <= 18f }
            val billHdrs = hdrTokens.filter { it.text.equals("Bill", ignoreCase = true) }.sortedBy { it.xStart }
            val billType = billHdrs.getOrNull(0)?.xStart
                ?: hdrTokens.firstOrNull { it.text.equals("Type", ignoreCase = true) }?.xStart
            val billNo = billHdrs.getOrNull(1)?.xStart
            val billDate = billHdrs.getOrNull(2)?.xStart
                ?: hdrTokens.firstOrNull { it.text.equals("Date", ignoreCase = true) }?.xStart
            val gross = hdrTokens.firstOrNull { it.text.equals("Gross", ignoreCase = true) }?.xStart
            val ded = hdrTokens.firstOrNull { it.text.contains("Deductions", ignoreCase = true) && !it.text.equals("Deductions", ignoreCase = true) }?.xStart
                ?: hdrTokens.firstOrNull { it.text.contains("Deductions", ignoreCase = true) }?.xStart
            val totalDed = hdrTokens.lastOrNull { it.text.equals("Total", ignoreCase = true) }?.xStart
            val net = hdrTokens.lastOrNull { it.text.equals("Net", ignoreCase = true) }?.xStart

            val billDateVal = billDate ?: (pageW * 0.240f)
            val grossVal = gross ?: (pageW * 0.560f)
            val allowTokenStart = headerCandidate.xStart - 10f
            val safeAllowancesX = minOf(allowTokenStart, billDateVal + 52f)
                .coerceAtLeast(billDateVal + 24f)
            val dedTokenStart = (ded ?: (pageW * 0.610f)) - 4f
            val safeDeductionsX = minOf(dedTokenStart, grossVal + 52f)
                .coerceAtLeast(grossVal + 28f)

            return ColumnBounds(
                billTypeX = (billType ?: (pageW * 0.105f)) - 15f,
                billNoX = (billNo ?: (pageW * 0.165f)) - 12f,
                billDateX = billDateVal - 14f,
                allowancesX = safeAllowancesX,
                grossX = grossVal - 14f,
                deductionsX = safeDeductionsX,
                totalDedX = (totalDed ?: (pageW * 0.855f)) - 16f,
                netX = (net ?: (pageW * 0.915f)) - 16f
            )
        }

        return ColumnBounds(
            billTypeX = pageW * 0.095f,
            billNoX = pageW * 0.155f,
            billDateX = pageW * 0.228f,
            allowancesX = pageW * 0.305f,
            grossX = pageW * 0.545f,
            deductionsX = pageW * 0.605f,
            totalDedX = pageW * 0.840f,
            netX = pageW * 0.905f
        )
    }

    private fun extractEntriesFromPageTokens(
        tokens: List<PdfWordToken>,
        bounds: ColumnBounds
    ): List<ParsedIfmsEntry> {
        if (tokens.isEmpty()) return emptyList()

        // Find stop Y (footer or "Total Allowances" summary section)
        val stopToken = tokens.firstOrNull {
            it.text.equals("Allowances", ignoreCase = true) &&
                tokens.any { t -> abs(t.y - it.y) < 3f && t.text.equals("Total", ignoreCase = true) && t.xStart < it.xStart }
        } ?: tokens.firstOrNull {
            it.text.startsWith("Note:", ignoreCase = true) ||
                it.text.startsWith("https://ifms", ignoreCase = true)
        }
        val stopY = stopToken?.y ?: Float.MAX_VALUE

        // Find header end Y so we skip page header rows (only match actual column header tokens, never "Total Allowances")
        val headerEndY = tokens
            .filter {
                (it.text.equals("Pay", ignoreCase = true) ||
                    it.text.contains("--Allowances", ignoreCase = true) ||
                    it.text.equals("Gross", ignoreCase = true)) && it.y < 230f
            }
            .maxOfOrNull { it.y + 7f } ?: 0f

        // Find every month token in Col 1 (xStart < bounds.billTypeX)
        val monthStarts = tokens
            .filter {
                it.y > headerEndY &&
                    it.y < stopY &&
                    it.xStart < bounds.billTypeX &&
                    MONTH_MAP.containsKey(it.text.lowercase())
            }
            .sortedBy { it.y }

        if (monthStarts.isEmpty()) return emptyList()

        val result = mutableListOf<ParsedIfmsEntry>()
        for (i in monthStarts.indices) {
            val mTok = monthStarts[i]
            val monthNum = MONTH_MAP[mTok.text.lowercase()] ?: continue
            val rowTopY = mTok.y - 4f
            val rowBotY = if (i + 1 < monthStarts.size) {
                monthStarts[i + 1].y - 4f
            } else {
                stopY - 2f
            }

            val rowTokens = tokens.filter { it.y >= rowTopY && it.y < rowBotY }
            val billTypeStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billTypeX && it.xStart < bounds.billNoX })
            val billNoStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billNoX && it.xStart < bounds.billDateX })
            val billDateStr = joinTokensReadingOrder(rowTokens.filter { it.xStart >= bounds.billDateX && it.xStart < bounds.allowancesX })
            val allowancesTokens = rowTokens.filter { it.xStart >= bounds.allowancesX && it.xStart < bounds.grossX }
            val deductionsTokens = rowTokens.filter { it.xStart >= bounds.deductionsX && it.xStart < bounds.totalDedX }

            val (billKind, isRegular) = classifyBillType(billTypeStr)
            val billInfo = formatBillInfoFromCols(billNoStr, billDateStr)
            val allowancePairs = extractLabelValuePairsFromColumn(allowancesTokens)
            val deductionPairs = extractLabelValuePairsFromColumn(deductionsTokens)

            result.add(
                mapToParsedEntry(
                    monthNum = monthNum,
                    isRegular = isRegular,
                    billKind = billKind,
                    billInfo = billInfo,
                    allowances = allowancePairs,
                    deductions = deductionPairs
                )
            )
        }
        return result
    }

    private fun joinTokensReadingOrder(tokens: List<PdfWordToken>): String {
        return tokens
            .sortedWith(compareBy<PdfWordToken> { (it.y / 3f).roundToInt() }.thenBy { it.xStart })
            .joinToString(" ") { it.text }
            .trim()
    }

    private fun extractLabelValuePairsFromColumn(tokens: List<PdfWordToken>): List<Pair<String, Long>> {
        if (tokens.isEmpty()) return emptyList()
        // In IFMS Allowances & Deductions columns, there can be 2 sub-columns side-by-side on the same Y!
        // e.g. Left sub-col: "Basic 34800.00" | Right sub-col: "DA 20,184.00"
        // Splitting into Y-lines and parsing left-to-right works cleanly because each sub-column has <Label> <Amount>!
        val ySorted = tokens.sortedWith(compareBy<PdfWordToken> { (it.y / 3f).roundToInt() }.thenBy { it.xStart })

        // First handle multi-line labels like "dinesh \n choudhary \n 45.00" (stacked vertically in one sub-column)
        // by checking if a line has ONLY text (no amount) and merging it with the sub-column below it at similar X!
        val amtRegex = Regex("""^-?[\d,]+\.\d{2}$""")
        val lines = mutableListOf<MutableList<PdfWordToken>>()
        for (t in ySorted) {
            val lastLine = lines.lastOrNull()
            if (lastLine != null && abs(lastLine.first().y - t.y) <= 3.5f) {
                lastLine.add(t)
            } else {
                lines.add(mutableListOf(t))
            }
        }

        // Flatten tokens in reading order across sub-column bands:
        // Detect sub-column X clusters inside this column if needed, or walk line by line carrying pending labels by X proximity
        val result = mutableListOf<Pair<String, Long>>()
        val pendingLabels = mutableListOf<PdfWordToken>()

        for (line in lines) {
            val ordered = line.sortedBy { it.xStart }
            var idx = 0
            while (idx < ordered.size) {
                val tok = ordered[idx]
                if (amtRegex.matches(tok.text)) {
                    val amt = tok.text.replace(",", "").toDoubleOrNull()?.roundToLong() ?: 0L
                    // Collect any pending labels whose X is within the same sub-column to the left of this amount
                    val matchingLabels = pendingLabels
                        .filter { it.xStart < tok.xStart && (tok.xStart - it.xStart) <= 115f }
                        .sortedWith(compareBy<PdfWordToken> { (it.y / 3f).roundToInt() }.thenBy { it.xStart })
                    pendingLabels.removeAll(matchingLabels)
                    val lbl = matchingLabels.joinToString(" ") { it.text }.trim()
                    if (lbl.isNotBlank() || amt != 0L) {
                        result.add(lbl to amt)
                    }
                } else {
                    pendingLabels.add(tok)
                }
                idx++
            }
        }
        return result
    }

    private fun classifyBillType(billTypeRaw: String): Pair<BillKind, Boolean> {
        val bt = billTypeRaw.trim()
        return when {
            bt.contains("Regular", ignoreCase = true) -> BillKind.REGULAR to true
            bt.contains("Surrender", ignoreCase = true) && bt.contains("Arrear", ignoreCase = true) -> BillKind.SURRENDER_ARREAR to false
            bt.contains("Surrender", ignoreCase = true) || bt.contains("Encash", ignoreCase = true) -> BillKind.SURRENDER to false
            bt.contains("Bonus", ignoreCase = true) -> BillKind.BONUS to false
            bt.contains("DA", ignoreCase = true) -> BillKind.DA_ARREAR to false
            bt.contains("Arrear", ignoreCase = true) -> BillKind.SALARY_ARREAR to false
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
        isRegular: Boolean,
        billKind: BillKind,
        billInfo: String,
        allowances: List<Pair<String, Long>>,
        deductions: List<Pair<String, Long>>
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
            val lbl = rawLbl.lowercase()
            when {
                lbl.contains("gpf") && lbl.contains("loan") -> gpfLoan += amt
                lbl.contains("gpf") -> gpf += amt
                (lbl == "si" || lbl == "sip" || lbl.contains("state insurance")) && lbl.contains("loan") -> siLoanInt += amt
                lbl == "si" || lbl == "sip" || lbl.contains("state insurance") -> si += amt
                lbl.contains("rghs") -> rghs += amt
                lbl.contains("lic") -> lic += amt
                lbl.contains("gis") || lbl.contains("group ins") -> gis += amt
                lbl.contains("income tax") || lbl.contains("tds") || lbl == "it" -> tds += amt
                lbl.contains("hitkari") -> hitkari += amt
                lbl.contains("corona") || lbl.contains("cm relief") -> cmCorona += amt
                lbl.contains("coop") || lbl.contains("co-op") -> coop += amt
                else -> {
                    otherDed += amt
                    if (rawLbl.isNotBlank()) customLabels.add("$rawLbl (₹$amt)")
                }
            }
        }

        return ParsedIfmsEntry(
            monthNum = monthNum,
            isRegularSalary = isRegular,
            billKind = billKind,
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
            customDedLabels = customLabels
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
        baseBundle: EmployeeProfileBundle?
    ): IfmsImportResult {
        val rowMap = linkedMapOf<Int, Ga55aRow>()
        val monthOrder = listOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 1, 2)
        monthOrder.forEachIndexed { idx, mNum ->
            rowMap[idx] = Ga55aRow(
                rowIndex = idx,
                monthNum = mNum,
                label = MONTH_LABELS[mNum] ?: ""
            )
        }

        val specialDefaults = listOf(
            12 to "DA Arrear\n1/26 to 4/26",
            13 to "DA Arrear\n7/26 to 10/26",
            14 to "Surrender\n2026-27",
            15 to "Bonus\n2025-26",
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
        var daArrearSlotUsed1 = false
        var daArrearSlotUsed2 = false
        var other1Used = false

        parsedEntries.forEach { entry ->
            if (entry.customDedLabels.isNotEmpty()) {
                customNotes.addAll(entry.customDedLabels)
            }
            if (entry.isRegularSalary) {
                val idx = monthOrder.indexOf(entry.monthNum)
                if (idx >= 0) {
                    rowMap[idx] = mergeIntoRow(rowMap[idx]!!, entry)
                }
            } else {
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
                    BillKind.SALARY_ARREAR -> 17
                    BillKind.REGULAR, BillKind.OTHER -> {
                        if (!other1Used) {
                            other1Used = true
                            18
                        } else 19
                    }
                }
                rowMap[targetIdx] = mergeIntoRow(rowMap[targetIdx]!!, entry)
            }
        }

        val finalRows = (0..19).map { rowMap[it]!! }

        val marchRow = finalRows[0]
        val marchBasic = marchRow.basicPay.takeIf { it > 0L }
            ?: finalRows.firstOrNull { !it.isSpecialRow && it.basicPay > 0L }?.basicPay
            ?: baseBundle?.master?.marchBasicPay ?: 0L

        val hraRate = if (marchBasic > 0L && marchRow.hra > 0L) {
            val pct = ((marchRow.hra.toDouble() / marchBasic.toDouble()) * 100.0).roundToInt()
            when {
                pct in 8..12 -> "10%"
                pct in 18..22 -> "20%"
                pct in 28..32 -> "30%"
                else -> baseBundle?.master?.hraRate ?: "10%"
            }
        } else if (marchBasic > 0L && marchRow.hra == 0L) {
            "NA"
        } else {
            baseBundle?.master?.hraRate ?: "10%"
        }

        val siMonthly = finalRows.firstOrNull { !it.isSpecialRow && it.si > 0L }?.si
            ?: baseBundle?.master?.siMonthlyDeduction ?: 0L
        val licMonthly = finalRows.firstOrNull { !it.isSpecialRow && it.lic > 0L }?.lic
            ?: baseBundle?.master?.licMonthly ?: 0L
        val gisAmount = finalRows.firstOrNull { it.groupInsurance > 0L }?.groupInsurance
            ?: baseBundle?.master?.groupInsuranceAccidental ?: 0L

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
            incrementMonth = incrementMonth
        )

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
            customDeductionNotes = customNotes.distinct()
        )
    }

    // Fallback plain-text parser (used when text is already cleanly linearized line-by-line)
    fun parseRawTextFallback(
        rawText: String,
        baseBundle: EmployeeProfileBundle? = null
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
            val rest = m.groupValues[3].trim()
            val (kind, isReg) = classifyBillType(rest.take(30))
            val firstAllowIdx = Regex("""\b(Basic|DA|HRA|Spl\.?\s*Pay|CCA|Washing|ROP|Bonus)\b""", RegexOption.IGNORE_CASE)
                .find(rest)?.range?.first ?: -1
            val meta = if (firstAllowIdx >= 0) rest.substring(0, firstAllowIdx) else ""
            val money = if (firstAllowIdx >= 0) rest.substring(firstAllowIdx) else rest
            val dates = Regex("""\d{2}/\d{2}/\d{2,4}""").findAll(meta).map { it.value }.toList()
            val ids = meta.replace(Regex("""\d{2}/\d{2}/\d{2,4}"""), " ").trim()
                .split(Regex("""\s+""")).filter { it.isNotBlank() }
                .filterNot { it.equals("Regular", true) || it.equals("Salary", true) || it.equals("DA", true) }
            val billInfo = formatBillInfoFromCols(ids.joinToString(" "), dates.joinToString(" "))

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
            mapToParsedEntry(mNum, isReg, kind, billInfo, allows, deds)
        }

        if (parsed.isEmpty()) {
            throw IllegalArgumentException("PDF में GA55A वेतन की पंक्तियाँ नहीं मिलीं। कृपया सही IFMS 3.0 GA55A PDF चुनें।")
        }

        return buildImportResult(
            officeName, tan, empName, designation, payLevel, gpfNo, accountNo, pan, parsed, baseBundle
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
        val isRegularSalary: Boolean,
        val billKind: BillKind,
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
        val customDedLabels: List<String> = emptyList()
    )
}
