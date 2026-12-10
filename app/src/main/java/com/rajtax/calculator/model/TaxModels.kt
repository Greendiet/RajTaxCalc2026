package com.rajtax.calculator.model

data class MasterData(
    val officeName: String = "",
    val officeTan: String = "",
    val ddoName: String = "",
    val employeeName: String = "",
    val employeePost: String = "",
    val payLevel: String = "L-10",
    val serviceCadre: String = "Subordinate",
    val pan: String = "",
    val bankAccount: String = "",
    val siNumber: String = "",
    val gpfNumber: String = "",
    val siMonthlyDeduction: Long = 0L,
    val mobileNo: String = "",
    val marchBasicPay: Long = 0L,
    val hraRate: String = "10%",
    val surrenderTaken: Boolean = false,
    val surrenderBillMonth: Int? = null, // 4..12, 1..3 or null for NA
    val licMonthly: Long = 0L,
    val groupInsuranceAccidental: Long = 0L, // 0, 700, 1400, 2100
    val bonusReceived: Boolean = false,
    val hitkariNidhi: Boolean = true,
    val incrementMonth: String = "July", // "July", "January", "FixPay"
    val ccaAmount: String = "NA", // "NA", "320", "620", "1000", "1240"
    // Configurable DA% (default matches FY 2026-27 Excel utility)
    val daRateMarApr: Int = 58,
    val daRateMayOct: Int = 60,
    val daRateNovFeb: Int = 63,
    val importedFromPdf: Boolean = false
)

data class Ga55aRow(
    val rowIndex: Int, // 0..11 monthly (Mar-26..Feb-27), 12..19 special rows
    val monthNum: Int?, // 3,4,5,6,7,8,9,10,11,12,1,2 or null
    val label: String,
    val isSpecialRow: Boolean = false,
    val basicPay: Long = 0L,
    val da: Long = 0L,
    val hra: Long = 0L,
    val splPay: Long = 0L,
    val cca: Long = 0L,
    val washingAllow: Long = 0L,
    val rop: Long = 0L, // negative if ROP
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
    val billInfo: String = ""
) {
    val grossSalary: Long
        get() = basicPay + da + hra + splPay + cca + washingAllow + rop + bonus + otherAllowance

    val totalDeduction: Long
        get() = gpf + gpfLoan + si + siLoanInt + rghs + lic + groupInsurance +
            incomeTaxTds + hitkariNidhi + cmCoronaRelief + cooperative + otherDeduction

    val netPayment: Long
        get() = grossSalary - totalDeduction
}

data class Ga55aHeadings(
    val otherAllowanceTitle: String = "Other Allowance",
    val otherDeductionTitle: String = "Other Deduction",
    val bonusTitle: String = "Bonus\n2025-26",
    val surrenderArrearTitle: String = "Surrender Arrear",
    val salaryArrearTitle: String = "Salary Arrear",
    val other1Title: String = "Other 1",
    val other2Title: String = "Other 2"
)

data class IncomeDeductionInputs(
    val standardDeduction: Long = 75000L, // 0, 50000, 75000
    val exemptAllowancesSec10_14: Long = 0L,
    val npsEmployerSec80CCD2: Long = 0L,
    val familyPensionSec57: Long = 0L,
    val otherNewRegimeDeduction: Long = 0L,
    val housePropertyIncome: Long = 0L,
    val otherIncome: Long = 0L,
    val reliefSec89: Long = 0L,
    val advanceTaxOtherTds: Long = 0L
)

data class TaxComputationResult(
    val row2GrossSalary: Long,
    val row3ExemptSec10_14: Long,
    val row4Balance: Long,
    val row5StdDeduction: Long,
    val row6NpsEmployer: Long,
    val row7FamilyPensionDed: Long,
    val row8OtherDeduction: Long,
    val row9TotalDeduction: Long,
    val row10Balance: Long,
    val row11HousePropertyIncome: Long,
    val row12OtherIncome: Long,
    val row13TotalOtherIncome: Long,
    val row14TaxableIncome: Long,
    val row15RoundedIncome288A: Long,
    val slab0To4L: Long,
    val slab4LTo8L: Long,
    val slab8LTo12L: Long,
    val slab12LTo16L: Long,
    val slab16LTo20L: Long,
    val slab20LTo24L: Long,
    val slabAbove24L: Long,
    val row25TotalIncomeTax: Long,
    val row26Rebate87AOrMarginalRelief: Long,
    val row27BalanceTax: Long,
    val row28Cess4Percent: Long,
    val row29TotalTaxWithCess: Long,
    val row30ReliefSec89: Long,
    val row31TotalTaxLiability: Long,
    val row33TdsUptoNov: Long,
    val row34TdsDec: Long,
    val row35TdsJan: Long,
    val row36TdsFeb: Long,
    val row37TdsOtherBills: Long,
    val row38TdsOtherThanSalary: Long,
    val row39TotalTaxDeposited: Long,
    val payableOrRefundable: Long, // positive = Payable, negative = Refundable
    val payableLabel: String
)
