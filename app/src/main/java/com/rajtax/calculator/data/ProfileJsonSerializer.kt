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
                oldOtherChapter6A = dObj.optLong("oldOtherChapter6A", 0L)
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
