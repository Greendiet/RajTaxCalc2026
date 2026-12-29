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

enum class SelectedTaxRegime(val titleHi: String) {
    NEW("नई कर व्यवस्था (New Regime)"),
    OLD("पुरानी कर व्यवस्था (Old Regime)")
}

enum class OldRegimeAgeCategory(val labelHi: String, val basicExemptionLimit: Long) {
    UNDER_60("< 60 वर्ष (सामान्य)", 250_000L),
    SENIOR_60_80("60–79 वर्ष (वरिष्ठ नागरिक)", 300_000L),
    SUPER_SENIOR_80_PLUS("80+ वर्ष (अति-वरिष्ठ)", 500_000L)
}

data class IncomeDeductionInputs(
    val standardDeduction: Long = 75000L, // 0, 50000, 75000 (New Regime)
    val exemptAllowancesSec10_14: Long = 0L,
    val npsEmployerSec80CCD2: Long = 0L,
    val familyPensionSec57: Long = 0L,
    val otherNewRegimeDeduction: Long = 0L,
    val housePropertyIncome: Long = 0L,
    val otherIncome: Long = 0L,
    val reliefSec89: Long = 0L,
    val advanceTaxOtherTds: Long = 0L,
    // Old Tax Regime parameters (FY 2026-27 / AY 2027-28)
    val selectedRegime: SelectedTaxRegime = SelectedTaxRegime.NEW,
    val ageCategory: OldRegimeAgeCategory = OldRegimeAgeCategory.UNDER_60,
    val oldStdDeduction: Long = 50000L, // Sec 16(ia) max ₹50,000 in Old Regime
    val oldAnnualRentPaid: Long = 0L, // Auto-calculates Sec 10(13A) HRA exemption if > 0
    val oldIsMetroCity: Boolean = false,
    val oldSec10_13aHraExempt: Long = 0L, // Direct HRA exemption override if > 0
    val oldHomeLoanInterest24b: Long = 0L, // Sec 24(b) up to ₹2,00,000 (Self-Occupied)
    val oldExtra80C: Long = 0L, // Extra 80C (PPF/NSC/ELSS/Tuition/HL Principal) added to GA55A GPF+SI+LIC+GIS
    val oldSec80CCD1B: Long = 0L, // Voluntary NPS up to ₹50,000 over & above 80C
    val oldSec80D: Long = 0L, // Medical Insurance / Health (80D)
    val oldOtherChapter6A: Long = 0L, // Backward-compatible misc Chapter VI-A (added to 80EEA/Others)
    // Excel COMPUTATION & Extra Ded. (Old Regime detailed format)
    val oldEntertainmentAllow16ii: Long = 0L, // 5(i) Sec 16(ii) max ₹5,000
    val oldProfessionalTax16iii: Long = 0L, // 5(ii) Sec 16(iii) max ₹2,500
    val oldReceivedHouseRent: Long = 0L, // 7(a) प्राप्त किराया (30% auto deduction)
    val oldMunicipalHouseTax: Long = 0L, // 7(b) गृह कर (Municipal Tax)
    val oldSavingBankInterest: Long = 0L, // S.N. 8 बचत खाते पर ब्याज
    val oldFdOtherInterest: Long = 0L, // S.N. 9 एफडी व अन्य जमा पर ब्याज
    val oldBondsInterest: Long = 0L, // S.N. 9 Bonds से ब्याज
    // Detailed 80C items (iii..xxi; i=SI, ii=Salary LIC, vi=GPF, vii=GIS auto from GA55A)
    val oldNsc80C: Long = 0L, // (iii)
    val oldPpf80C: Long = 0L, // (iv)
    val oldNss80C: Long = 0L, // (v)
    val oldUlip80C: Long = 0L, // (viii)
    val oldHbaPrincipal80C: Long = 0L, // (ix)
    val oldExtraLic80C: Long = 0L, // (x)
    val oldEcpf80Ccd1: Long = 0L, // (xi)
    val oldPension80Ccc: Long = 0L, // (xii)
    val oldNscInterest80C: Long = 0L, // (xiii)
    val oldTuitionFee80C: Long = 0L, // (xiv)
    val oldElss80C: Long = 0L, // (xv)
    val oldDeferredAnnuity80C: Long = 0L, // (xvi)
    val oldPli80C: Long = 0L, // (xvii)
    val oldMutualFund80C: Long = 0L, // (xviii)
    val oldSukanya80C: Long = 0L, // (xix)
    val oldFd5Yr80C: Long = 0L, // (xx)
    // Detailed Other Chapter VI-A items (Section 12 items 1..10)
    val oldSec80DD: Long = 0L, // 12(2)
    val oldSec80DDB: Long = 0L, // 12(3)
    val oldSec80E: Long = 0L, // 12(4)
    val oldSec80GCat100: Long = 0L, // 12(5a) 100% category donation
    val oldSec80GCat50: Long = 0L, // 12(5b) 50% category donation
    val oldSec80U: Long = 0L, // 12(6)
    val oldSec80TtaTtb: Long = 0L, // 12(7) 80TTA (<60 max 10k) / 80TTB (60+ max 50k)
    val oldSec80GGA: Long = 0L, // 12(8)
    val oldSec80EEA: Long = 0L, // 12(9)
    val oldSec80EEB: Long = 0L // 12(10)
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

data class OldRegimeComputationResult(
    val ageCategory: OldRegimeAgeCategory,
    val basicExemptionLimit: Long,
    val grossSalary: Long,
    val hraExemptionSec10_13A: Long,
    val otherExemptSec10_14: Long,
    val totalExemptionsSec10: Long,
    val balanceSalaryAfterSec10: Long,
    val entertainmentAllow16ii: Long,
    val professionalTax16iii: Long,
    val familyPensionDedOld: Long, // Max ₹15,000 in Old Regime
    val stdDeductionSec16: Long, // Max ₹50,000 in Old Regime
    val totalSec16And57Deductions: Long,
    val netSalaryIncome: Long,
    val receivedHouseRent: Long,
    val rentThirtyPercentDed: Long,
    val homeLoan24bClaimed: Long,
    val municipalHouseTax: Long,
    val totalHousePropDeduction: Long,
    val housePropertyNetIncome: Long,
    val savingBankInterest: Long,
    val otherIncome: Long,
    val fdOtherInterest: Long,
    val bondsInterest: Long,
    val totalOtherIncomeSection9: Long,
    val grossTotalIncome: Long,
    // Section 11(A) 80C breakdown (i..xxi)
    val ga55aSi: Long,
    val ga55aLic: Long,
    val nsc80C: Long,
    val ppf80C: Long,
    val nss80C: Long,
    val ga55aGpf: Long,
    val ga55aGis: Long,
    val ulip80C: Long,
    val hbaPrincipal80C: Long,
    val extraLic80C: Long,
    val ecpf80Ccd1: Long,
    val pension80Ccc: Long,
    val nscInterest80C: Long,
    val tuitionFee80C: Long,
    val elss80C: Long,
    val deferredAnnuity80C: Long,
    val pli80C: Long,
    val mutualFund80C: Long,
    val sukanya80C: Long,
    val fd5Yr80C: Long,
    val other80CItem: Long,
    val total80cGrossRaw: Long,
    val ga55a80cSource: Long, // Auto GPF + SI + LIC + GIS from GA55A
    val extra80cManual: Long,
    val sec80cEligible: Long, // Capped ₹1,50,000
    val sec80ccd2EmployerNps: Long, // Section 11(B)
    val sec80ccd1bEligible: Long, // Capped ₹50,000
    val totalSection11AB: Long, // 11(A+B)
    // Section 12 Other Chapter VI-A Deductions (1..10)
    val sec80dEligible: Long,
    val sec80ddEligible: Long,
    val sec80ddbEligible: Long,
    val sec80eEligible: Long,
    val sec80gEligible: Long,
    val sec80uEligible: Long,
    val sec80ttaTtbEligible: Long,
    val sec80ggaEligible: Long,
    val sec80eeaOtherEligible: Long,
    val sec80eebEligible: Long,
    val totalSection12Chapter6A: Long,
    val otherChapter6A: Long,
    val totalChapter6ADeductions: Long, // Total 13 = 11 + 12 (+ familyPensionDedOld excluded since already in S.N. 5)
    val taxableIncomeRaw: Long,
    val roundedTaxableIncome288A: Long,
    val slab0ToExemptionTax: Long, // always 0
    val slab5PercentTax: Long,
    val slab20PercentTax: Long,
    val slab30PercentTax: Long,
    val totalSlabTax: Long,
    val rebate87A: Long, // up to ₹12,500 strictly if rounded <= ₹5,00,000 (no marginal relief)
    val balanceTax: Long,
    val cess4Percent: Long,
    val totalTaxWithCess: Long,
    val reliefSec89: Long,
    val totalTaxLiability: Long,
    // Row 19 TDS breakdown matching Excel COMPUTATION
    val tdsUptoSep: Long,
    val tdsOctToDec: Long,
    val tdsJan: Long,
    val tdsFeb: Long,
    val tdsOtherBillsAndAdvance: Long,
    val totalTaxDeposited: Long,
    val payableOrRefundable: Long,
    val payableLabel: String
)

data class TaxComparisonSummary(
    val newRegime: TaxComputationResult,
    val oldRegime: OldRegimeComputationResult,
    val selectedRegime: SelectedTaxRegime
) {
    val newLiability: Long get() = newRegime.row31TotalTaxLiability
    val oldLiability: Long get() = oldRegime.totalTaxLiability
    val recommendedRegime: SelectedTaxRegime
        get() = if (newLiability <= oldLiability) SelectedTaxRegime.NEW else SelectedTaxRegime.OLD
    val savingsAmount: Long
        get() = kotlin.math.abs(newLiability - oldLiability)
}
