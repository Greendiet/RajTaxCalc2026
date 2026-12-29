package com.rajtax.calculator

import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
import org.junit.Assert.assertEquals
import org.junit.Test

class TaxEngineTest {

    @Test
    fun sampleWorkbook_matchesExactExcelTotalsAndTax() {
        val master = MasterData(
            officeName = "Principal, Govt. Sr. Secondary School Todaraisingh (Tonk)",
            officeTan = "AAAAXXXXXA",
            ddoName = ":------------------",
            employeeName = "Chandra Prakash Kurmi",
            employeePost = "Vice Principal",
            payLevel = "L-14",
            serviceCadre = "State Service",
            pan = "AAAAAXXXXA",
            bankAccount = "9XXXXXXXXXXXXX9",
            siNumber = "74XXX7",
            gpfNumber = "8XXXXX8",
            siMonthlyDeduction = 7000L,
            mobileNo = "9XXXXXXXX1",
            marchBasicPay = 92700L,
            hraRate = "10%",
            surrenderTaken = true,
            surrenderBillMonth = 10,
            licMonthly = 3804L,
            groupInsuranceAccidental = 1400L,
            bonusReceived = false,
            hitkariNidhi = true,
            incrementMonth = "July",
            ccaAmount = "NA"
        )

        val generated = TaxCalculationEngine.generateGa55aRows(master).map { row ->
            if (!row.isSpecialRow) row.copy(incomeTaxTds = 15000L) else row
        }

        // Verify GA55A Totals against Excel TOTAL row (Row 28)
        assertEquals(1182550L, generated.sumOf { it.basicPay })
        assertEquals(737591L, generated.sumOf { it.da })
        assertEquals(113480L, generated.sumOf { it.hra })
        assertEquals(2033621L, generated.sumOf { it.grossSalary })
        assertEquals(94109L, generated.sumOf { it.gpf })
        assertEquals(84000L, generated.sumOf { it.si })
        assertEquals(10500L, generated.sumOf { it.rghs })
        assertEquals(45648L, generated.sumOf { it.lic })
        assertEquals(1400L, generated.sumOf { it.groupInsurance })
        assertEquals(180000L, generated.sumOf { it.incomeTaxTds })
        assertEquals(500L, generated.sumOf { it.hitkariNidhi })
        assertEquals(416157L, generated.sumOf { it.totalDeduction })
        assertEquals(1617464L, generated.sumOf { it.netPayment })

        // Verify Tax (New Regime) Sheet outputs
        val tax = TaxCalculationEngine.calculateTaxNewRegime(
            generated,
            IncomeDeductionInputs(standardDeduction = 75000L)
        )
        assertEquals(2033621L, tax.row2GrossSalary)
        assertEquals(75000L, tax.row9TotalDeduction)
        assertEquals(1958621L, tax.row14TaxableIncome)
        assertEquals(1958620L, tax.row15RoundedIncome288A)
        assertEquals(0L, tax.slab0To4L)
        assertEquals(20000L, tax.slab4LTo8L)
        assertEquals(40000L, tax.slab8LTo12L)
        assertEquals(60000L, tax.slab12LTo16L)
        assertEquals(71724L, tax.slab16LTo20L)
        assertEquals(191724L, tax.row25TotalIncomeTax)
        assertEquals(0L, tax.row26Rebate87AOrMarginalRelief)
        assertEquals(7669L, tax.row28Cess4Percent)
        assertEquals(199393L, tax.row31TotalTaxLiability)
        assertEquals(135000L, tax.row33TdsUptoNov)
        assertEquals(15000L, tax.row34TdsDec)
        assertEquals(15000L, tax.row35TdsJan)
        assertEquals(15000L, tax.row36TdsFeb)
        assertEquals(180000L, tax.row39TotalTaxDeposited)
        assertEquals(19393L, tax.payableOrRefundable)
    }

