package com.rajtax.calculator.print

import android.text.TextUtils
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.TaxComputationResult

object ReportHtmlBuilder {

    private fun esc(text: String): String = TextUtils.htmlEncode(text).replace("\n", "<br/>")

    private fun fmt(v: Long): String = IndianFormat.format(v)

    fun buildGa55aDocument(bundle: EmployeeProfileBundle): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="UTF-8"/>
            <style>
                @page { size: A4 landscape; margin: 5mm; }
                body { font-family: 'Noto Sans Devanagari', Arial, sans-serif; margin: 0; padding: 0; color: #002060; }
                ${ga55aCss()}
            </style>
            </head>
            <body>
            ${ga55aBodyHtml(bundle)}
            </body>
            </html>
        """.trimIndent()
    }

    fun buildTaxNewRegimeDocument(bundle: EmployeeProfileBundle, tax: TaxComputationResult): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="UTF-8"/>
            <style>
                @page { size: A4 portrait; margin: 6mm; }
                body { font-family: 'Noto Sans Devanagari', Arial, sans-serif; margin: 0; padding: 0; color: #002060; }
                ${taxCss()}
            </style>
            </head>
            <body>
            ${taxBodyHtml(bundle, tax)}
            </body>
            </html>
        """.trimIndent()
    }

