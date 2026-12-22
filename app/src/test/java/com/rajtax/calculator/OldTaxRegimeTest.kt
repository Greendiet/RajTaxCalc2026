package com.rajtax.calculator

import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.SelectedTaxRegime
import org.junit.Assert.assertEquals
import org.junit.Test

class OldTaxRegimeTest {

    @Test
    fun comparison_matchesExactRupeeFiguresForNewVsOldRegime() {
        // Gross Salary = 15,08,202 with 1,50,000 in GA55A 80C (GPF+SI)
        val rows = listOf(
            Ga55aRow(
                rowIndex = 0,
                monthNum = 3,
                label = "Mar/2026",
                basicPay = 900_000L,
                da = 508_202L,
                hra = 100_000L,
                gpf = 100_000L,
                si = 50_000L
            )
        )
        val inputs = IncomeDeductionInputs(
            standardDeduction = 75_000L,
            oldStdDeduction = 50_000L
        )
        val cmp = TaxCalculationEngine.calculateComparison(rows, inputs)

        // New Regime: 15,08,202 - 75,000 = 14,33,202 -> 14,33,200 -> 94,980 + 3,799 cess = 98,779
        assertEquals(1_433_200L, cmp.newRegime.row15RoundedIncome288A)
        assertEquals(98_779L, cmp.newLiability)

        // Old Regime: 15,08,202 - 50,000 = 14,58,202; less 80C 1,50,000 = 13,08,202 -> 13,08,200
        // Tax: 12,500 + 1,00,000 + 92,460 = 2,04,960 + 8,198 cess = 2,13,158
        assertEquals(150_000L, cmp.oldRegime.sec80cEligible)
        assertEquals(1_308_200L, cmp.oldRegime.roundedTaxableIncome288A)
        assertEquals(213_158L, cmp.oldLiability)

        assertEquals(SelectedTaxRegime.NEW, cmp.recommendedRegime)
        assertEquals(114_379L, cmp.savingsAmount)
    }

    @Test
    fun oldRegime_enforces87ACliffAtFiveLakhAndAgeSlabsAndCaps() {
        // Exactly ₹5,50,000 Gross -> 5,00,000 taxable -> 87A rebate ₹12,500 -> Nil tax
        val row5L = listOf(Ga55aRow(rowIndex = 0, monthNum = 3, label = "Mar", basicPay = 550_000L))
        val resNil = TaxCalculationEngine.calculateTaxOldRegime(
            row5L,
            IncomeDeductionInputs(oldStdDeduction = 50_000L, ageCategory = OldRegimeAgeCategory.UNDER_60)
        )
        assertEquals(500_000L, resNil.roundedTaxableIncome288A)
        assertEquals(12_500L, resNil.rebate87A)
        assertEquals(0L, resNil.totalTaxLiability)

        // ₹5,51,000 Gross -> 5,01,000 taxable -> NO 87A marginal relief in Old Regime!
        // Slab tax: 5% on 2.5L (12,500) + 20% on 1,000 (200) = 12,700 + 4% cess (508) = 13,208
        val rowAbove5L = listOf(Ga55aRow(rowIndex = 0, monthNum = 3, label = "Mar", basicPay = 551_000L))
        val resCliff = TaxCalculationEngine.calculateTaxOldRegime(
            rowAbove5L,
            IncomeDeductionInputs(oldStdDeduction = 50_000L, ageCategory = OldRegimeAgeCategory.UNDER_60)
        )
        assertEquals(0L, resCliff.rebate87A)
        assertEquals(12_700L, resCliff.balanceTax)
        assertEquals(13_208L, resCliff.totalTaxLiability) // 12,700 + 508 cess

        // Senior citizen (60-79): Basic exemption 3,00,000 on 6,50,000 taxable -> 5% on 2L (10,000) + 20% on 1.5L (30,000) = 40,000 + 1,600 cess
        val rowSenior = listOf(Ga55aRow(rowIndex = 0, monthNum = 3, label = "Mar", basicPay = 700_000L))
        val resSenior = TaxCalculationEngine.calculateTaxOldRegime(
            rowSenior,
            IncomeDeductionInputs(oldStdDeduction = 50_000L, ageCategory = OldRegimeAgeCategory.SENIOR_60_80)
        )
        assertEquals(10_000L, resSenior.slab5PercentTax)
        assertEquals(30_000L, resSenior.slab20PercentTax)
        assertEquals(41_600L, resSenior.totalTaxLiability)

        // Super Senior citizen (80+): 0-5L Nil, 20% on 1.5L = 30,000 + 1,200 cess
        val resSuper = TaxCalculationEngine.calculateTaxOldRegime(
            rowSenior,
            IncomeDeductionInputs(oldStdDeduction = 50_000L, ageCategory = OldRegimeAgeCategory.SUPER_SENIOR_80_PLUS)
        )
        assertEquals(0L, resSuper.slab5PercentTax)
        assertEquals(30_000L, resSuper.slab20PercentTax)
        assertEquals(31_200L, resSuper.totalTaxLiability)
    }