    @Test
    fun rebate87A_andMarginalRelief_matchNewRegimeRules() {
        // 12,00,000 taxable -> 0 tax after 87A rebate
        val rows12L = listOf(
            com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2026", basicPay = 1_275_000L)
        )
        val tax12L = TaxCalculationEngine.calculateTaxNewRegime(
            rows12L, IncomeDeductionInputs(standardDeduction = 75000L)
        )
        assertEquals(1_200_000L, tax12L.row15RoundedIncome288A)
        assertEquals(60_000L, tax12L.row25TotalIncomeTax)
        assertEquals(60_000L, tax12L.row26Rebate87AOrMarginalRelief)
        assertEquals(0L, tax12L.row31TotalTaxLiability)

        // 12,20,000 taxable -> marginal relief caps tax before cess at 20,000
        val rows12_2L = listOf(
            com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2026", basicPay = 1_295_000L)
        )
        val tax12_2L = TaxCalculationEngine.calculateTaxNewRegime(
            rows12_2L, IncomeDeductionInputs(standardDeduction = 75000L)
        )
        assertEquals(1_220_000L, tax12_2L.row15RoundedIncome288A)
        assertEquals(63_000L, tax12_2L.row25TotalIncomeTax)
        assertEquals(43_000L, tax12_2L.row26Rebate87AOrMarginalRelief)
        assertEquals(20_000L, tax12_2L.row27BalanceTax)
        assertEquals(800L, tax12_2L.row28Cess4Percent)
        assertEquals(20_800L, tax12_2L.row31TotalTaxLiability)
    }

    @Test
    fun indianFormat_formatsNumbersInIndianStyle() {
        assertEquals("0", IndianFormat.format(0L))
        assertEquals("500", IndianFormat.format(500L))
        assertEquals("1,400", IndianFormat.format(1400L))
        assertEquals("19,393", IndianFormat.format(19393L))
        assertEquals("1,90,000", IndianFormat.format(190000L))
        assertEquals("20,33,621", IndianFormat.format(2033621L))
        assertEquals("-1,90,000", IndianFormat.format(-190000L))
    }

    @Test
    fun autoFill_preservesPdfGpfWhenImportedFromPdf() {
        val existingPdfRows = listOf(
            com.rajtax.calculator.model.Ga55aRow(
                rowIndex = 0, monthNum = 3, label = "Mar/2026",
                basicPay = 35800L, gpf = 5000L
            ),
            com.rajtax.calculator.model.Ga55aRow(
                rowIndex = 9, monthNum = 12, label = "Dec/2026",
                basicPay = 0L, gpf = 0L
            ),
            com.rajtax.calculator.model.Ga55aRow(
                rowIndex = 15, monthNum = null, label = "Bonus\n2025-26",
                isSpecialRow = true, bonus = 6774L, gpf = 2000L
            )
        )

        val pdfMaster = MasterData(
            marchBasicPay = 35800L,
            incrementMonth = "July",
            bonusReceived = true,
            importedFromPdf = true
        )
        val regeneratedFromPdf = TaxCalculationEngine.generateGa55aRows(pdfMaster, existingPdfRows)
        assertEquals(5000L, regeneratedFromPdf[0].gpf)
        assertEquals(2000L, regeneratedFromPdf[15].gpf)
        assertEquals(TaxCalculationEngine.calculateGpf(regeneratedFromPdf[9].basicPay), regeneratedFromPdf[9].gpf)

        val manualMaster = pdfMaster.copy(importedFromPdf = false)
        val regeneratedManual = TaxCalculationEngine.generateGa55aRows(manualMaster, existingPdfRows)
        assertEquals(2100L, regeneratedManual[0].gpf)
    }

    @Test
    fun mergeSelectiveAutoFillRows_keepsUntickedRowsUnchanged() {
        val oldRows = listOf(
            com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2026", basicPay = 35800L, da = 20000L, gpf = 5000L),
            com.rajtax.calculator.model.Ga55aRow(1, 4, "Apr/2026", basicPay = 35800L, da = 20000L, gpf = 5000L)
        )
        val newRows = listOf(
            com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2026", basicPay = 35800L, da = 20764L, gpf = 5000L),
            com.rajtax.calculator.model.Ga55aRow(1, 4, "Apr/2026", basicPay = 35800L, da = 20764L, gpf = 5000L)
        )

        // User unticks row 0 (keeps old DA 20000) and keeps row 1 checked (updates DA to 20764)
        val merged = TaxCalculationEngine.mergeSelectiveAutoFillRows(
            existingRows = oldRows,
            generatedRows = newRows,
            changedRowIndices = setOf(0, 1),
            selectedRowIndices = setOf(1)
        )
        assertEquals(20000L, merged[0].da)
        assertEquals(20764L, merged[1].da)
    }

