package com.rajtax.calculator.engine

import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.OldRegimeComputationResult
import com.rajtax.calculator.model.TaxComparisonSummary
import com.rajtax.calculator.model.TaxComputationResult
import kotlin.math.roundToLong

object TaxCalculationEngine {

    val PAY_LEVELS = (1..24).map { "L-$it" }
    val SERVICE_CADRES = listOf("State Service", "Subordinate", "Ministerial", "Class IV")
    val HRA_OPTIONS = listOf("NA", "10%", "20%", "30%")
    val INCREMENT_OPTIONS = listOf("July", "January", "FixPay")
    val CCA_OPTIONS = listOf("NA", "320", "620", "1000", "1240")
    val GIS_OPTIONS = listOf(0L, 700L, 1400L, 2100L)
    val SURRENDER_MONTH_OPTIONS: List<Int?> = listOf(null, 4, 5, 6, 7, 8, 9, 10, 11, 12, 1, 2, 3)
    val STD_DEDUCTION_OPTIONS = listOf(0L, 50000L, 75000L)

    private val MONTH_DEFS = listOf(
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

    /**
     * Exact Excel MROUND(ROUND((1 + incrementPercent/100) * basic, 0), step) for increment calculation.
     */
    fun nextIncrementBasic(
        currentBasic: Long,
        config: BudgetConfig = BudgetConfig.default()
    ): Long {
        if (currentBasic <= 0L) return 0L
        val factor = 1.0 + (config.incrementPercent / 100.0)
        val raw = (currentBasic * factor).roundToLong()
        val step = config.incrementRoundStep.coerceAtLeast(1L)
        return ((raw + step / 2L) / step) * step
    }

    /**
     * GPF/GPF2004 slab lookup using BudgetConfig (defaults match GA55A!N8:N19).
     */
    fun calculateGpf(
        basicPay: Long,
        config: BudgetConfig = BudgetConfig.default()
    ): Long {
        if (basicPay <= 0L) return 0L
        val slabs = config.gpfSlabs.ifEmpty { BudgetConfig.DEFAULT_GPF_SLABS }
        return slabs.firstOrNull { it.upToBasic == null || basicPay <= it.upToBasic }?.amount
            ?: slabs.last().amount
    }

    /**
     * RGHS slab lookup using BudgetConfig (defaults match GA55A!R8:R19).
     */
    fun calculateRghs(
        basicPay: Long,
        config: BudgetConfig = BudgetConfig.default()
    ): Long {
        if (basicPay <= 0L) return 0L
        val slabs = config.rghsSlabs.ifEmpty { BudgetConfig.DEFAULT_RGHS_SLABS }
        return slabs.firstOrNull { it.upToBasic == null || basicPay <= it.upToBasic }?.amount
            ?: slabs.last().amount
    }

    fun parseHraRate(hraRate: String): Double {
        val trimmed = hraRate.trim()
        if (trimmed.equals("NA", ignoreCase = true) || trimmed.isBlank()) return 0.0
        val pct = trimmed.removeSuffix("%").trim().toDoubleOrNull() ?: return 0.0
        return (pct / 100.0).coerceAtLeast(0.0)
    }

    fun parseCca(ccaAmount: String): Long {
        return ccaAmount.toLongOrNull() ?: 0L
    }

    fun daPercentForMonth(monthNum: Int, master: MasterData): Int {
        return when (monthNum) {
            3, 4 -> master.daRateMarApr
            5, 6, 7, 8, 9, 10 -> master.daRateMayOct
            else -> master.daRateNovFeb // 11, 12, 1, 2
        }
    }

    private fun resolveGpfForAutoFill(
        master: MasterData,
        prev: Ga55aRow?,
        defaultGpf: Long
    ): Long {
        // User may opt for higher/custom GPF in IFMS PDF; preserve PDF GPF rows during Auto-Fill.
        if (master.importedFromPdf && prev != null && (prev.gpf > 0L || prev.grossSalary > 0L)) {
            return prev.gpf
        }
        return defaultGpf
    }

    /**
     * Generates all 20 GA55A rows matching the exact Excel formulas in GA55A sheet.
     * Existing manual overrides for TDS, loans, allowances, billInfo (and PDF GPF) can optionally be preserved.
     */
    fun generateGa55aRows(
        master: MasterData,
        existingRows: List<Ga55aRow> = emptyList(),
        config: BudgetConfig = BudgetConfig.default()
    ): List<Ga55aRow> {
        val existingByIndex = existingRows.associateBy { it.rowIndex }
        val isFixPay = master.incrementMonth == "FixPay"
        val hraFactor = parseHraRate(master.hraRate)
        val cca = parseCca(master.ccaAmount)
        val monthlyRows = mutableListOf<Ga55aRow>()
        val monthDefs = config.monthDefs()

        var runningBasic = master.marchBasicPay
        monthDefs.forEachIndexed { idx, (monthNum, label) ->
            if (idx == 4 && master.incrementMonth == "July") { // Row 12 (month 7)
                runningBasic = nextIncrementBasic(runningBasic, config)
            } else if (idx == 10 && master.incrementMonth == "January") { // Row 18 (month 1)
                runningBasic = nextIncrementBasic(runningBasic, config)
            }

            val daPct = daPercentForMonth(monthNum, master)
            val da = if (isFixPay) 0L else (runningBasic * daPct / 100.0).roundToLong()
            val hra = if (isFixPay || hraFactor == 0.0) 0L else (runningBasic * hraFactor).roundToLong()
            val si = if (isFixPay) 0L else master.siMonthlyDeduction
            val rghs = calculateRghs(runningBasic, config)
            val gis = if (monthNum == config.gisMonth) master.groupInsuranceAccidental else 0L
            val hitkari = if (monthNum == config.hitkariMonth && master.hitkariNidhi) {
                if (master.serviceCadre == "State Service") {
                    config.hitkariStateServiceAmount
                } else {
                    config.hitkariOtherCadreAmount
                }
            } else 0L

            val prev = existingByIndex[idx]
            val gpf = resolveGpfForAutoFill(master, prev, calculateGpf(runningBasic, config))
            monthlyRows.add(
                Ga55aRow(
                    rowIndex = idx,
                    monthNum = monthNum,
                    label = label,
                    isSpecialRow = false,
                    basicPay = runningBasic,
                    da = da,
                    hra = hra,
                    splPay = prev?.splPay ?: 0L,
                    cca = prev?.cca ?: cca,
                    washingAllow = prev?.washingAllow ?: 0L,
                    rop = prev?.rop ?: 0L,
                    bonus = 0L,
                    otherAllowance = prev?.otherAllowance ?: 0L,
                    gpf = gpf,
                    gpfLoan = prev?.gpfLoan ?: 0L,
                    si = si,
                    siLoanInt = prev?.siLoanInt ?: 0L,
                    rghs = rghs,
                    lic = master.licMonthly,
                    groupInsurance = gis,
                    incomeTaxTds = prev?.incomeTaxTds ?: 0L,
                    hitkariNidhi = hitkari,
                    cmCoronaRelief = prev?.cmCoronaRelief ?: 0L,
                    cooperative = prev?.cooperative ?: 0L,
                    otherDeduction = prev?.otherDeduction ?: 0L,
                    billInfo = prev?.billInfo ?: ""
                )
            )
        }

        // Special Rows (index 12..19 matching Excel rows 20..27)
        val marchBasic = monthlyRows[0].basicPay
        // Row 20 (idx 12): DA Arrear 1/26 to 4/26
        val daArrear1To4 = if (isFixPay) 0L else {
            val diffPerMonth = (marchBasic * (master.daRateMayOct / 100.0)).roundToLong() -
                (marchBasic * (master.daRateMarApr / 100.0)).roundToLong()
            diffPerMonth * 4L
        }

        // Row 21 (idx 13): DA Arrear 7/26 to 10/26 (sum of 3% of Jul..Oct basic)
        val daArrearDiffPct = (master.daRateNovFeb - master.daRateMayOct) / 100.0
        val daArrear7To10 = if (isFixPay) 0L else {
            (4..7).sumOf { i -> (monthlyRows[i].basicPay * daArrearDiffPct).roundToLong() }
        }

        // Row 22 (idx 14): Surrender 2026-27
        val surrenderMonth = master.surrenderBillMonth
        val surrenderBasic = if (!master.surrenderTaken || surrenderMonth == null) {
            0L
        } else {
            val targetRow = monthlyRows.firstOrNull { it.monthNum == surrenderMonth }
            (targetRow?.basicPay ?: 0L) / 2L
        }
        val surrenderDa = if (surrenderBasic == 0L || surrenderMonth == null) 0L else {
            val pct = when {
                surrenderMonth == 4 -> master.daRateMarApr
                surrenderMonth in 5..10 -> master.daRateMayOct
                else -> master.daRateNovFeb
            }
            (surrenderBasic * (pct / 100.0)).roundToLong()
        }

        // Row 23 (idx 15): Bonus
        val bonusAmt = if (master.bonusReceived) config.bonusAmount else 0L
        val bonusGpf = if (bonusAmt > 0L) (bonusAmt * (config.bonusGpfPercent / 100.0)).roundToLong() else 0L

        // Row 24 (idx 16): Surrender Arrear (if surrender taken in Jul..Oct -> month 7..10)
        val surrenderArrearDa = if (master.surrenderTaken && surrenderMonth != null && surrenderMonth in 7..10) {
            (surrenderBasic * daArrearDiffPct).roundToLong()
        } else 0L

        val prev12 = existingByIndex[12]
        val prev13 = existingByIndex[13]
        val prev14 = existingByIndex[14]
        val prev15 = existingByIndex[15]
        val prev16 = existingByIndex[16]
        val prev17 = existingByIndex[17]
        val prev18 = existingByIndex[18]
        val prev19 = existingByIndex[19]

        val specialRows = listOf(
            Ga55aRow(
                rowIndex = 12, monthNum = null, label = config.daArrear1To4Label(), isSpecialRow = true,
                da = daArrear1To4, gpf = resolveGpfForAutoFill(master, prev12, daArrear1To4),
                incomeTaxTds = prev12?.incomeTaxTds ?: 0L, billInfo = prev12?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 13, monthNum = null, label = config.daArrear7To10Label(), isSpecialRow = true,
                da = daArrear7To10, gpf = resolveGpfForAutoFill(master, prev13, daArrear7To10),
                incomeTaxTds = prev13?.incomeTaxTds ?: 0L, billInfo = prev13?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 14, monthNum = null, label = config.surrenderLabel(), isSpecialRow = true,
                basicPay = surrenderBasic, da = surrenderDa,
                gpf = resolveGpfForAutoFill(master, prev14, 0L),
                incomeTaxTds = prev14?.incomeTaxTds ?: 0L, billInfo = prev14?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 15, monthNum = null, label = config.bonusLabel(), isSpecialRow = true,
                bonus = bonusAmt, gpf = resolveGpfForAutoFill(master, prev15, bonusGpf),
                incomeTaxTds = prev15?.incomeTaxTds ?: 0L, billInfo = prev15?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 16, monthNum = null, label = "Surrender Arrear", isSpecialRow = true,
                da = surrenderArrearDa, gpf = resolveGpfForAutoFill(master, prev16, surrenderArrearDa),
                incomeTaxTds = prev16?.incomeTaxTds ?: 0L, billInfo = prev16?.billInfo ?: ""
            ),
            prev17 ?: Ga55aRow(rowIndex = 17, monthNum = null, label = "Salary Arrear", isSpecialRow = true),
            prev18 ?: Ga55aRow(rowIndex = 18, monthNum = null, label = "Other 1", isSpecialRow = true),
            prev19 ?: Ga55aRow(rowIndex = 19, monthNum = null, label = "Other 2", isSpecialRow = true)
        )

        return monthlyRows + specialRows
    }

    /**
     * Applies Auto-Fill selectively: rows whose index is in [changedRowIndices] stay at their
     * existing values if the user unchecked them from [selectedRowIndices].
     */
    fun mergeSelectiveAutoFillRows(
        existingRows: List<Ga55aRow>,
        generatedRows: List<Ga55aRow>,
        changedRowIndices: Set<Int>,
        selectedRowIndices: Set<Int>
    ): List<Ga55aRow> {
        val existingByIdx = existingRows.associateBy { it.rowIndex }
        return generatedRows.map { candidate ->
            val oldRow = existingByIdx[candidate.rowIndex]
            if (oldRow != null &&
                candidate.rowIndex in changedRowIndices &&
                candidate.rowIndex !in selectedRowIndices
            ) {
                oldRow
            } else {
                candidate
            }
        }
    }

    fun relabelRowsForFy(rows: List<Ga55aRow>, config: BudgetConfig): List<Ga55aRow> {
        val monthMap = config.monthDefs().toMap()
        return rows.map { r ->
            when (r.rowIndex) {
                in 0..11 -> r.copy(label = monthMap[r.monthNum] ?: r.label)
                12 -> r.copy(label = config.daArrear1To4Label())
                13 -> r.copy(label = config.daArrear7To10Label())
                14 -> r.copy(label = config.surrenderLabel())
                15 -> r.copy(label = config.bonusLabel())
                else -> r
            }
        }
    }

    /**
     * Excel ROUND(value, -1): round to nearest 10 (half away from zero).
     */
    fun roundToNearestTen(value: Long): Long {
        if (value <= 0L) return 0L
        return ((value + 5L) / 10L) * 10L
    }

    /**
     * Exact New Tax Regime computation driven by active [BudgetConfig] matching Tax (New Regime) rows 2..43.
     */
    fun calculateTaxNewRegime(
        rows: List<Ga55aRow>,
        inputs: IncomeDeductionInputs,
        config: BudgetConfig = BudgetConfig.default()
    ): TaxComputationResult {
        val row2Gross = rows.sumOf { it.grossSalary }
        val row3Exempt = inputs.exemptAllowancesSec10_14
        val row4Balance = row2Gross - row3Exempt

        val row5Std = inputs.standardDeduction
        val row6Nps = inputs.npsEmployerSec80CCD2
        val row7FamPen = inputs.familyPensionSec57
        val row8Other = inputs.otherNewRegimeDeduction
        val row9TotalDed = row5Std + row6Nps + row7FamPen + row8Other

        val row10Balance = row4Balance - row9TotalDed
        val row11House = inputs.housePropertyIncome
        val row12OtherInc = inputs.otherIncome
        val row13TotalOtherInc = row11House + row12OtherInc

        val row14Taxable = maxOf(0L, row10Balance + row13TotalOtherInc)
        val row15Rounded = roundToNearestTen(row14Taxable)

        val slabs = config.normalizedTaxSlabs()
        val slabAmounts = LongArray(7)
        var lowerBound = 0L
        slabs.forEachIndexed { idx, rule ->
            val upper = rule.upperLimit
            val taxableInBracket = when {
                row15Rounded <= lowerBound -> 0L
                upper == null || row15Rounded <= upper -> row15Rounded - lowerBound
                else -> maxOf(0L, upper - lowerBound)
            }
            slabAmounts[idx] = (taxableInBracket * (rule.ratePercent / 100.0)).roundToLong()
            if (upper != null) {
                lowerBound = upper
            }
        }

        val slab0To4L = slabAmounts[0]
        val slab4LTo8L = slabAmounts[1]
        val slab8LTo12L = slabAmounts[2]
        val slab12LTo16L = slabAmounts[3]
        val slab16LTo20L = slabAmounts[4]
        val slab20LTo24L = slabAmounts[5]
        val slabAbove24L = slabAmounts[6]

        val row25TotalTax = slabAmounts.sum()

        val row26Rebate = when {
            config.rebate87aMaxIncome <= 0L -> 0L
            row15Rounded <= config.rebate87aMaxIncome -> row25TotalTax
            config.rebate87aMarginalCap > config.rebate87aMaxIncome &&
                row15Rounded > config.rebate87aMarginalCap -> 0L
            else -> maxOf(0L, row25TotalTax - (row15Rounded - config.rebate87aMaxIncome))
        }

        val row27BalanceTax = row25TotalTax - row26Rebate
        val row28Cess = (row27BalanceTax * (config.cessPercent / 100.0)).roundToLong()
        val row29TotalWithCess = row27BalanceTax + row28Cess
        val row30Relief89 = inputs.reliefSec89
        val row31Liability = maxOf(0L, row29TotalWithCess - row30Relief89)

        val row33UptoNov = (0..8).sumOf { rows.getOrNull(it)?.incomeTaxTds ?: 0L }
        val row34Dec = rows.getOrNull(9)?.incomeTaxTds ?: 0L
        val row35Jan = rows.getOrNull(10)?.incomeTaxTds ?: 0L
        val row36Feb = rows.getOrNull(11)?.incomeTaxTds ?: 0L
        val row37OtherBills = (12..19).sumOf { rows.getOrNull(it)?.incomeTaxTds ?: 0L }
        val row38Advance = inputs.advanceTaxOtherTds
        val row39TotalDeposited = row33UptoNov + row34Dec + row35Jan + row36Feb + row37OtherBills + row38Advance

        val payable = row31Liability - row39TotalDeposited
        val payableLabel = when {
            payable > 0L -> "Income Tax Payable (New Tax Regime)"
            payable < 0L -> "Income Tax Refundable (New Tax Regime)"
            else -> "Income Tax Payble/Refundable (New Tax Regime)"
        }

        return TaxComputationResult(
            row2GrossSalary = row2Gross,
            row3ExemptSec10_14 = row3Exempt,
            row4Balance = row4Balance,
            row5StdDeduction = row5Std,
            row6NpsEmployer = row6Nps,
            row7FamilyPensionDed = row7FamPen,
            row8OtherDeduction = row8Other,
            row9TotalDeduction = row9TotalDed,
            row10Balance = row10Balance,
            row11HousePropertyIncome = row11House,
            row12OtherIncome = row12OtherInc,
            row13TotalOtherIncome = row13TotalOtherInc,
            row14TaxableIncome = row14Taxable,
            row15RoundedIncome288A = row15Rounded,
            slab0To4L = slab0To4L,
            slab4LTo8L = slab4LTo8L,
            slab8LTo12L = slab8LTo12L,
            slab12LTo16L = slab12LTo16L,
            slab16LTo20L = slab16LTo20L,
            slab20LTo24L = slab20LTo24L,
            slabAbove24L = slabAbove24L,
            row25TotalIncomeTax = row25TotalTax,
            row26Rebate87AOrMarginalRelief = row26Rebate,
            row27BalanceTax = row27BalanceTax,
            row28Cess4Percent = row28Cess,
            row29TotalTaxWithCess = row29TotalWithCess,
            row30ReliefSec89 = row30Relief89,
            row31TotalTaxLiability = row31Liability,
            row33TdsUptoNov = row33UptoNov,
            row34TdsDec = row34Dec,
            row35TdsJan = row35Jan,
            row36TdsFeb = row36Feb,
            row37TdsOtherBills = row37OtherBills,
            row38TdsOtherThanSalary = row38Advance,
            row39TotalTaxDeposited = row39TotalDeposited,
            payableOrRefundable = payable,
            payableLabel = payableLabel
        )
    }

    /**
     * Section 10(13A) HRA exemption for Old Tax Regime:
     * Least of: (1) Actual HRA received, (2) Annual Rent Paid - 10% of (Basic + DA), (3) 40% Non-Metro or 50% Metro of (Basic + DA).
     */
    fun calculateHraExemption10_13A(
        rows: List<Ga55aRow>,
        inputs: IncomeDeductionInputs
    ): Long {
        if (inputs.oldSec10_13aHraExempt > 0L) {
            return minOf(rows.sumOf { it.hra }, inputs.oldSec10_13aHraExempt)
        }
        if (inputs.oldAnnualRentPaid <= 0L) return 0L
        val actualHra = rows.sumOf { it.hra }.coerceAtLeast(0L)
        if (actualHra <= 0L) return 0L
        val basicPlusDa = rows.sumOf { it.basicPay + it.da }.coerceAtLeast(0L)
        val rentMinusTenPct = maxOf(0L, inputs.oldAnnualRentPaid - (basicPlusDa * 0.10).roundToLong())
        val pctLimit = (basicPlusDa * if (inputs.oldIsMetroCity) 0.50 else 0.40).roundToLong()
        return minOf(actualHra, rentMinusTenPct, pctLimit).coerceAtLeast(0L)
    }

    /**
     * Verified Old Tax Regime computation for FY 2026-27 (AY 2027-28) aligned with Excel COMPUTATION sheet:
     * - Age slabs: <60 (₹2.5L Nil, 5% up to 5L, 20% 5L–10L, 30% >10L), 60–79 (₹3L Nil), 80+ (₹5L Nil)
     * - Sec 16(ia) Std Deduction ₹50,000, Sec 16(ii) Ent. Allow ₹5,000, Sec 16(iii) Prof. Tax ₹2,500, Sec 57 Family Pension ₹15,000
     * - House Property S.N. 7: Received Rent - (30% Std + 24(b) Interest max ₹2L + Municipal Tax), loss set-off capped ₹2L (Sec 71(3A))
     * - S.N. 11(A) 80C/80CCC/80CCD(1) 21-item breakdown (GA55A SI+LIC+GPF+GIS + Extra 80C) capped ₹1,50,000 + 80CCD(2) + 80CCD(1B) max ₹50,000
     * - S.N. 12 Other Chapter VI-A (80D, 80DD, 80DDB, 80E, 80G 100%/50%, 80U, 80TTA/80TTB, 80GGA, 80EEA, 80EEB)
     * - Sec 87A Rebate: up to ₹12,500 strictly if taxable income <= ₹5,00,000 (no marginal relief)
     * - 4% Cess, Sec 288A rounding (nearest ₹10), and TDS S.N. 19 split (Sep / Oct-Dec / Jan / Feb / Other)
     */
    fun calculateTaxOldRegime(
        rows: List<Ga55aRow>,
        inputs: IncomeDeductionInputs,
        config: BudgetConfig = BudgetConfig.default()
    ): OldRegimeComputationResult {
        val grossSalary = rows.sumOf { it.grossSalary }
        val hraExemption = calculateHraExemption10_13A(rows, inputs)
        val otherExempt = inputs.exemptAllowancesSec10_14.coerceAtLeast(0L)
        val totalExempt10 = hraExemption + otherExempt
        val balanceAfter10 = maxOf(0L, grossSalary - totalExempt10)

        val entAllow = inputs.oldEntertainmentAllow16ii.coerceIn(0L, 5_000L)
        val profTax = inputs.oldProfessionalTax16iii.coerceIn(0L, 2_500L)
        val familyPensionOld = inputs.familyPensionSec57.coerceIn(0L, 15_000L)
        val stdDedOld = inputs.oldStdDeduction.coerceIn(0L, 50_000L)
        val totalSec16And57 = minOf(balanceAfter10, entAllow + profTax + familyPensionOld + stdDedOld)
        val netSalaryIncome = maxOf(0L, balanceAfter10 - totalSec16And57)

        val receivedRent = inputs.oldReceivedHouseRent.coerceAtLeast(0L)
        val rent30Pct = (receivedRent * 0.30).roundToLong()
        val homeLoan24bClaimed = inputs.oldHomeLoanInterest24b.coerceIn(0L, 200_000L)
        val municipalTax = inputs.oldMunicipalHouseTax.coerceAtLeast(0L)
        val totalHpDed = rent30Pct + homeLoan24bClaimed + municipalTax
        val housePropertyNet = maxOf(-200_000L, inputs.housePropertyIncome + receivedRent - totalHpDed)

        val savingBankInt = inputs.oldSavingBankInterest.coerceAtLeast(0L)
        val otherSrc = inputs.otherIncome.coerceAtLeast(0L)
        val fdOtherInt = inputs.oldFdOtherInterest.coerceAtLeast(0L)
        val bondsInt = inputs.oldBondsInterest.coerceAtLeast(0L)
        val totalOtherInc9 = savingBankInt + otherSrc + fdOtherInt + bondsInt
        val grossTotalIncome = maxOf(0L, netSalaryIncome + housePropertyNet + totalOtherInc9)

        val ga55aSi = rows.sumOf { it.si }.coerceAtLeast(0L)
        val ga55aLic = rows.sumOf { it.lic }.coerceAtLeast(0L)
        val ga55aGpf = rows.sumOf { it.gpf }.coerceAtLeast(0L)
        val ga55aGis = rows.sumOf { it.groupInsurance }.coerceAtLeast(0L)
        val ga55a80c = ga55aSi + ga55aLic + ga55aGpf + ga55aGis

        val nsc80C = inputs.oldNsc80C.coerceAtLeast(0L)
        val ppf80C = inputs.oldPpf80C.coerceAtLeast(0L)
        val nss80C = inputs.oldNss80C.coerceAtLeast(0L)
        val ulip80C = inputs.oldUlip80C.coerceAtLeast(0L)
        val hba80C = inputs.oldHbaPrincipal80C.coerceAtLeast(0L)
        val extraLic80C = inputs.oldExtraLic80C.coerceAtLeast(0L)
        val ecpf80Ccd1 = inputs.oldEcpf80Ccd1.coerceAtLeast(0L)
        val pension80Ccc = inputs.oldPension80Ccc.coerceAtLeast(0L)
        val nscInt80C = inputs.oldNscInterest80C.coerceAtLeast(0L)
        val tuition80C = inputs.oldTuitionFee80C.coerceAtLeast(0L)
        val elss80C = inputs.oldElss80C.coerceAtLeast(0L)
        val deferred80C = inputs.oldDeferredAnnuity80C.coerceAtLeast(0L)
        val pli80C = inputs.oldPli80C.coerceAtLeast(0L)
        val mf80C = inputs.oldMutualFund80C.coerceAtLeast(0L)
        val ssy80C = inputs.oldSukanya80C.coerceAtLeast(0L)
        val fd5yr80C = inputs.oldFd5Yr80C.coerceAtLeast(0L)
        val other80c = inputs.oldExtra80C.coerceAtLeast(0L)

        val extra80cTotal = nsc80C + ppf80C + nss80C + ulip80C + hba80C + extraLic80C +
            ecpf80Ccd1 + pension80Ccc + nscInt80C + tuition80C + elss80C + deferred80C +
            pli80C + mf80C + ssy80C + fd5yr80C + other80c
        val total80cRaw = ga55a80c + extra80cTotal
        val sec80cEligible = minOf(150_000L, total80cRaw)
        val sec80ccd2 = inputs.npsEmployerSec80CCD2.coerceAtLeast(0L)
        val sec80ccd1bEligible = inputs.oldSec80CCD1B.coerceIn(0L, 50_000L)
        val totalSection11AB = sec80cEligible + sec80ccd2 + sec80ccd1bEligible

        val sec80dEligible = inputs.oldSec80D.coerceAtLeast(0L)
        val sec80ddEligible = inputs.oldSec80DD.coerceIn(0L, 125_000L)
        val sec80ddbEligible = inputs.oldSec80DDB.coerceIn(0L, 100_000L)
        val sec80eEligible = inputs.oldSec80E.coerceAtLeast(0L)
        val sec80gEligible = inputs.oldSec80GCat100.coerceAtLeast(0L) +
            (inputs.oldSec80GCat50.coerceAtLeast(0L) / 2.0).roundToLong()
        val sec80uEligible = inputs.oldSec80U.coerceIn(0L, 125_000L)
        val ttaMax = if (inputs.ageCategory == OldRegimeAgeCategory.UNDER_60) 10_000L else 50_000L
        val sec80ttaTtbEligible = inputs.oldSec80TtaTtb.coerceIn(0L, ttaMax)
        val sec80ggaEligible = inputs.oldSec80GGA.coerceAtLeast(0L)
        val sec80eeaOtherEligible = inputs.oldSec80EEA.coerceAtLeast(0L) + inputs.oldOtherChapter6A.coerceAtLeast(0L)
        val sec80eebEligible = inputs.oldSec80EEB.coerceIn(0L, 150_000L)

        val totalSection12 = sec80dEligible + sec80ddEligible + sec80ddbEligible + sec80eEligible +
            sec80gEligible + sec80uEligible + sec80ttaTtbEligible + sec80ggaEligible +
            sec80eeaOtherEligible + sec80eebEligible
        val totalChap6A = totalSection11AB + totalSection12

        val taxableRaw = maxOf(0L, grossTotalIncome - totalChap6A)
        val rounded288A = roundToNearestTen(taxableRaw)

        val exemptionLimit = inputs.ageCategory.basicExemptionLimit
        val slab5 = if (exemptionLimit < 500_000L) {
            (maxOf(0L, minOf(rounded288A, 500_000L) - exemptionLimit) * 0.05).roundToLong()
        } else 0L
        val slab20 = (maxOf(0L, minOf(rounded288A, 1_000_000L) - 500_000L) * 0.20).roundToLong()
        val slab30 = (maxOf(0L, rounded288A - 1_000_000L) * 0.30).roundToLong()
        val totalSlabTax = slab5 + slab20 + slab30

        val rebate87A = if (rounded288A <= 500_000L) minOf(totalSlabTax, 12_500L) else 0L
        val balanceTax = totalSlabTax - rebate87A
        val cess = (balanceTax * (config.cessPercent / 100.0)).roundToLong()
        val totalWithCess = balanceTax + cess
        val liability = maxOf(0L, totalWithCess - inputs.reliefSec89)

        val tdsUptoSep = (0..6).sumOf { rows.getOrNull(it)?.incomeTaxTds ?: 0L }
        val tdsOctToDec = (7..9).sumOf { rows.getOrNull(it)?.incomeTaxTds ?: 0L }
        val tdsJan = rows.getOrNull(10)?.incomeTaxTds ?: 0L
        val tdsFeb = rows.getOrNull(11)?.incomeTaxTds ?: 0L
        val tdsOtherBillsAndAdvance = (12..19).sumOf { rows.getOrNull(it)?.incomeTaxTds ?: 0L } + inputs.advanceTaxOtherTds
        val totalDeposited = tdsUptoSep + tdsOctToDec + tdsJan + tdsFeb + tdsOtherBillsAndAdvance

        val payable = liability - totalDeposited
        val payableLabel = when {
            payable > 0L -> "Income Tax Payable"
            payable < 0L -> "Income Tax Refundable"
            else -> "Income Tax Payable/Refundable"
        }

        return OldRegimeComputationResult(
            ageCategory = inputs.ageCategory,
            basicExemptionLimit = exemptionLimit,
            grossSalary = grossSalary,
            hraExemptionSec10_13A = hraExemption,
            otherExemptSec10_14 = otherExempt,
            totalExemptionsSec10 = totalExempt10,
            balanceSalaryAfterSec10 = balanceAfter10,
            entertainmentAllow16ii = entAllow,
            professionalTax16iii = profTax,
            familyPensionDedOld = familyPensionOld,
            stdDeductionSec16 = stdDedOld,
            totalSec16And57Deductions = totalSec16And57,
            netSalaryIncome = netSalaryIncome,
            receivedHouseRent = receivedRent,
            rentThirtyPercentDed = rent30Pct,
            homeLoan24bClaimed = homeLoan24bClaimed,
            municipalHouseTax = municipalTax,
            totalHousePropDeduction = totalHpDed,
            housePropertyNetIncome = housePropertyNet,
            savingBankInterest = savingBankInt,
            otherIncome = otherSrc,
            fdOtherInterest = fdOtherInt,
            bondsInterest = bondsInt,
            totalOtherIncomeSection9 = totalOtherInc9,
            grossTotalIncome = grossTotalIncome,
            ga55aSi = ga55aSi,
            ga55aLic = ga55aLic,
            nsc80C = nsc80C,
            ppf80C = ppf80C,
            nss80C = nss80C,
            ga55aGpf = ga55aGpf,
            ga55aGis = ga55aGis,
            ulip80C = ulip80C,
            hbaPrincipal80C = hba80C,
            extraLic80C = extraLic80C,
            ecpf80Ccd1 = ecpf80Ccd1,
            pension80Ccc = pension80Ccc,
            nscInterest80C = nscInt80C,
            tuitionFee80C = tuition80C,
            elss80C = elss80C,
            deferredAnnuity80C = deferred80C,
            pli80C = pli80C,
            mutualFund80C = mf80C,
            sukanya80C = ssy80C,
            fd5Yr80C = fd5yr80C,
            other80CItem = other80c,
            total80cGrossRaw = total80cRaw,
            ga55a80cSource = ga55a80c,
            extra80cManual = extra80cTotal,
            sec80cEligible = sec80cEligible,
            sec80ccd2EmployerNps = sec80ccd2,
            sec80ccd1bEligible = sec80ccd1bEligible,
            totalSection11AB = totalSection11AB,
            sec80dEligible = sec80dEligible,
            sec80ddEligible = sec80ddEligible,
            sec80ddbEligible = sec80ddbEligible,
            sec80eEligible = sec80eEligible,
            sec80gEligible = sec80gEligible,
            sec80uEligible = sec80uEligible,
            sec80ttaTtbEligible = sec80ttaTtbEligible,
            sec80ggaEligible = sec80ggaEligible,
            sec80eeaOtherEligible = sec80eeaOtherEligible,
            sec80eebEligible = sec80eebEligible,
            totalSection12Chapter6A = totalSection12,
            otherChapter6A = totalSection12 - sec80dEligible,
            totalChapter6ADeductions = totalChap6A,
            taxableIncomeRaw = taxableRaw,
            roundedTaxableIncome288A = rounded288A,
            slab0ToExemptionTax = 0L,
            slab5PercentTax = slab5,
            slab20PercentTax = slab20,
            slab30PercentTax = slab30,
            totalSlabTax = totalSlabTax,
            rebate87A = rebate87A,
            balanceTax = balanceTax,
            cess4Percent = cess,
            totalTaxWithCess = totalWithCess,
            reliefSec89 = inputs.reliefSec89,
            totalTaxLiability = liability,
            tdsUptoSep = tdsUptoSep,
            tdsOctToDec = tdsOctToDec,
            tdsJan = tdsJan,
            tdsFeb = tdsFeb,
            tdsOtherBillsAndAdvance = tdsOtherBillsAndAdvance,
            totalTaxDeposited = totalDeposited,
            payableOrRefundable = payable,
            payableLabel = payableLabel
        )
    }

    fun calculateComparison(
        rows: List<Ga55aRow>,
        inputs: IncomeDeductionInputs,
        config: BudgetConfig = BudgetConfig.default()
    ): TaxComparisonSummary {
        val newRes = calculateTaxNewRegime(rows, inputs, config)
        val oldRes = calculateTaxOldRegime(rows, inputs, config)
        return TaxComparisonSummary(
            newRegime = newRes,
            oldRegime = oldRes,
            selectedRegime = inputs.selectedRegime
        )
    }
}
