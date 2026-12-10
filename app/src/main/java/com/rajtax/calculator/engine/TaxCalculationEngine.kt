package com.rajtax.calculator.engine

import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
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
     * Exact Excel MROUND(ROUND(1.03 * basic, 0), 100) for increment calculation.
     */
    fun nextIncrementBasic(currentBasic: Long): Long {
        if (currentBasic <= 0L) return 0L
        val raw = (currentBasic * 1.03).roundToLong()
        return ((raw + 50L) / 100L) * 100L
    }

    /**
     * Exact Excel GPF/GPF2004 slab formula from GA55A!N8:N19.
     */
    fun calculateGpf(basicPay: Long): Long {
        return when {
            basicPay <= 0L -> 0L
            basicPay < 23101L -> 1450L
            basicPay < 28501L -> 1625L
            basicPay < 38501L -> 2100L
            basicPay < 51501L -> 2850L
            basicPay < 62001L -> 3575L
            basicPay < 72001L -> 4200L
            basicPay < 80001L -> 4800L
            basicPay < 116001L -> 6150L
            basicPay < 167001L -> 8900L
            else -> 10500L
        }
    }

    /**
     * Exact Excel RGHS slab formula from GA55A!R8:R19.
     */
    fun calculateRghs(basicPay: Long): Long {
        return when {
            basicPay <= 0L -> 0L
            basicPay < 18001L -> 265L
            basicPay < 33501L -> 440L
            basicPay < 54001L -> 658L
            else -> 875L
        }
    }

    fun parseHraRate(hraRate: String): Double {
        return when (hraRate) {
            "10%" -> 0.10
            "20%" -> 0.20
            "30%" -> 0.30
            else -> 0.0
        }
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
        existingRows: List<Ga55aRow> = emptyList()
    ): List<Ga55aRow> {
        val existingByIndex = existingRows.associateBy { it.rowIndex }
        val isFixPay = master.incrementMonth == "FixPay"
        val hraFactor = parseHraRate(master.hraRate)
        val cca = parseCca(master.ccaAmount)
        val monthlyRows = mutableListOf<Ga55aRow>()

        var runningBasic = master.marchBasicPay
        MONTH_DEFS.forEachIndexed { idx, (monthNum, label) ->
            if (idx == 4 && master.incrementMonth == "July") { // Row 12 (month 7)
                runningBasic = nextIncrementBasic(runningBasic)
            } else if (idx == 10 && master.incrementMonth == "January") { // Row 18 (month 1)
                runningBasic = nextIncrementBasic(runningBasic)
            }

            val daPct = daPercentForMonth(monthNum, master)
            val da = if (isFixPay) 0L else (runningBasic * daPct / 100.0).roundToLong()
            val hra = if (isFixPay || hraFactor == 0.0) 0L else (runningBasic * hraFactor).roundToLong()
            val si = if (isFixPay) 0L else master.siMonthlyDeduction
            val rghs = calculateRghs(runningBasic)
            val gis = if (monthNum == 4) master.groupInsuranceAccidental else 0L
            val hitkari = if (monthNum == 12 && master.hitkariNidhi) {
                if (master.serviceCadre == "State Service") 500L else 250L
            } else 0L

            val prev = existingByIndex[idx]
            val gpf = resolveGpfForAutoFill(master, prev, calculateGpf(runningBasic))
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

        // Row 23 (idx 15): Bonus 2025-26
        val bonusAmt = if (master.bonusReceived) 6774L else 0L
        val bonusGpf = if (bonusAmt > 0L) (bonusAmt * 0.25).roundToLong() else 0L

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
                rowIndex = 12, monthNum = null, label = "DA Arrear\n1/26 to 4/26", isSpecialRow = true,
                da = daArrear1To4, gpf = resolveGpfForAutoFill(master, prev12, daArrear1To4),
                incomeTaxTds = prev12?.incomeTaxTds ?: 0L, billInfo = prev12?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 13, monthNum = null, label = "DA Arrear\n7/26 to 10/26", isSpecialRow = true,
                da = daArrear7To10, gpf = resolveGpfForAutoFill(master, prev13, daArrear7To10),
                incomeTaxTds = prev13?.incomeTaxTds ?: 0L, billInfo = prev13?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 14, monthNum = null, label = "Surrender\n2026-27", isSpecialRow = true,
                basicPay = surrenderBasic, da = surrenderDa,
                gpf = resolveGpfForAutoFill(master, prev14, 0L),
                incomeTaxTds = prev14?.incomeTaxTds ?: 0L, billInfo = prev14?.billInfo ?: ""
            ),
            Ga55aRow(
                rowIndex = 15, monthNum = null, label = "Bonus\n2025-26", isSpecialRow = true,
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

    /**
     * Excel ROUND(value, -1): round to nearest 10 (half away from zero).
     */
    fun roundToNearestTen(value: Long): Long {
        if (value <= 0L) return 0L
        return ((value + 5L) / 10L) * 10L
    }

    /**
     * Exact New Tax Regime FY 2026-27 computation matching Tax (New Regime) sheet rows 2..43.
     */
    fun calculateTaxNewRegime(
        rows: List<Ga55aRow>,
        inputs: IncomeDeductionInputs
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

        val slab0To4L = 0L
        val slab4LTo8L = when {
            row15Rounded <= 400_000L -> 0L
            row15Rounded > 800_000L -> 20_000L
            else -> ((row15Rounded - 400_000L) * 0.05).roundToLong()
        }
        val slab8LTo12L = when {
            row15Rounded <= 800_000L -> 0L
            row15Rounded > 1_200_000L -> 40_000L
            else -> ((row15Rounded - 800_000L) * 0.10).roundToLong()
        }
        val slab12LTo16L = when {
            row15Rounded <= 1_200_000L -> 0L
            row15Rounded > 1_600_000L -> 60_000L
            else -> ((row15Rounded - 1_200_000L) * 0.15).roundToLong()
        }
        val slab16LTo20L = when {
            row15Rounded <= 1_600_000L -> 0L
            row15Rounded > 2_000_000L -> 80_000L
            else -> ((row15Rounded - 1_600_000L) * 0.20).roundToLong()
        }
        val slab20LTo24L = when {
            row15Rounded <= 2_000_000L -> 0L
            row15Rounded > 2_400_000L -> 100_000L
            else -> ((row15Rounded - 2_000_000L) * 0.25).roundToLong()
        }
        val slabAbove24L = if (row15Rounded <= 2_400_000L) 0L else {
            ((row15Rounded - 2_400_000L) * 0.30).roundToLong()
        }

        val row25TotalTax = slab0To4L + slab4LTo8L + slab8LTo12L +
            slab12LTo16L + slab16LTo20L + slab20LTo24L + slabAbove24L

        // Exact Excel formula: =IF(N18<1200001, N28, IF(N18>1270584, 0, N28-(N18-1200000)))
        val row26Rebate = when {
            row15Rounded <= 1_200_000L -> row25TotalTax
            row15Rounded > 1_270_584L -> 0L
            else -> maxOf(0L, row25TotalTax - (row15Rounded - 1_200_000L))
        }

        val row27BalanceTax = row25TotalTax - row26Rebate
        val row28Cess = (row27BalanceTax * 0.04).roundToLong()
        val row29TotalWithCess = row27BalanceTax + row28Cess
        val row30Relief89 = inputs.reliefSec89
        val row31Liability = row29TotalWithCess - row30Relief89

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
}