    fun buildCombinedTwoPageDocument(bundle: EmployeeProfileBundle, tax: TaxComputationResult): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="UTF-8"/>
            <style>
                @page { size: A4 portrait; margin: 5mm; }
                body { font-family: 'Noto Sans Devanagari', Arial, sans-serif; margin: 0; padding: 0; color: #002060; }
                .page1-portrait-slot {
                    width: 198mm;
                    height: 285mm;
                    overflow: hidden;
                    page-break-after: always;
                }
                .ga55a-rotated {
                    width: 284mm;
                    height: 196mm;
                    transform-origin: top left;
                    transform: translateX(196mm) rotate(90deg);
                }
                .page2-tax {
                    width: 100%;
                }
                ${ga55aCss()}
                ${taxCss()}
            </style>
            </head>
            <body>
                <div class="page1-portrait-slot">
                    <div class="ga55a-rotated">
                        ${ga55aBodyHtml(bundle)}
                    </div>
                </div>
                <div class="page2-tax">
                    ${taxBodyHtml(bundle, tax)}
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun ga55aCss(): String = """
        .ga-wrap { width: 100%; font-size: 7.5pt; }
        .ga-office { text-align: center; font-size: 13.5pt; font-weight: bold; color: #C00000; margin-bottom: 1px; }
        .ga-sub { text-align: center; font-size: 11.5pt; font-weight: bold; color: #002060; margin-bottom: 4px; }
        .ga-info { width: 100%; border-collapse: collapse; margin-bottom: 3px; font-size: 8.8pt; }
        .ga-info td { padding: 2px 4px; }
        .ga-info .lbl { font-weight: bold; text-align: right; color: #002060; white-space: nowrap; }
        .ga-info .val { font-weight: bold; text-align: left; color: #0066CC; }
        .ga-info .b-med td { border-bottom: 2px solid #000; }
        .ga-tbl { width: 100%; border-collapse: collapse; table-layout: fixed; }
        .ga-tbl th, .ga-tbl td { border: 1px solid #222; text-align: center; vertical-align: middle; padding: 3px 1.5px; overflow: hidden; white-space: nowrap; }
        .ga-tbl tbody td { height: 18px; }
        .ga-tbl th { font-weight: bold; font-size: 8pt; border-top: 2px solid #000; background: #F8FAFC; }
        .ga-tbl th.v-hdr { height: 112px; vertical-align: bottom; padding-bottom: 4px; }
        .v-txt { writing-mode: vertical-rl; transform: rotate(180deg); display: inline-block; white-space: nowrap; line-height: 1.08; }
        .ga-tbl td.month-col { font-weight: bold; border-left: 2px solid #000; font-size: 7.4pt; white-space: normal; }
        .ga-tbl th.month-hdr { border-left: 2px solid #000; }
        .ga-tbl th.bill-hdr { border-right: 2px solid #000; white-space: normal; }
        .ga-tbl td.bill-col { border-right: 2px solid #000; font-size: 6.8pt; white-space: normal; }
        .ga-tbl td.blue-val { color: #0066CC; font-weight: bold; }
        .ga-tbl td.maroon-val { color: #C00000; font-weight: bold; }
        .ga-tbl tr.special-row td { height: 22px; }
        .ga-tbl tr.special-row td.month-col { color: #000; font-size: 7pt; line-height: 1.08; }
        .ga-tbl tr.total-row td { border-top: 1.5px solid #000; border-bottom: 2px solid #000; height: 68px; font-weight: bold; font-size: 8.4pt; background: #F8FAFC; }
        .ga-foot { width: 100%; margin-top: 8px; font-size: 9pt; font-weight: bold; }
        .ga-foot td { text-align: center; vertical-align: top; }
    """.trimIndent()

    private fun ga55aBodyHtml(bundle: EmployeeProfileBundle): String {
        val m = bundle.master
        val h = bundle.headings
        val rows = bundle.rows
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost

        val bodyRows = StringBuilder()
        rows.forEach { r ->
            val label = when (r.rowIndex) {
                15 -> h.bonusTitle
                16 -> h.surrenderArrearTitle
                17 -> h.salaryArrearTitle
                18 -> h.other1Title
                19 -> h.other2Title
                else -> r.label
            }
            val trClass = if (r.isSpecialRow) "special-row" else ""
            bodyRows.append("<tr class='$trClass'>")
            bodyRows.append("<td class='month-col'>${esc(label)}</td>")
            bodyRows.append("<td class='blue-val'>${fmt(r.basicPay)}</td>")
            bodyRows.append("<td>${fmt(r.da)}</td>")
            bodyRows.append("<td>${fmt(r.hra)}</td>")
            bodyRows.append("<td>${fmt(r.splPay)}</td>")
            bodyRows.append("<td>${if (r.cca == 0L) "" else fmt(r.cca)}</td>")
            bodyRows.append("<td>${fmt(r.washingAllow)}</td>")
            bodyRows.append("<td>${fmt(r.rop)}</td>")
            bodyRows.append("<td>${if (r.isSpecialRow && r.rowIndex == 15) fmt(r.bonus) else if (r.bonus == 0L) "" else fmt(r.bonus)}</td>")
            bodyRows.append("<td>${if (r.otherAllowance == 0L) "" else fmt(r.otherAllowance)}</td>")
            bodyRows.append("<td class='maroon-val'>${fmt(r.grossSalary)}</td>")
            bodyRows.append("<td>${fmt(r.gpf)}</td>")
            bodyRows.append("<td>${fmt(r.gpfLoan)}</td>")
            bodyRows.append("<td>${fmt(r.si)}</td>")
            bodyRows.append("<td>${fmt(r.siLoanInt)}</td>")
            bodyRows.append("<td>${fmt(r.rghs)}</td>")
            bodyRows.append("<td>${fmt(r.lic)}</td>")
            bodyRows.append("<td>${fmt(r.groupInsurance)}</td>")
            bodyRows.append("<td>${fmt(r.incomeTaxTds)}</td>")
            bodyRows.append("<td>${if (r.hitkariNidhi == 0L) "" else fmt(r.hitkariNidhi)}</td>")
            bodyRows.append("<td>${if (r.cmCoronaRelief == 0L) "" else fmt(r.cmCoronaRelief)}</td>")
            bodyRows.append("<td>${if (r.cooperative == 0L) "" else fmt(r.cooperative)}</td>")
            bodyRows.append("<td>${if (r.otherDeduction == 0L) "" else fmt(r.otherDeduction)}</td>")
            bodyRows.append("<td class='blue-val'>${fmt(r.totalDeduction)}</td>")
            bodyRows.append("<td class='maroon-val'>${fmt(r.netPayment)}</td>")
            bodyRows.append("<td class='bill-col'>${esc(r.billInfo)}</td>")
            bodyRows.append("</tr>")
        }

        val totBasic = fmt(rows.sumOf { it.basicPay })
        val totDa = fmt(rows.sumOf { it.da })
        val totHra = fmt(rows.sumOf { it.hra })
        val totSpl = fmt(rows.sumOf { it.splPay })
        val totCca = fmt(rows.sumOf { it.cca })
        val totWash = fmt(rows.sumOf { it.washingAllow })
        val totRop = fmt(rows.sumOf { it.rop })
        val totBonus = fmt(rows.sumOf { it.bonus })
        val totOthAllow = fmt(rows.sumOf { it.otherAllowance })
        val totGross = fmt(rows.sumOf { it.grossSalary })
        val totGpf = fmt(rows.sumOf { it.gpf })
        val totGpfL = fmt(rows.sumOf { it.gpfLoan })
        val totSi = fmt(rows.sumOf { it.si })
        val totSiL = fmt(rows.sumOf { it.siLoanInt })
        val totRghs = fmt(rows.sumOf { it.rghs })
        val totLic = fmt(rows.sumOf { it.lic })
        val totGis = fmt(rows.sumOf { it.groupInsurance })
        val totTds = fmt(rows.sumOf { it.incomeTaxTds })
        val totHitkari = fmt(rows.sumOf { it.hitkariNidhi })
        val totCm = fmt(rows.sumOf { it.cmCoronaRelief })
        val totCoop = fmt(rows.sumOf { it.cooperative })
        val totOthDed = fmt(rows.sumOf { it.otherDeduction })
        val totDed = fmt(rows.sumOf { it.totalDeduction })
        val totNet = fmt(rows.sumOf { it.netPayment })

        return """
            <div class="ga-wrap">
                <div class="ga-office">Office of the ${esc(m.officeName)}</div>
                <div class="ga-sub">Salary and Deduction Detail for FY : 2026-27</div>
                <table class="ga-info">
                    <tr>
                        <td class="lbl" style="width:7%;">Name :</td>
                        <td class="val" style="width:26%;">${esc(m.employeeName)}</td>
                        <td class="lbl" style="width:7%;">PAN :</td>
                        <td class="val" style="width:15%;">${esc(m.pan)}</td>
                        <td class="lbl" style="width:7%;">TAN:</td>
                        <td class="val" style="width:15%;">${esc(m.officeTan)}</td>
                        <td class="lbl" style="width:9%;">Bank A/c :</td>
                        <td class="val" style="width:14%;">${esc(m.bankAccount)}</td>
                    </tr>
                    <tr class="b-med">
                        <td class="lbl">Post :</td>
                        <td class="val">${esc(postFull)}</td>
                        <td class="lbl">SI No :</td>
                        <td class="val">${esc(m.siNumber)}</td>
                        <td class="lbl">GPF No :</td>
                        <td class="val">${esc(m.gpfNumber)}</td>
                        <td class="lbl">Mobile No. :</td>
                        <td class="val">${esc(m.mobileNo)}</td>
                    </tr>
                </table>

                <table class="ga-tbl">
                    <thead>
                        <tr>
                            <th class="month-hdr" style="width:6.0%;">Month</th>
                            <th class="v-hdr" style="width:4.4%;"><span class="v-txt">Basic Pay</span></th>
                            <th class="v-hdr" style="width:4.2%;"><span class="v-txt">D.A.</span></th>
                            <th class="v-hdr" style="width:3.6%;"><span class="v-txt">H.R.A.</span></th>
                            <th class="v-hdr" style="width:2.7%;"><span class="v-txt">Spl. Pay</span></th>
                            <th class="v-hdr" style="width:2.8%;"><span class="v-txt">CCA</span></th>
                            <th class="v-hdr" style="width:2.7%;"><span class="v-txt">Washing Allow.</span></th>
                            <th class="v-hdr" style="width:3.1%;"><span class="v-txt">ROP (in minus)</span></th>
                            <th class="v-hdr" style="width:2.7%;"><span class="v-txt">BONUS</span></th>
                            <th class="v-hdr" style="width:2.9%; color:#0066CC;"><span class="v-txt">${esc(h.otherAllowanceTitle)}</span></th>
                            <th class="v-hdr" style="width:4.9%;"><span class="v-txt">Gross Salary</span></th>
                            <th class="v-hdr" style="width:3.9%;"><span class="v-txt">GPF/GPF 2004</span></th>
                            <th class="v-hdr" style="width:2.8%;"><span class="v-txt">GPF LOAN</span></th>
                            <th class="v-hdr" style="width:3.3%;"><span class="v-txt">SI</span></th>
                            <th class="v-hdr" style="width:3.0%;"><span class="v-txt">SI LOAN + INT</span></th>
                            <th class="v-hdr" style="width:2.9%;"><span class="v-txt">RGHS</span></th>
                            <th class="v-hdr" style="width:3.3%;"><span class="v-txt">LIC</span></th>
                            <th class="v-hdr" style="width:3.0%;"><span class="v-txt">Group Ins. Acc.</span></th>
                            <th class="v-hdr" style="width:3.8%;"><span class="v-txt">Income Tax / TDS</span></th>
                            <th class="v-hdr" style="width:2.7%;"><span class="v-txt">Hitkari nidhi</span></th>
                            <th class="v-hdr" style="width:2.8%;"><span class="v-txt">CM Corona</span></th>
                            <th class="v-hdr" style="width:2.5%;"><span class="v-txt">Cooperative</span></th>
                            <th class="v-hdr" style="width:2.9%; color:#0066CC;"><span class="v-txt">${esc(h.otherDeductionTitle)}</span></th>
                            <th class="v-hdr" style="width:4.6%;"><span class="v-txt">Total Deduction</span></th>
                            <th class="v-hdr" style="width:4.9%;"><span class="v-txt">Net Payment</span></th>
                            <th class="bill-hdr" style="width:6.6%;">Bill No. - Date<br/>/<br/>TV No. - Date</th>
                        </tr>
                    </thead>
                    <tbody>
                        $bodyRows
                        <tr class="total-row">
                            <td class="month-col maroon-val"><span class="v-txt">TOTAL</span></td>
                            <td class="blue-val"><span class="v-txt">$totBasic</span></td>
                            <td><span class="v-txt">$totDa</span></td>
                            <td><span class="v-txt">$totHra</span></td>
                            <td><span class="v-txt">$totSpl</span></td>
                            <td><span class="v-txt">$totCca</span></td>
                            <td><span class="v-txt">$totWash</span></td>
                            <td><span class="v-txt">$totRop</span></td>
                            <td><span class="v-txt">$totBonus</span></td>
                            <td><span class="v-txt">$totOthAllow</span></td>
                            <td class="maroon-val"><span class="v-txt">$totGross</span></td>
                            <td><span class="v-txt">$totGpf</span></td>
                            <td><span class="v-txt">$totGpfL</span></td>
                            <td><span class="v-txt">$totSi</span></td>
                            <td><span class="v-txt">$totSiL</span></td>
                            <td><span class="v-txt">$totRghs</span></td>
                            <td><span class="v-txt">$totLic</span></td>
                            <td><span class="v-txt">$totGis</span></td>
                            <td><span class="v-txt">$totTds</span></td>
                            <td><span class="v-txt">$totHitkari</span></td>
                            <td><span class="v-txt">$totCm</span></td>
                            <td><span class="v-txt">$totCoop</span></td>
                            <td><span class="v-txt">$totOthDed</span></td>
                            <td class="blue-val"><span class="v-txt">$totDed</span></td>
                            <td class="maroon-val"><span class="v-txt">$totNet</span></td>
                            <td class="bill-col"></td>
                        </tr>
                    </tbody>
                </table>

                <table class="ga-foot">
                    <tr>
                        <td style="width:35%; color:#0000FF;">Signature of Employee<br/><span style="color:#002060; font-size:8.5pt;">(${esc(m.employeeName)})</span></td>
                        <td style="width:30%; color:#C00000; font-size:8pt;"></td>
                        <td style="width:35%; color:#0000FF;">Signature of DDO<br/><span style="color:#002060; font-size:8.5pt;">(${esc(m.ddoName)})</span></td>
                    </tr>
                </table>
            </div>
        """.trimIndent()
    }

    private fun taxCss(): String = """
        .tx-wrap { width: 100%; font-size: 8.8pt; }
        .tx-office { text-align: center; font-size: 11.5pt; font-weight: bold; color: #C00000; }
        .tx-title { text-align: center; font-size: 14pt; font-weight: bold; color: #7030A0; }
        .tx-sub { text-align: center; font-size: 11pt; font-weight: bold; color: #00B050; margin-bottom: 4px; }
        .tx-tbl { width: 100%; border-collapse: collapse; table-layout: fixed; }
        .tx-tbl td { border: 1px solid #333; padding: 2.3px 4px; vertical-align: middle; }
        .sn { width: 4.5%; text-align: center; font-weight: bold; font-size: 8pt; }
        .lbl { color: #002060; }
        .lbl-b { font-weight: bold; color: #0066CC; }
        .lbl-m { font-weight: bold; color: #C00000; }
        .lbl-r { text-align: right; font-weight: bold; color: #0066CC; }
        .lbl-rm { text-align: right; font-weight: bold; color: #C00000; }
        .val-c { text-align: center; font-weight: bold; color: #002060; }
        .val-b { text-align: left; font-weight: bold; color: #0066CC; }
        .val-m { text-align: left; font-weight: bold; color: #C00000; }
        .val-mc { text-align: center; font-weight: bold; color: #C00000; }
        .val-r { text-align: right; font-weight: bold; color: #002060; }
        .val-bc { text-align: center; font-weight: bold; color: #0070C0; }
        .pay-lbl { text-align: right; font-weight: bold; color: #C00000; font-size: 9.5pt; }
        .tx-foot { width: 100%; margin-top: 12px; font-size: 9pt; font-weight: bold; }
        .tx-foot td { text-align: center; vertical-align: top; }
        .tx-disc { margin-top: 8px; border: 1px solid #333; background: #F8FAFC; padding: 4px 6px; font-size: 7.5pt; text-align: center; font-weight: bold; color: #002060; }
    """.trimIndent()

    private fun taxBodyHtml(bundle: EmployeeProfileBundle, t: TaxComputationResult): String {
        val m = bundle.master
        val postFull = if (m.payLevel.isNotBlank()) "${m.employeePost} (${m.payLevel})" else m.employeePost
        return """
            <div class="tx-wrap">
                <div class="tx-office">Office of the ${esc(m.officeName)}</div>
                <div class="tx-title">आयकर गणना प्रपत्र वित्तीय वर्ष : 2026-27</div>
                <div class="tx-sub">New Tax Regime</div>

                <table class="tx-tbl">
                    <tr>
                        <td class="sn">1</td>
                        <td colspan="2" class="lbl" style="width:14%; font-weight:bold;">नाम कर्मचारी :</td>
                        <td colspan="4" class="val-b" style="width:28%;">${esc(m.employeeName)}</td>
                        <td class="val-c" style="width:5%;">पद :</td>
                        <td colspan="3" class="val-b" style="width:25%;">${esc(postFull)}</td>
                        <td class="val-r" style="width:6%;">PAN :</td>
                        <td colspan="2" class="val-c" style="width:17.5%; color:#0000FF;">${esc(m.pan)}</td>
                    </tr>
                    <tr>
                        <td class="sn">2</td>
                        <td colspan="11" class="lbl">आय : वित्तीय वर्ष :- 2026-27 में प्राप्त कुल वेतन (कर योग्य सुविधाओं के मूल्य सहित)</td>
                        <td colspan="2" class="val-b">${fmt(t.row2GrossSalary)}</td>
                    </tr>
                    <tr>
                        <td class="sn">3</td>
                        <td colspan="11" class="lbl">घटायें- धारा 10(14) के अन्तर्गत अन्य भत्ते जो कर मुक्त है।</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.row3ExemptSec10_14)}</td>
                    </tr>
                    <tr>
                        <td class="sn">4</td>
                        <td colspan="11" class="lbl-r">शेष (2-3)</td>
                        <td colspan="2" class="val-b">${fmt(t.row4Balance)}</td>
                    </tr>
                    <tr>
                        <td class="sn">5</td>
                        <td colspan="9" class="lbl">स्टैण्डर्ड डिडक्शन (Standard Deduction) 75,000 (अधिकतम) धारा 16 (ia)</td>
                        <td colspan="2" class="val-c">${fmt(t.row5StdDeduction)}</td>
                        <td colspan="2" rowspan="4" class="val-c"></td>
                    </tr>
                    <tr>
                        <td class="sn">6</td>
                        <td colspan="9" class="lbl">एनपीएस योजना में नियोक्ता द्वारा पेंशन अंशदान की राशि धारा 80CCD(2) upto 14%</td>
                        <td colspan="2" class="val-c">${fmt(t.row6NpsEmployer)}</td>
                    </tr>
                    <tr>
                        <td class="sn">7</td>
                        <td colspan="9" class="lbl">पारिवारिक पेंशन पर मानक कटौती धारा 57 अधिकतम 25,000 रूपये</td>
                        <td colspan="2" class="val-c">${fmt(t.row7FamilyPensionDed)}</td>
                    </tr>
                    <tr>
                        <td class="sn">8</td>
                        <td colspan="9" class="lbl">नई कर व्यवस्था के तहत कोई अन्य कटौती</td>
                        <td colspan="2" class="val-c">${fmt(t.row8OtherDeduction)}</td>
                    </tr>
                    <tr>
                        <td class="sn">9</td>
                        <td colspan="11" class="lbl-r">कुल कटौती ( 5 + 6 + 7 + 8)</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.row9TotalDeduction)}</td>
                    </tr>
                    <tr>
                        <td class="sn">10</td>
                        <td colspan="11" class="lbl-r">शेष (4-9)</td>
                        <td colspan="2" class="val-b">${fmt(t.row10Balance)}</td>
                    </tr>
                    <tr>
                        <td class="sn">11</td>
                        <td colspan="9" class="lbl">गृह सम्पति से आय</td>
                        <td colspan="2" class="val-c">${fmt(t.row11HousePropertyIncome)}</td>
                        <td colspan="2" rowspan="2" class="val-c"></td>
                    </tr>
                    <tr>
                        <td class="sn">12</td>
                        <td colspan="9" class="lbl">अन्य आय (बचत खाते पर ब्याज/एफ.डी/आवर्ती जमा/एमआईएस/अन्य)</td>
                        <td colspan="2" class="val-c">${fmt(t.row12OtherIncome)}</td>
                    </tr>
                    <tr>
                        <td class="sn">13</td>
                        <td colspan="11" class="lbl-r">योग (11+12)</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.row13TotalOtherIncome)}</td>
                    </tr>
                    <tr>
                        <td class="sn">14</td>
                        <td colspan="11" class="lbl-rm">कर योग्य आय (10 + 13)</td>
                        <td colspan="2" class="val-m">${fmt(t.row14TaxableIncome)}</td>
                    </tr>
                    <tr>
                        <td class="sn">15</td>
                        <td colspan="11" class="lbl-m">कुल आय की राशि को सम्पूर्ण करना ( दस के गुणक में ) धारा 288A</td>
                        <td colspan="2" class="val-m">${fmt(t.row15RoundedIncome288A)}</td>
                    </tr>
                    <tr>
                        <td class="sn">16</td>
                        <td colspan="11" class="lbl">आयकर की गणना उपरोक्त कॉलम 15 के आधार पर</td>
                        <td colspan="2" class="val-c"></td>
                    </tr>
                    <tr>
                        <td class="sn">17</td>
                        <td colspan="9" class="lbl-b">नई कर व्यवस्था की स्लैब (For Individuals &amp; HUFs)</td>
                        <td colspan="2" class="val-c" style="color:#000;">दर</td>
                        <td colspan="2" class="val-c"></td>
                    </tr>
                    <tr>
                        <td class="sn">18</td>
                        <td colspan="9" class="lbl">रूपये 4,00,000 तक</td>
                        <td colspan="2" class="val-c">Nil</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab0To4L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">19</td>
                        <td colspan="9" class="lbl">रूपये 4,00,001 से रूपये 8,00,000 तक</td>
                        <td colspan="2" class="val-c">5%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab4LTo8L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">20</td>
                        <td colspan="9" class="lbl">रूपये 8,00,001 से रूपये 12,00,000 तक</td>
                        <td colspan="2" class="val-c">10%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab8LTo12L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">21</td>
                        <td colspan="9" class="lbl">रूपये 12,00,001 से रूपये 16,00,000 तक</td>
                        <td colspan="2" class="val-c">15%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab12LTo16L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">22</td>
                        <td colspan="9" class="lbl">रूपये 16,00,001 से रूपये 20,00,000 तक</td>
                        <td colspan="2" class="val-c">20%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab16LTo20L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">23</td>
                        <td colspan="9" class="lbl">रूपये 20,00,001 से रूपये 24,00,000 तक</td>
                        <td colspan="2" class="val-c">25%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slab20LTo24L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">24</td>
                        <td colspan="9" class="lbl">रूपये 24,00,001 से अधिक</td>
                        <td colspan="2" class="val-c">30%</td>
                        <td colspan="2" class="val-c" style="text-align:left;">${fmt(t.slabAbove24L)}</td>
                    </tr>
                    <tr>
                        <td class="sn">25</td>
                        <td colspan="11" class="lbl-m">योग आयकर</td>
                        <td colspan="2" class="val-mc">${fmt(t.row25TotalIncomeTax)}</td>
                    </tr>
                    <tr>
                        <td class="sn">26</td>
                        <td colspan="11" class="lbl">छूट धारा 87(A) / Marginal Relief U/S 115 BAC (1A)</td>
                        <td colspan="2" class="val-c" style="color:#000;">${fmt(t.row26Rebate87AOrMarginalRelief)}</td>
                    </tr>
                    <tr>
                        <td class="sn">27</td>
                        <td colspan="11" class="lbl-m">शेष आयकर (25-26)</td>
                        <td colspan="2" class="val-mc">${fmt(t.row27BalanceTax)}</td>
                    </tr>
                    <tr>
                        <td class="sn">28</td>
                        <td colspan="11" class="lbl">आयकर पर उपकर (शिक्षा उपकर 2% एवं उच्च शिक्षा के लिए अधिभार 2%) कुल 4%</td>
                        <td colspan="2" class="val-c" style="color:#000;">${fmt(t.row28Cess4Percent)}</td>
                    </tr>
                    <tr>
                        <td class="sn">29</td>
                        <td colspan="11" class="lbl-m">कुल आयकर (27 + 28)</td>
                        <td colspan="2" class="val-mc">${fmt(t.row29TotalTaxWithCess)}</td>
                    </tr>
                    <tr>
                        <td class="sn">30</td>
                        <td colspan="11" class="lbl">घटाइये :- धारा 89 के तहत राहत</td>
                        <td colspan="2" class="val-c" style="color:#000;">${fmt(t.row30ReliefSec89)}</td>
                    </tr>
                    <tr>
                        <td class="sn">31</td>
                        <td colspan="11" class="lbl-m">कुल आयकर देयता (Total Income Tax Liability)</td>
                        <td colspan="2" class="val-mc">${fmt(t.row31TotalTaxLiability)}</td>
                    </tr>
                    <tr>
                        <td class="sn">32</td>
                        <td colspan="13" class="lbl-b">वेतन बिल से आयकर कटौती का विवरण</td>
                    </tr>
                    <tr>
                        <td class="sn">33</td>
                        <td colspan="9" class="lbl">नवम्बर 2026 तक आयकर कटौती</td>
                        <td colspan="2" class="val-r">${fmt(t.row33TdsUptoNov)}</td>
                        <td colspan="2" rowspan="6" class="val-c"></td>
                    </tr>
                    <tr>
                        <td class="sn">34</td>
                        <td colspan="9" class="lbl">दिसम्बर 2026 में आयकर कटौती</td>
                        <td colspan="2" class="val-r">${fmt(t.row34TdsDec)}</td>
                    </tr>
                    <tr>
                        <td class="sn">35</td>
                        <td colspan="9" class="lbl">जनवरी 2027 में आयकर कटौती</td>
                        <td colspan="2" class="val-r">${fmt(t.row35TdsJan)}</td>
                    </tr>
                    <tr>
                        <td class="sn">36</td>
                        <td colspan="9" class="lbl">फरवरी 2027 में आयकर कटौती</td>
                        <td colspan="2" class="val-r">${fmt(t.row36TdsFeb)}</td>
                    </tr>
                    <tr>
                        <td class="sn">37</td>
                        <td colspan="9" class="lbl">अन्य बिलों से आयकर कटौती ( बोनस, एरियर, सरेण्डर आदि से)</td>
                        <td colspan="2" class="val-r">${fmt(t.row37TdsOtherBills)}</td>
                    </tr>
                    <tr>
                        <td class="sn">38</td>
                        <td colspan="9" class="lbl">वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर आदि)</td>
                        <td colspan="2" class="val-r">${fmt(t.row38TdsOtherThanSalary)}</td>
                    </tr>
                    <tr>
                        <td class="sn">39</td>
                        <td colspan="11" class="lbl-m">कुल आयकर जमा (Total of 33 to 38)</td>
                        <td colspan="2" class="val-bc">${fmt(t.row39TotalTaxDeposited)}</td>
                    </tr>
                    <tr>
                        <td colspan="12" class="pay-lbl">${esc(t.payableLabel)}</td>
                        <td colspan="2" class="val-mc" style="font-size:10pt;">${fmt(t.payableOrRefundable)}</td>
                    </tr>
                </table>

                <table class="tx-foot">
                    <tr>
                        <td style="width:50%; color:#0000FF;">Signature of Employee<br/><span style="color:#002060;">(${esc(m.employeeName)})</span></td>
                        <td style="width:50%; color:#0000FF;">Signature of DDO<br/><span style="color:#002060;">(${esc(m.ddoName)})</span></td>
                    </tr>
                </table>

                <div class="tx-disc">
                    यह गणना पत्रक राजस्थान के शिक्षकों की उपयोगिता के लिए तैयार किया गया है। संकलन एवं गणना में पूर्ण सावधानी रखी गई है। फिर भी त्रुटि / किसी भी प्रकार की विभिन्नता की स्थिति में आयकर विभाग के नियम ही मान्य हैं।
                </div>
            </div>
        """.trimIndent()
    }
}
