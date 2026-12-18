package com.rajtax.calculator.data

import com.rajtax.calculator.model.Ga55aHeadings
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.SelectedTaxRegime
import org.json.JSONArray
import org.json.JSONObject

data class EmployeeProfileBundle(
    val id: Long = 0L,
    val master: MasterData = MasterData(),
    val rows: List<Ga55aRow> = emptyList(),
    val headings: Ga55aHeadings = Ga55aHeadings(),
    val deductions: IncomeDeductionInputs = IncomeDeductionInputs(),
    val updatedAt: Long = System.currentTimeMillis()
)

object ProfileJsonSerializer {

    fun toJson(bundle: EmployeeProfileBundle): String {
        val root = JSONObject()
        root.put("master", JSONObject().apply {
            val m = bundle.master
            put("officeName", m.officeName)
            put("officeTan", m.officeTan)
            put("ddoName", m.ddoName)
            put("employeeName", m.employeeName)
            put("employeePost", m.employeePost)
            put("payLevel", m.payLevel)
            put("serviceCadre", m.serviceCadre)
            put("pan", m.pan)
            put("bankAccount", m.bankAccount)
            put("siNumber", m.siNumber)
            put("gpfNumber", m.gpfNumber)
            put("siMonthlyDeduction", m.siMonthlyDeduction)
            put("mobileNo", m.mobileNo)
            put("marchBasicPay", m.marchBasicPay)
            put("hraRate", m.hraRate)
            put("surrenderTaken", m.surrenderTaken)
            put("surrenderBillMonth", m.surrenderBillMonth ?: JSONObject.NULL)
            put("licMonthly", m.licMonthly)
            put("groupInsuranceAccidental", m.groupInsuranceAccidental)
            put("bonusReceived", m.bonusReceived)
            put("hitkariNidhi", m.hitkariNidhi)
            put("incrementMonth", m.incrementMonth)
            put("ccaAmount", m.ccaAmount)
            put("daRateMarApr", m.daRateMarApr)
            put("daRateMayOct", m.daRateMayOct)
            put("daRateNovFeb", m.daRateNovFeb)
            put("importedFromPdf", m.importedFromPdf)
        })
        root.put("headings", JSONObject().apply {
            val h = bundle.headings
            put("otherAllowanceTitle", h.otherAllowanceTitle)
            put("otherDeductionTitle", h.otherDeductionTitle)
            put("bonusTitle", h.bonusTitle)
            put("surrenderArrearTitle", h.surrenderArrearTitle)
            put("salaryArrearTitle", h.salaryArrearTitle)
            put("other1Title", h.other1Title)
            put("other2Title", h.other2Title)
        })
        root.put("deductions", JSONObject().apply {
            val d = bundle.deductions
            put("standardDeduction", d.standardDeduction)
            put("exemptAllowancesSec10_14", d.exemptAllowancesSec10_14)
            put("npsEmployerSec80CCD2", d.npsEmployerSec80CCD2)
            put("familyPensionSec57", d.familyPensionSec57)
            put("otherNewRegimeDeduction", d.otherNewRegimeDeduction)
            put("housePropertyIncome", d.housePropertyIncome)
            put("otherIncome", d.otherIncome)
            put("reliefSec89", d.reliefSec89)
            put("advanceTaxOtherTds", d.advanceTaxOtherTds)
            put("selectedRegime", d.selectedRegime.name)
            put("ageCategory", d.ageCategory.name)
            put("oldStdDeduction", d.oldStdDeduction)
            put("oldAnnualRentPaid", d.oldAnnualRentPaid)
            put("oldIsMetroCity", d.oldIsMetroCity)
            put("oldSec10_13aHraExempt", d.oldSec10_13aHraExempt)
            put("oldHomeLoanInterest24b", d.oldHomeLoanInterest24b)
            put("oldExtra80C", d.oldExtra80C)
            put("oldSec80CCD1B", d.oldSec80CCD1B)
            put("oldSec80D", d.oldSec80D)
            put("oldOtherChapter6A", d.oldOtherChapter6A)
            put("oldEntertainmentAllow16ii", d.oldEntertainmentAllow16ii)
            put("oldProfessionalTax16iii", d.oldProfessionalTax16iii)
            put("oldReceivedHouseRent", d.oldReceivedHouseRent)
            put("oldMunicipalHouseTax", d.oldMunicipalHouseTax)
            put("oldSavingBankInterest", d.oldSavingBankInterest)
            put("oldFdOtherInterest", d.oldFdOtherInterest)
            put("oldBondsInterest", d.oldBondsInterest)
            put("oldNsc80C", d.oldNsc80C)
            put("oldPpf80C", d.oldPpf80C)
            put("oldNss80C", d.oldNss80C)
            put("oldUlip80C", d.oldUlip80C)
            put("oldHbaPrincipal80C", d.oldHbaPrincipal80C)
            put("oldExtraLic80C", d.oldExtraLic80C)
            put("oldEcpf80Ccd1", d.oldEcpf80Ccd1)
            put("oldPension80Ccc", d.oldPension80Ccc)
            put("oldNscInterest80C", d.oldNscInterest80C)
            put("oldTuitionFee80C", d.oldTuitionFee80C)
            put("oldElss80C", d.oldElss80C)
            put("oldDeferredAnnuity80C", d.oldDeferredAnnuity80C)
            put("oldPli80C", d.oldPli80C)
            put("oldMutualFund80C", d.oldMutualFund80C)
            put("oldSukanya80C", d.oldSukanya80C)
            put("oldFd5Yr80C", d.oldFd5Yr80C)
            put("oldSec80DD", d.oldSec80DD)
            put("oldSec80DDB", d.oldSec80DDB)
            put("oldSec80E", d.oldSec80E)
            put("oldSec80GCat100", d.oldSec80GCat100)
            put("oldSec80GCat50", d.oldSec80GCat50)
            put("oldSec80U", d.oldSec80U)
            put("oldSec80TtaTtb", d.oldSec80TtaTtb)
            put("oldSec80GGA", d.oldSec80GGA)
            put("oldSec80EEA", d.oldSec80EEA)
            put("oldSec80EEB", d.oldSec80EEB)
        })
        val rowsArr = JSONArray()
        bundle.rows.forEach { r ->
            rowsArr.put(JSONObject().apply {
                put("rowIndex", r.rowIndex)
                put("monthNum", r.monthNum ?: JSONObject.NULL)
                put("label", r.label)
                put("isSpecialRow", r.isSpecialRow)
                put("basicPay", r.basicPay)
                put("da", r.da)
                put("hra", r.hra)
                put("splPay", r.splPay)
                put("cca", r.cca)
                put("washingAllow", r.washingAllow)
                put("rop", r.rop)
                put("bonus", r.bonus)
                put("otherAllowance", r.otherAllowance)
                put("gpf", r.gpf)
                put("gpfLoan", r.gpfLoan)
                put("si", r.si)
                put("siLoanInt", r.siLoanInt)
                put("rghs", r.rghs)
                put("lic", r.lic)
                put("groupInsurance", r.groupInsurance)
                put("incomeTaxTds", r.incomeTaxTds)
                put("hitkariNidhi", r.hitkariNidhi)
                put("cmCoronaRelief", r.cmCoronaRelief)
                put("cooperative", r.cooperative)
                put("otherDeduction", r.otherDeduction)
                put("billInfo", r.billInfo)
            })
        }
        root.put("rows", rowsArr)
        return root.toString()
    }