    @Test
    fun oldRegime_withHraHomeLoan80DAnd80CCD1BCanBeatNewRegime() {
        val rows = listOf(
            Ga55aRow(
                rowIndex = 0,
                monthNum = 3,
                label = "Mar/2026",
                basicPay = 1_000_000L,
                da = 500_000L,
                hra = 240_000L,
                gpf = 120_000L,
                si = 50_000L // GA55A 80C = 1,70,000 -> capped at 1,50,000
            )
        )
        val inputs = IncomeDeductionInputs(
            oldAnnualRentPaid = 400_000L, // 4,00,000 - 10% of 15,00,000 (1,50,000) = 2,50,000 -> capped to actual HRA 2,40,000
            oldHomeLoanInterest24b = 250_000L, // capped at 2,00,000
            oldExtra80C = 50_000L, // still capped at 1,50,000
            oldSec80CCD1B = 60_000L, // capped at 50,000
            oldSec80D = 45_000L
        )
        val cmp = TaxCalculationEngine.calculateComparison(rows, inputs)

        assertEquals(240_000L, cmp.oldRegime.hraExemptionSec10_13A)
        assertEquals(200_000L, cmp.oldRegime.homeLoan24bClaimed)
        assertEquals(150_000L, cmp.oldRegime.sec80cEligible)
        assertEquals(50_000L, cmp.oldRegime.sec80ccd1bEligible)
        assertEquals(45_000L, cmp.oldRegime.sec80dEligible)
        // New: 16,65,000 -> 1,38,320 vs Old: 10,05,000 -> 1,18,560
        assertEquals(138_320L, cmp.newLiability)
        assertEquals(118_560L, cmp.oldLiability)
        assertEquals(SelectedTaxRegime.OLD, cmp.recommendedRegime)
    }

