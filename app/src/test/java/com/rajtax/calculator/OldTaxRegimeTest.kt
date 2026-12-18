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
}