    @Test
    fun budgetConfig_overridesFySlabsBonusAndRatesCleanly() {
        val futureConfig = com.rajtax.calculator.model.BudgetConfig(
            startYear = 2027,
            defaultHraRate = "12%",
            hraOptions = listOf("NA", "12%", "24%", "36%"),
            bonusAmount = 7500L,
            bonusGpfPercent = 20,
            rebate87aMaxIncome = 1_300_000L,
            rebate87aMarginalCap = 0L, // dynamic marginal relief
            cessPercent = 5,
            taxSlabs = listOf(
                com.rajtax.calculator.model.TaxSlabRule(500_000L, 0),
                com.rajtax.calculator.model.TaxSlabRule(1_000_000L, 5),
                com.rajtax.calculator.model.TaxSlabRule(1_500_000L, 10),
                com.rajtax.calculator.model.TaxSlabRule(2_000_000L, 15),
                com.rajtax.calculator.model.TaxSlabRule(2_500_000L, 20),
                com.rajtax.calculator.model.TaxSlabRule(3_000_000L, 25),
                com.rajtax.calculator.model.TaxSlabRule(null, 30)
            )
        )
        assertEquals("2027-28", futureConfig.fyLabel)
        val master = MasterData(marchBasicPay = 50000L, hraRate = futureConfig.defaultHraRate, bonusReceived = true)
        val rows = TaxCalculationEngine.generateGa55aRows(master, config = futureConfig)
        assertEquals("Mar/2027", rows[0].label)
        assertEquals("Feb/2028", rows[11].label)
        assertEquals(6000L, rows[0].hra) // 12% of 50000
        assertEquals(7500L, rows[15].bonus)
        assertEquals(1500L, rows[15].gpf) // 20% of 7500

        // Income 13,00,000 -> under 13L 87A limit -> 0 tax liability
        val rows13L = listOf(com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2027", basicPay = 1_375_000L))
        val tax13L = TaxCalculationEngine.calculateTaxNewRegime(
            rows13L, IncomeDeductionInputs(standardDeduction = 75_000L), config = futureConfig
        )
        assertEquals(55_000L, tax13L.row25TotalIncomeTax) // 500k*5% + 300k*10%
        assertEquals(55_000L, tax13L.row26Rebate87AOrMarginalRelief)
        assertEquals(0L, tax13L.row31TotalTaxLiability)

        // Income 14,00,000 -> tax = 25k + 40k = 65k, excess = 100k -> marginal relief 0, cess 5% = 3,250
        val rows14L = listOf(com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2027", basicPay = 1_475_000L))
        val tax14L = TaxCalculationEngine.calculateTaxNewRegime(
            rows14L, IncomeDeductionInputs(standardDeduction = 75_000L), config = futureConfig
        )
        assertEquals(65_000L, tax14L.row25TotalIncomeTax)
        assertEquals(0L, tax14L.row26Rebate87AOrMarginalRelief)
        assertEquals(3_250L, tax14L.row28Cess4Percent)
        assertEquals(68_250L, tax14L.row31TotalTaxLiability)
    }

    @Test
    fun autoFill_updatesCcaFromMasterAndUsesFixedPayableLabelSpelling() {
        val existingRows = listOf(
            com.rajtax.calculator.model.Ga55aRow(rowIndex = 0, monthNum = 3, label = "Mar/2026", basicPay = 35800L, cca = 0L)
        )
        val masterWithCca = MasterData(marchBasicPay = 35800L, ccaAmount = "620")
        val updatedRows = TaxCalculationEngine.generateGa55aRows(masterWithCca, existingRows)
        assertEquals(620L, updatedRows[0].cca)
        assertEquals(620L, updatedRows[11].cca)

        val nilTax = TaxCalculationEngine.calculateTaxNewRegime(
            listOf(com.rajtax.calculator.model.Ga55aRow(0, 3, "Mar/2026", basicPay = 500_000L)),
            IncomeDeductionInputs(standardDeduction = 75_000L)
        )
        assertEquals(0L, nilTax.payableOrRefundable)
        assertEquals("Income Tax Payable/Refundable (New Tax Regime)", nilTax.payableLabel)
    }
}