    @Test
    fun oldRegime_matchesExcelComputationDetailedFieldsAndSec89FloorAndTdsSplit() {
        val monthlyRows = (0..11).map { idx ->
            val monthNum = ((idx + 2) % 12) + 1
            Ga55aRow(
                rowIndex = idx,
                monthNum = monthNum,
                label = "M$monthNum",
                basicPay = 61_300L,
                da = 35_000L,
                hra = 6_130L,
                si = 5_000L,
                gpf = 6_000L,
                lic = 1_000L,
                incomeTaxTds = 1_000L
            )
        } + listOf(
            Ga55aRow(rowIndex = 12, monthNum = null, label = "Bonus", isSpecialRow = true, bonus = 6_774L, incomeTaxTds = 500L)
        )

        val inputs = IncomeDeductionInputs(
            ageCategory = OldRegimeAgeCategory.UNDER_60,
            oldStdDeduction = 50_000L,
            oldEntertainmentAllow16ii = 6_000L, // capped at 5,000
            oldProfessionalTax16iii = 3_000L, // capped at 2,500
            oldReceivedHouseRent = 100_000L, // 30% = 30,000
            oldMunicipalHouseTax = 10_000L,
            oldHomeLoanInterest24b = 250_000L, // capped 2,00,000 -> 1,00,000 - (30,000 + 2,00,000 + 10,000) = -1,40,000
            oldSavingBankInterest = 12_000L,
            oldFdOtherInterest = 20_000L,
            oldBondsInterest = 8_000L,
            oldPpf80C = 20_000L,
            oldSukanya80C = 30_000L, // GA55A 80C = (5k+6k+1k)*12 = 1,44,000 -> total raw = 1,94,000 -> capped 1,50,000
            oldSec80GCat100 = 10_000L,
            oldSec80GCat50 = 10_000L, // 10,000 + 5,000 = 15,000
            oldSec80TtaTtb = 15_000L, // <60 capped at 10,000
            advanceTaxOtherTds = 2_000L
        )

        val old = TaxCalculationEngine.calculateTaxOldRegime(monthlyRows, inputs)
        assertEquals(5_000L, old.entertainmentAllow16ii)
        assertEquals(2_500L, old.professionalTax16iii)
        assertEquals(30_000L, old.rentThirtyPercentDed)
        assertEquals(240_000L, old.totalHousePropDeduction)
        assertEquals(-140_000L, old.housePropertyNetIncome)
        assertEquals(40_000L, old.totalOtherIncomeSection9)
        assertEquals(144_000L, old.ga55a80cSource)
        assertEquals(194_000L, old.total80cGrossRaw)
        assertEquals(150_000L, old.sec80cEligible)
        assertEquals(15_000L, old.sec80gEligible)
        assertEquals(10_000L, old.sec80ttaTtbEligible)

        // TDS Row 19 split: Sep (0..6 = 7*1000), Oct-Dec (7..9 = 3*1000), Jan (10 = 1000), Feb (11 = 1000), Other+Adv (500 + 2000)
        assertEquals(7_000L, old.tdsUptoSep)
        assertEquals(3_000L, old.tdsOctToDec)
        assertEquals(1_000L, old.tdsJan)
        assertEquals(1_000L, old.tdsFeb)
        assertEquals(2_500L, old.tdsOtherBillsAndAdvance)
        assertEquals(14_500L, old.totalTaxDeposited)

        // Sec 71(3A) ₹2L house property loss cap + Sec 89 zero-floor check in both regimes
        val capTestInputs = inputs.copy(
            oldReceivedHouseRent = 0L,
            oldHomeLoanInterest24b = 200_000L,
            housePropertyIncome = -100_000L, // -3,00,000 raw -> clamped at -2,00,000
            reliefSec89 = 999_999L
        )
        val cmpFloor = TaxCalculationEngine.calculateComparison(monthlyRows, capTestInputs)
        assertEquals(-200_000L, cmpFloor.oldRegime.housePropertyNetIncome)
        assertEquals(0L, cmpFloor.newLiability)
        assertEquals(0L, cmpFloor.oldLiability)
    }

    @Test
    fun oldRegime_caps80DAtOneLakhAndUsesBudgetConfigCess() {
        val rows = listOf(
            Ga55aRow(rowIndex = 0, monthNum = 3, label = "Mar/2026", basicPay = 1_200_000L)
        )
        val inputs = IncomeDeductionInputs(
            oldStdDeduction = 50_000L,
            oldSec80D = 150_000L, // clamped at 1,00,000
            ageCategory = OldRegimeAgeCategory.UNDER_60
        )
        val cfg5Cess = com.rajtax.calculator.model.BudgetConfig(cessPercent = 5)
        val res = TaxCalculationEngine.calculateTaxOldRegime(rows, inputs, config = cfg5Cess)

        // 12,00,000 - 50,000 - 1,00,000 = 10,50,000 taxable
        // Slab: 0 + 12,500 (5% of 2.5L) + 1,00,000 (20% of 5L) + 15,000 (30% of 50k) = 1,27,500
        // 5% cess = 6,375 -> Total = 1,33,875
        assertEquals(100_000L, res.sec80dEligible)
        assertEquals(1_050_000L, res.roundedTaxableIncome288A)
        assertEquals(127_500L, res.totalSlabTax)
        assertEquals(6_375L, res.cess4Percent)
        assertEquals(133_875L, res.totalTaxLiability)
    }
}