    fun fromJson(json: String, id: Long = 0L, updatedAt: Long = System.currentTimeMillis()): EmployeeProfileBundle {
        val root = JSONObject(json)
        val m = root.getJSONObject("master")
        val master = MasterData(
            officeName = m.optString("officeName"),
            officeTan = m.optString("officeTan"),
            ddoName = m.optString("ddoName"),
            employeeName = m.optString("employeeName"),
            employeePost = m.optString("employeePost"),
            payLevel = m.optString("payLevel", "L-10"),
            serviceCadre = m.optString("serviceCadre", "Subordinate"),
            pan = m.optString("pan"),
            bankAccount = m.optString("bankAccount"),
            siNumber = m.optString("siNumber"),
            gpfNumber = m.optString("gpfNumber"),
            siMonthlyDeduction = m.optLong("siMonthlyDeduction", 0L),
            mobileNo = m.optString("mobileNo"),
            marchBasicPay = m.optLong("marchBasicPay", 0L),
            hraRate = m.optString("hraRate", "10%"),
            surrenderTaken = m.optBoolean("surrenderTaken", false),
            surrenderBillMonth = if (m.isNull("surrenderBillMonth")) null else m.optInt("surrenderBillMonth"),
            licMonthly = m.optLong("licMonthly", 0L),
            groupInsuranceAccidental = m.optLong("groupInsuranceAccidental", 0L),
            bonusReceived = m.optBoolean("bonusReceived", false),
            hitkariNidhi = m.optBoolean("hitkariNidhi", true),
            incrementMonth = m.optString("incrementMonth", "July"),
            ccaAmount = m.optString("ccaAmount", "NA"),
            daRateMarApr = m.optInt("daRateMarApr", 58),
            daRateMayOct = m.optInt("daRateMayOct", 60),
            daRateNovFeb = m.optInt("daRateNovFeb", 63),
            importedFromPdf = m.optBoolean("importedFromPdf", false)
        )

        val hObj = root.optJSONObject("headings")
        val headings = if (hObj != null) {
            Ga55aHeadings(
                otherAllowanceTitle = hObj.optString("otherAllowanceTitle", "Other Allowance"),
                otherDeductionTitle = hObj.optString("otherDeductionTitle", "Other Deduction"),
                bonusTitle = hObj.optString("bonusTitle", "Bonus\n2025-26"),
                surrenderArrearTitle = hObj.optString("surrenderArrearTitle", "Surrender Arrear"),
                salaryArrearTitle = hObj.optString("salaryArrearTitle", "Salary Arrear"),
                other1Title = hObj.optString("other1Title", "Other 1"),
                other2Title = hObj.optString("other2Title", "Other 2")
            )
        } else Ga55aHeadings()

        val dObj = root.optJSONObject("deductions")
        val deductions = if (dObj != null) {
            IncomeDeductionInputs(
                standardDeduction = dObj.optLong("standardDeduction", 75000L),
                exemptAllowancesSec10_14 = dObj.optLong("exemptAllowancesSec10_14", 0L),
                npsEmployerSec80CCD2 = dObj.optLong("npsEmployerSec80CCD2", 0L),
                familyPensionSec57 = dObj.optLong("familyPensionSec57", 0L),
                otherNewRegimeDeduction = dObj.optLong("otherNewRegimeDeduction", 0L),
                housePropertyIncome = dObj.optLong("housePropertyIncome", 0L),
                otherIncome = dObj.optLong("otherIncome", 0L),
                reliefSec89 = dObj.optLong("reliefSec89", 0L),
                advanceTaxOtherTds = dObj.optLong("advanceTaxOtherTds", 0L),
                selectedRegime = runCatching {
                    SelectedTaxRegime.valueOf(dObj.optString("selectedRegime", SelectedTaxRegime.NEW.name))
                }.getOrDefault(SelectedTaxRegime.NEW),
                ageCategory = runCatching {
                    OldRegimeAgeCategory.valueOf(dObj.optString("ageCategory", OldRegimeAgeCategory.UNDER_60.name))
                }.getOrDefault(OldRegimeAgeCategory.UNDER_60),
                oldStdDeduction = dObj.optLong("oldStdDeduction", 50000L),
                oldAnnualRentPaid = dObj.optLong("oldAnnualRentPaid", 0L),
                oldIsMetroCity = dObj.optBoolean("oldIsMetroCity", false),
                oldSec10_13aHraExempt = dObj.optLong("oldSec10_13aHraExempt", 0L),
                oldHomeLoanInterest24b = dObj.optLong("oldHomeLoanInterest24b", 0L),
                oldExtra80C = dObj.optLong("oldExtra80C", 0L),
                oldSec80CCD1B = dObj.optLong("oldSec80CCD1B", 0L),
                oldSec80D = dObj.optLong("oldSec80D", 0L),
                oldOtherChapter6A = dObj.optLong("oldOtherChapter6A", 0L),
                oldEntertainmentAllow16ii = dObj.optLong("oldEntertainmentAllow16ii", 0L),
                oldProfessionalTax16iii = dObj.optLong("oldProfessionalTax16iii", 0L),
                oldReceivedHouseRent = dObj.optLong("oldReceivedHouseRent", 0L),
                oldMunicipalHouseTax = dObj.optLong("oldMunicipalHouseTax", 0L),
                oldSavingBankInterest = dObj.optLong("oldSavingBankInterest", 0L),
                oldFdOtherInterest = dObj.optLong("oldFdOtherInterest", 0L),
                oldBondsInterest = dObj.optLong("oldBondsInterest", 0L),
                oldNsc80C = dObj.optLong("oldNsc80C", 0L),
                oldPpf80C = dObj.optLong("oldPpf80C", 0L),
                oldNss80C = dObj.optLong("oldNss80C", 0L),
                oldUlip80C = dObj.optLong("oldUlip80C", 0L),
                oldHbaPrincipal80C = dObj.optLong("oldHbaPrincipal80C", 0L),
                oldExtraLic80C = dObj.optLong("oldExtraLic80C", 0L),
                oldEcpf80Ccd1 = dObj.optLong("oldEcpf80Ccd1", 0L),
                oldPension80Ccc = dObj.optLong("oldPension80Ccc", 0L),
                oldNscInterest80C = dObj.optLong("oldNscInterest80C", 0L),
                oldTuitionFee80C = dObj.optLong("oldTuitionFee80C", 0L),
                oldElss80C = dObj.optLong("oldElss80C", 0L),
                oldDeferredAnnuity80C = dObj.optLong("oldDeferredAnnuity80C", 0L),
                oldPli80C = dObj.optLong("oldPli80C", 0L),
                oldMutualFund80C = dObj.optLong("oldMutualFund80C", 0L),
                oldSukanya80C = dObj.optLong("oldSukanya80C", 0L),
                oldFd5Yr80C = dObj.optLong("oldFd5Yr80C", 0L),
                oldSec80DD = dObj.optLong("oldSec80DD", 0L),
                oldSec80DDB = dObj.optLong("oldSec80DDB", 0L),
                oldSec80E = dObj.optLong("oldSec80E", 0L),
                oldSec80GCat100 = dObj.optLong("oldSec80GCat100", 0L),
                oldSec80GCat50 = dObj.optLong("oldSec80GCat50", 0L),
                oldSec80U = dObj.optLong("oldSec80U", 0L),
                oldSec80TtaTtb = dObj.optLong("oldSec80TtaTtb", 0L),
                oldSec80GGA = dObj.optLong("oldSec80GGA", 0L),
                oldSec80EEA = dObj.optLong("oldSec80EEA", 0L),
                oldSec80EEB = dObj.optLong("oldSec80EEB", 0L)
            )
        } else IncomeDeductionInputs()

        val rowsArr = root.optJSONArray("rows") ?: JSONArray()
        val rows = (0 until rowsArr.length()).map { i ->
            val r = rowsArr.getJSONObject(i)
            Ga55aRow(
                rowIndex = r.optInt("rowIndex", i),
                monthNum = if (r.isNull("monthNum")) null else r.optInt("monthNum"),
                label = r.optString("label"),
                isSpecialRow = r.optBoolean("isSpecialRow", false),
                basicPay = r.optLong("basicPay", 0L),
                da = r.optLong("da", 0L),
                hra = r.optLong("hra", 0L),
                splPay = r.optLong("splPay", 0L),
                cca = r.optLong("cca", 0L),
                washingAllow = r.optLong("washingAllow", 0L),
                rop = r.optLong("rop", 0L),
                bonus = r.optLong("bonus", 0L),
                otherAllowance = r.optLong("otherAllowance", 0L),
                gpf = r.optLong("gpf", 0L),
                gpfLoan = r.optLong("gpfLoan", 0L),
                si = r.optLong("si", 0L),
                siLoanInt = r.optLong("siLoanInt", 0L),
                rghs = r.optLong("rghs", 0L),
                lic = r.optLong("lic", 0L),
                groupInsurance = r.optLong("groupInsurance", 0L),
                incomeTaxTds = r.optLong("incomeTaxTds", 0L),
                hitkariNidhi = r.optLong("hitkariNidhi", 0L),
                cmCoronaRelief = r.optLong("cmCoronaRelief", 0L),
                cooperative = r.optLong("cooperative", 0L),
                otherDeduction = r.optLong("otherDeduction", 0L),
                billInfo = r.optString("billInfo", "")
            )
        }

        return EmployeeProfileBundle(
            id = id,
            master = master,
            rows = rows,
            headings = headings,
            deductions = deductions,
            updatedAt = updatedAt
        )
    }
}
