package com.rajtax.calculator

import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.importpdf.IfmsGa55aPdfParser
import com.rajtax.calculator.importpdf.PdfWordToken
import com.rajtax.calculator.model.MasterData
import org.junit.Assert.assertEquals
import org.junit.Test

class IfmsPdfParserTest {

    @Test
    fun parsePositionedPages_matchesRajuJatIfmsPdfTotalsExactly() {
        val rawHeaderText = """
            Government Of Rajasthan
            GA55 A
            DDO Code : 803916 Office Name : PEEO SIDDIYAS TAN :
            Employee Name : Raju Jat Employee ID : RJBW202308069230
            Designation : Teacher (Teacher) Pay Scale : L10
            GPF Number : GPF0850939 Account No : PAN :
            Total Allowances: 714,792.00 Total Deductions: 91,725.00 Total Net Amount : 623,067.00
        """.trimIndent()

        // Simulate exact Page 1 + Page 2 column X/Y tokens from the uploaded IFMS 3.0 GA55A PDF
        val p1 = mutableListOf<PdfWordToken>()
        // Simulate centered Allowances / Deductions headers WITHOUT leading dashes (just like PDFBox splitting dashes)
        p1 += listOf(
            PdfWordToken(0, 25f, 65f, 160f, "Pay"),
            PdfWordToken(0, 68f, 95f, 160f, "Month"),
            PdfWordToken(0, 95f, 115f, 160f, "Bill"),
            PdfWordToken(0, 117f, 138f, 160f, "Type"),
            PdfWordToken(0, 150f, 170f, 160f, "Bill"),
            PdfWordToken(0, 172f, 190f, 160f, "No."),
            PdfWordToken(0, 210f, 230f, 160f, "Bill"),
            PdfWordToken(0, 232f, 252f, 160f, "Date"),
            PdfWordToken(0, 330f, 385f, 160f, "Allowances"),
            PdfWordToken(0, 480f, 512f, 160f, "Gross"),
            PdfWordToken(0, 600f, 660f, 160f, "Deductions"),
            PdfWordToken(0, 735f, 765f, 160f, "Total"),
            PdfWordToken(0, 790f, 815f, 160f, "Net")
        )

        fun addMonthRow(
            page: Int,
            y: Float,
            month: String,
            year: String,
            billType1: String,
            billType2: String,
            billNo: String,
            tvNo: String,
            billDate: String,
            tvDate: String,
            daAmt: String,
            gross: String,
            gis: String? = null,
            extraDed: Pair<String, String>? = null,
            totDed: String,
            net: String
        ): List<PdfWordToken> {
            val list = mutableListOf<PdfWordToken>()
            list += PdfWordToken(page, 25f, 60f, y, month)
            list += PdfWordToken(page, 25f, 50f, y + 10f, year)
            list += PdfWordToken(page, 85f, 120f, y, billType1)
            if (billType2.isNotEmpty()) list += PdfWordToken(page, 85f, 120f, y + 10f, billType2)
            if (billNo.isNotEmpty()) list += PdfWordToken(page, 142f, 192f, y, billNo)
            if (tvNo.isNotEmpty()) list += PdfWordToken(page, 142f, 185f, y + 10f, tvNo)
            if (billDate.isNotEmpty()) list += PdfWordToken(page, 198f, 238f, y, billDate)
            if (tvDate.isNotEmpty()) list += PdfWordToken(page, 198f, 238f, y + 10f, tvDate)

            // Allowances
            list += PdfWordToken(page, 265f, 290f, y, "Basic")
            list += PdfWordToken(page, 315f, 355f, y, "34800.00")
            list += PdfWordToken(page, 370f, 388f, y, "DA")
            list += PdfWordToken(page, 405f, 448f, y, daAmt)
            list += PdfWordToken(page, 265f, 288f, y + 10f, "HRA")
            list += PdfWordToken(page, 315f, 355f, y + 10f, "3480.00")

            // Gross
            list += PdfWordToken(page, 468f, 512f, y, gross)

            // Deductions (Left sub-col + Right sub-col)
            list += PdfWordToken(page, 532f, 575f, y, "GPF 2004")
            list += PdfWordToken(page, 590f, 628f, y, "3,575.00")
            list += PdfWordToken(page, 642f, 675f, y, "RGHS")
            list += PdfWordToken(page, 690f, 720f, y, "658.00")

            list += PdfWordToken(page, 532f, 555f, y + 10f, "SIP")
            list += PdfWordToken(page, 590f, 628f, y + 10f, "3,000.00")
            if (gis != null) {
                list += PdfWordToken(page, 642f, 665f, y + 10f, "GIS")
                list += PdfWordToken(page, 690f, 720f, y + 10f, gis)
            }
            if (extraDed != null) {
                // Multi-line custom deduction like "dinesh \n choudhary \n 45.00"
                val parts = extraDed.first.split(" ")
                list += PdfWordToken(page, 642f, 680f, y + 10f, parts[0])
                list += PdfWordToken(page, 642f, 685f, y + 20f, parts[1])
                list += PdfWordToken(page, 692f, 720f, y + 20f, extraDed.second)
            }

            // Total Ded & Net
            list += PdfWordToken(page, 730f, 770f, y, totDed)
            list += PdfWordToken(page, 785f, 830f, y, net)
            return list
        }

        p1 += addMonthRow(0, 190f, "March", "2026", "Regular", "Salary", "508251420*", "126570", "30/03/26", "08/04/26", "20,184.00", "58,464.00", totDed = "7,233.00", net = "51,231.00")
        p1 += addMonthRow(0, 220f, "April", "2026", "Regular", "Salary", "508645165*", "476921", "02/05/26", "05/05/26", "20,184.00", "58,464.00", gis = "2,100.00", totDed = "9,333.00", net = "49,131.00")
        p1 += addMonthRow(0, 250f, "May", "2026", "Regular", "Salary", "509135934*", "830657", "28/05/26", "01/06/26", "20,184.00", "58,464.00", totDed = "7,233.00", net = "51,231.00")

        // June 2026 DA Arrear row
        p1 += listOf(
            PdfWordToken(0, 25f, 55f, 280f, "June"),
            PdfWordToken(0, 25f, 50f, 290f, "2026"),
            PdfWordToken(0, 85f, 105f, 280f, "DA"),
            PdfWordToken(0, 142f, 192f, 280f, "509607963*"),
            PdfWordToken(0, 142f, 185f, 290f, "1267762"),
            PdfWordToken(0, 198f, 238f, 280f, "28/06/26"),
            PdfWordToken(0, 198f, 238f, 290f, "02/07/26"),
            PdfWordToken(0, 265f, 285f, 280f, "DA"),
            PdfWordToken(0, 315f, 355f, 280f, "2784.00"),
            PdfWordToken(0, 468f, 512f, 280f, "2,784.00"),
            PdfWordToken(0, 532f, 575f, 280f, "GPF 2004"),
            PdfWordToken(0, 590f, 628f, 280f, "2,784.00"),
            PdfWordToken(0, 730f, 770f, 280f, "2,784.00"),
            PdfWordToken(0, 785f, 830f, 280f, "0.00")
        )

        p1 += addMonthRow(0, 310f, "June", "2026", "Regular", "Salary", "509587869*", "1295561", "01/07/26", "03/07/26", "20,880.00", "59,160.00", totDed = "7,233.00", net = "51,927.00")
        p1 += addMonthRow(0, 340f, "July", "2026", "Regular", "Salary", "510254818*", "1786875", "04/08/26", "04/08/26", "20,880.00", "59,160.00", extraDed = "dinesh choudhary" to "45.00", totDed = "7,278.00", net = "51,882.00")
        p1 += addMonthRow(0, 380f, "August", "2026", "Regular", "Salary", "510807070*", "2226953", "01/09/26", "01/09/26", "20,880.00", "59,160.00", totDed = "7,233.00", net = "51,927.00")
        p1 += addMonthRow(0, 410f, "September", "2026", "Regular", "Salary", "511372317*", "2676944", "28/09/26", "01/10/26", "20,880.00", "59,160.00", totDed = "7,233.00", net = "51,927.00")
        p1 += addMonthRow(0, 440f, "October", "2026", "Regular", "Salary", "512076788*", "3242413", "27/10/26", "03/11/26", "20,880.00", "59,160.00", totDed = "7,233.00", net = "51,927.00")
        p1 += addMonthRow(0, 470f, "November", "2026", "Regular", "Salary", "512716594*", "3739025", "01/12/26", "01/12/26", "21,924.00", "60,204.00", totDed = "7,233.00", net = "52,971.00")
        p1 += addMonthRow(0, 500f, "December", "2026", "Regular", "Salary", "-202612", "", "", "", "21,924.00", "60,204.00", totDed = "7,233.00", net = "52,971.00")
        p1 += addMonthRow(0, 530f, "January", "2027", "Regular", "Salary", "-202701", "", "", "", "21,924.00", "60,204.00", totDed = "7,233.00", net = "52,971.00")

        // Page 2: February 2027 followed by Total Allowances / Total Deductions
        val p2 = mutableListOf<PdfWordToken>()
        p2 += addMonthRow(1, 88f, "February", "2027", "Regular", "Salary", "-202702", "", "", "", "21,924.00", "60,204.00", totDed = "7,233.00", net = "52,971.00")
        p2 += PdfWordToken(1, 90f, 120f, 130f, "Total")
        p2 += PdfWordToken(1, 122f, 180f, 130f, "Allowances")

        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1, p2),
            pageWidths = listOf(842f, 842f),
            rawText = rawHeaderText
        )

        assertEquals("Raju Jat", res.bundle.master.employeeName)
        assertEquals("PEEO SIDDIYAS", res.bundle.master.officeName)
        assertEquals("Teacher", res.bundle.master.employeePost)
        assertEquals("L-10", res.bundle.master.payLevel)
        assertEquals("GPF0850939", res.bundle.master.gpfNumber)
        assertEquals(34800L, res.bundle.master.marchBasicPay)
        assertEquals(3000L, res.bundle.master.siMonthlyDeduction)
        assertEquals(2100L, res.bundle.master.groupInsuranceAccidental)
        assertEquals("10%", res.bundle.master.hraRate)

        assertEquals(13, res.parsedEntryCount)
        assertEquals(714792L, res.matchedTotalGross)
        assertEquals(91725L, res.matchedTotalDeduction)
        assertEquals(623067L, res.matchedTotalNet)
        assertEquals(45L, res.bundle.rows[4].otherDeduction) // July 2026
        assertEquals(2784L, res.bundle.rows[12].da) // June DA Arrear in row 12
        assertEquals(2784L, res.bundle.rows[12].gpf)
        assertEquals("", res.bundle.rows[9].billInfo) // Dec -202612 -> empty
        assertEquals("508251420-30/03/26 / TV:126570-08/04/26", res.bundle.rows[0].billInfo)
        assertEquals(714792L, res.pdfSummaryGross)
        assertEquals(91725L, res.pdfSummaryDeduction)
        assertEquals(0L, res.bundle.rows[0].otherAllowance)
        assertEquals(34800L, res.bundle.rows[0].basicPay)
        assertEquals(3480L, res.bundle.rows[0].hra)
        assertEquals(20184L, res.bundle.rows[0].da)
        assertEquals(3575L, res.bundle.rows[0].gpf)
        assertEquals(3000L, res.bundle.rows[0].si)
        assertEquals(658L, res.bundle.rows[0].rghs)
        assertEquals(false, res.hasAnyWarning)
        assertEquals(true, res.buildSummaryBannerText().contains("100% मैच हुआ"))
    }

    @Test
    fun parsePositionedPages_matchesComplexBhagwanSinghPdfWithSilAndItaxAndMissingMonths() {
        val rawHeader = """
            DDO Code : 17327 Office Name : GSSS, SALRIYAKALA TAN : JDHG09339B
            Employee Name : BHAGWAN SINGH RAJPOOT Employee ID : RJBW199908007510
            Designation : Senior Teacher (वरिष्ठ अध्यापक) Pay Scale : L12
            GPF Number : 927264 Account No : 61171489909 PAN : AJMPR0635F
            Total Allowances: 1,182,447.00 Total Deductions: 353,586.00 Total Net Amount : 828,861.00
        """.trimIndent()

        val p1 = mutableListOf(
            PdfWordToken(0, 25f, 45f, 160f, "Pay"),
            PdfWordToken(0, 48f, 75f, 160f, "Month"),
            PdfWordToken(0, 88f, 105f, 160f, "Bill"),
            PdfWordToken(0, 107f, 128f, 160f, "Type"),
            PdfWordToken(0, 152f, 168f, 160f, "Bill"),
            PdfWordToken(0, 170f, 184f, 160f, "No."),
            PdfWordToken(0, 206f, 222f, 160f, "Bill"),
            PdfWordToken(0, 224f, 244f, 160f, "Date"),
            PdfWordToken(0, 340f, 405f, 160f, "Allowances"),
            PdfWordToken(0, 470f, 502f, 160f, "Gross"),
            PdfWordToken(0, 466f, 506f, 170f, "Amount"),
            PdfWordToken(0, 580f, 645f, 160f, "Deductions"),
            PdfWordToken(0, 730f, 756f, 160f, "Total"),
            PdfWordToken(0, 720f, 764f, 170f, "Deductions"),
            PdfWordToken(0, 795f, 815f, 160f, "Net")
        )

        fun regRow(
            page: Int, y: Float, month: String, billNo: String, tvNo: String,
            billDt: String, tvDt: String, basic: String, hra: String, da: String,
            gross: String, gpf: String, sip: String, gis: String? = null,
            silInRightCol: Boolean = false, dineshExtra: Boolean = false,
            totDed: String, net: String
        ): List<PdfWordToken> {
            val l = mutableListOf(
                PdfWordToken(page, 25f, 62f, y, month),
                PdfWordToken(page, 25f, 52f, y + 10f, "2026"),
                PdfWordToken(page, 85f, 122f, y, "Regular"),
                PdfWordToken(page, 85f, 120f, y + 10f, "Salary"),
                PdfWordToken(page, 148f, 194f, y, billNo),
                PdfWordToken(page, 148f, 188f, y + 10f, tvNo),
                PdfWordToken(page, 204f, 244f, y, billDt),
                PdfWordToken(page, 204f, 244f, y + 10f, tvDt),
                // Allowances
                PdfWordToken(page, 260f, 286f, y, "Basic"),
                PdfWordToken(page, 314f, 348f, y, basic),
                PdfWordToken(page, 260f, 282f, y + 10f, "HRA"),
                PdfWordToken(page, 314f, 348f, y + 10f, hra),
                PdfWordToken(page, 355f, 372f, y, "DA"),
                PdfWordToken(page, 405f, 446f, y, da),
                PdfWordToken(page, 466f, 506f, y, gross),
                // Deductions left
                PdfWordToken(page, 522f, 544f, y, "ITax"),
                PdfWordToken(page, 566f, 602f, y, "9,000.00"),
                PdfWordToken(page, 522f, 548f, y + 10f, "RGHS"),
                PdfWordToken(page, 574f, 602f, y + 10f, "875.00"),
                // Deductions right
                PdfWordToken(page, 628f, 648f, y, "GPF"),
                PdfWordToken(page, 686f, 722f, y, gpf),
                PdfWordToken(page, 628f, 646f, y + 10f, "SIP"),
                PdfWordToken(page, 686f, 722f, y + 10f, sip)
            )
            if (gis != null) {
                l += PdfWordToken(page, 522f, 540f, y + 20f, "GIS")
                l += PdfWordToken(page, 574f, 602f, y + 20f, gis)
            }
            if (silInRightCol) {
                l += PdfWordToken(page, 628f, 646f, y + 20f, "SIL")
                l += PdfWordToken(page, 682f, 722f, y + 20f, "20,000.00")
            } else {
                l += PdfWordToken(page, 522f, 540f, y + 20f, "SIL")
                l += PdfWordToken(page, 562f, 602f, y + 20f, "20,000.00")
            }
            if (dineshExtra) {
                // Top-aligned 45.00 right on DINESH line, with wrapped text below!
                l += PdfWordToken(page, 628f, 668f, y + 20f, "DINESH")
                l += PdfWordToken(page, 700f, 722f, y + 20f, "45.00")
                l += PdfWordToken(page, 628f, 678f, y + 29f, "CHOUDHAR")
                l += PdfWordToken(page, 628f, 654f, y + 38f, "Y ILD")
                l += PdfWordToken(page, 628f, 682f, y + 47f, "DEDUCTION")
            }
            l += PdfWordToken(page, 726f, 762f, y, totDed)
            l += PdfWordToken(page, 785f, 822f, y, net)
            return l
        }

        p1 += regRow(0, 190f, "March", "508061951", "55373", "25/03/26", "02/04/26", "71100.00", "7110.00", "41,238.00", "119,448.00", "4,200.00", "3,000.00", totDed = "37,075.00", net = "82,373.00")
        // April Surrender Bill(15 days)
        p1 += listOf(
            PdfWordToken(0, 25f, 52f, 225f, "April"),
            PdfWordToken(0, 25f, 52f, 235f, "2026"),
            PdfWordToken(0, 82f, 126f, 225f, "Surrender"),
            PdfWordToken(0, 82f, 134f, 235f, "Bill(15 days)"),
            PdfWordToken(0, 148f, 194f, 225f, "508281153"),
            PdfWordToken(0, 148f, 188f, 235f, "1826875"),
            PdfWordToken(0, 204f, 244f, 225f, "09/04/26"),
            PdfWordToken(0, 204f, 244f, 235f, "05/08/26"),
            PdfWordToken(0, 260f, 286f, 225f, "Basic"),
            PdfWordToken(0, 314f, 348f, 225f, "35550.00"),
            PdfWordToken(0, 355f, 372f, 225f, "DA"),
            PdfWordToken(0, 405f, 446f, 225f, "20,619.00"),
            PdfWordToken(0, 468f, 506f, 225f, "56,169.00"),
            PdfWordToken(0, 785f, 822f, 225f, "56,169.00")
        )
        p1 += regRow(0, 260f, "April", "508416211", "448376", "22/04/26", "01/05/26", "71100.00", "7110.00", "41,238.00", "119,448.00", "4,200.00", "3,000.00", gis = "700.00", silInRightCol = true, totDed = "37,775.00", net = "81,673.00")
        p1 += regRow(0, 298f, "May", "508977438", "791830", "23/05/26", "01/06/26", "71100.00", "7110.00", "42,660.00", "120,870.00", "4,200.00", "3,000.00", totDed = "37,075.00", net = "83,795.00")
        // June DA
        p1 += listOf(
            PdfWordToken(0, 25f, 52f, 335f, "June"),
            PdfWordToken(0, 25f, 52f, 345f, "2026"),
            PdfWordToken(0, 88f, 106f, 335f, "DA"),
            PdfWordToken(0, 148f, 194f, 335f, "509350948"),
            PdfWordToken(0, 148f, 188f, 345f, "1108566"),
            PdfWordToken(0, 204f, 244f, 335f, "22/06/26"),
            PdfWordToken(0, 204f, 244f, 345f, "24/06/26"),
            PdfWordToken(0, 260f, 278f, 335f, "DA"),
            PdfWordToken(0, 314f, 348f, 335f, "5688.00"),
            PdfWordToken(0, 470f, 506f, 335f, "5,688.00"),
            PdfWordToken(0, 522f, 544f, 335f, "GPF"),
            PdfWordToken(0, 566f, 602f, 335f, "5,688.00"),
            PdfWordToken(0, 728f, 762f, 335f, "5,688.00"),
            PdfWordToken(0, 795f, 822f, 335f, "0.00")
        )
        p1 += regRow(0, 365f, "June", "509404295", "1164690", "22/06/26", "01/07/26", "71100.00", "7110.00", "42,660.00", "120,870.00", "4,200.00", "3,000.00", totDed = "37,075.00", net = "83,795.00")
        p1 += regRow(0, 405f, "July", "509904523", "1676052", "22/07/26", "01/08/26", "73200.00", "7320.00", "43,920.00", "124,440.00", "4,800.00", "3,000.00", dineshExtra = true, totDed = "37,720.00", net = "86,720.00")
        p1 += regRow(0, 460f, "August", "510602767", "2186488", "23/08/26", "01/09/26", "73200.00", "7320.00", "43,920.00", "124,440.00", "4,800.00", "3,000.00", totDed = "37,675.00", net = "86,765.00")
        p1 += regRow(0, 495f, "September", "511132972", "2617433", "21/09/26", "01/10/26", "73200.00", "7320.00", "43,920.00", "124,440.00", "4,800.00", "3,000.00", totDed = "37,675.00", net = "86,765.00")
        p1 += regRow(0, 530f, "October", "511762147", "3108217", "22/10/26", "02/11/26", "73200.00", "7320.00", "43,920.00", "124,440.00", "4,800.00", "3,000.00", totDed = "37,675.00", net = "86,765.00")

        // Page 2: Nov Bonus, Nov DA, Nov Regular + Summary stop
        val p2 = mutableListOf(
            PdfWordToken(1, 25f, 65f, 88f, "November"),
            PdfWordToken(1, 25f, 52f, 98f, "2026"),
            PdfWordToken(1, 88f, 118f, 88f, "Bonus"),
            PdfWordToken(1, 148f, 194f, 88f, "512032468"),
            PdfWordToken(1, 148f, 188f, 98f, "3308498"),
            PdfWordToken(1, 204f, 244f, 88f, "03/11/26"),
            PdfWordToken(1, 204f, 244f, 98f, "05/11/26"),
            PdfWordToken(1, 260f, 290f, 88f, "Bonus"),
            PdfWordToken(1, 314f, 348f, 88f, "6774.00"),
            PdfWordToken(1, 470f, 506f, 88f, "6,774.00"),
            PdfWordToken(1, 522f, 544f, 88f, "GPF"),
            PdfWordToken(1, 566f, 602f, 88f, "1,694.00"),
            PdfWordToken(1, 728f, 762f, 88f, "1,694.00"),
            PdfWordToken(1, 785f, 822f, 88f, "5,080.00"),

            PdfWordToken(1, 25f, 65f, 116f, "November"),
            PdfWordToken(1, 25f, 52f, 126f, "2026"),
            PdfWordToken(1, 88f, 106f, 116f, "DA"),
            PdfWordToken(1, 148f, 194f, 116f, "512399004"),
            PdfWordToken(1, 148f, 188f, 126f, "3616962"),
            PdfWordToken(1, 204f, 244f, 116f, "20/11/26"),
            PdfWordToken(1, 204f, 244f, 126f, "23/11/26"),
            PdfWordToken(1, 260f, 278f, 116f, "DA"),
            PdfWordToken(1, 314f, 348f, 116f, "8784.00"),
            PdfWordToken(1, 470f, 506f, 116f, "8,784.00"),
            PdfWordToken(1, 522f, 544f, 116f, "GPF"),
            PdfWordToken(1, 566f, 602f, 116f, "8,784.00"),
            PdfWordToken(1, 728f, 762f, 116f, "8,784.00"),
            PdfWordToken(1, 795f, 822f, 116f, "0.00")
        )
        p2 += regRow(1, 144f, "November", "512473644", "3769103", "23/11/26", "01/12/26", "73200.00", "7320.00", "46,116.00", "126,636.00", "4,800.00", "3,000.00", totDed = "37,675.00", net = "88,961.00")
        p2 += PdfWordToken(1, 90f, 120f, 190f, "Total")
        p2 += PdfWordToken(1, 122f, 180f, 190f, "Allowances")

        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1, p2),
            pageWidths = listOf(842f, 842f),
            rawText = rawHeader
        )

        assertEquals("BHAGWAN SINGH RAJPOOT", res.bundle.master.employeeName)
        assertEquals("L-12", res.bundle.master.payLevel)
        assertEquals("10%", res.bundle.master.hraRate)
        assertEquals(71100L, res.bundle.master.marchBasicPay)
        assertEquals(13, res.parsedEntryCount)
        assertEquals(1182447L, res.matchedTotalGross)
        assertEquals(353586L, res.matchedTotalDeduction)
        assertEquals(828861L, res.matchedTotalNet)
        assertEquals(81000L, res.bundle.rows.sumOf { it.incomeTaxTds })
        assertEquals(180000L, res.bundle.rows.sumOf { it.siLoanInt })
        assertEquals(56966L, res.bundle.rows.sumOf { it.gpf })
        assertEquals(27000L, res.bundle.rows.sumOf { it.si })
        assertEquals(7875L, res.bundle.rows.sumOf { it.rghs })
        assertEquals(700L, res.bundle.rows.sumOf { it.groupInsurance })
        assertEquals(45L, res.bundle.rows.sumOf { it.otherDeduction })
        assertEquals(true, res.customDeductionNotes.any { it.contains("DINESH CHOUDHAR") })
        assertEquals(false, res.hasAnyWarning)

        // Verify missing months Dec/Jan/Feb & interactive system projection
        assertEquals(listOf("Dec/2026", "Jan/2027", "Feb/2027"), res.missingRegularMonthLabels())
        val projected = res.withProjectedMissingMonths()
        assertEquals(3, projected.projectedMonthsCount)
        assertEquals(false, projected.hasAnyWarning)
        assertEquals(73200L, projected.bundle.rows[9].basicPay)
        assertEquals(46116L, projected.bundle.rows[9].da)
        assertEquals(7320L, projected.bundle.rows[9].hra)
        assertEquals(4800L, projected.bundle.rows[9].gpf)
        assertEquals(3000L, projected.bundle.rows[9].si)
        assertEquals(250L, projected.bundle.rows[9].hitkariNidhi)
        // PDF rows & special rows remain untouched
        assertEquals(180000L, projected.bundle.rows.sumOf { it.siLoanInt })
        assertEquals(81000L, projected.bundle.rows.sumOf { it.incomeTaxTds })
    }

    @Test
    fun parsePositionedPages_handlesRealVerticallyCenteredMonthRowsAndSingleTokenTotalStop() {
        val rawHeader = """
            DDO Code : 17327 Office Name : GSSS, SALRIYAKALA TAN : JDHG09339B
            Employee Name : BHAGWAN SINGH RAJPOOT Employee ID : RJBW199908007510
            Designation : Senior Teacher (वरिष्ठ अध्यापक) Pay Scale : L12
            GPF Number : 927264 Account No : 61171489909 PAN : AJMPR0635F
            Total Allowances: 491,394.00 Total Deductions: 149,545.00 Total Net Amount : 341,849.00
        """.trimIndent()

        // Exact coordinates from real IFMS 3.0 PDF where Month/Year is vertically centered 5-15pt below Basic/Net/Gross!
        val p1 = listOf(
            PdfWordToken(0, 36.0f, 75.0f, 176.8f, "Pay Month"),
            PdfWordToken(0, 94.8f, 130.0f, 181.4f, "Bill Type"),
            PdfWordToken(0, 154.3f, 185.0f, 176.8f, "Bill No."),
            PdfWordToken(0, 208.8f, 240.0f, 176.8f, "Bill Date"),
            PdfWordToken(0, 273.5f, 440.0f, 181.4f, "-----------------------Allowances---------------------"),
            PdfWordToken(0, 470.8f, 495.0f, 176.8f, "Gross"),
            PdfWordToken(0, 467.8f, 502.0f, 186.0f, "Amount"),
            PdfWordToken(0, 535.1f, 700.0f, 181.4f, "---------------------Deductions--------------------"),
            PdfWordToken(0, 724.1f, 745.0f, 176.8f, "Total"),
            PdfWordToken(0, 715.1f, 758.0f, 186.0f, "Deductions"),
            PdfWordToken(0, 778.8f, 795.0f, 176.8f, "Net"),

            // March Regular (3-line deductions: March is at 207.9, top line is 202.5 = 5.4pt ABOVE March!)
            PdfWordToken(0, 36.0f, 60.0f, 207.9f, "March"),
            PdfWordToken(0, 36.0f, 55.0f, 216.0f, "2026"),
            PdfWordToken(0, 98.5f, 128.0f, 208.0f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 215.9f, "Salary"),
            PdfWordToken(0, 151.4f, 190.0f, 208.0f, "508061951"),
            PdfWordToken(0, 158.4f, 182.0f, 215.9f, "55373"),
            PdfWordToken(0, 211.4f, 242.0f, 204.5f, "25/03/26"),
            PdfWordToken(0, 211.4f, 242.0f, 212.4f, "02/04/26"),
            PdfWordToken(0, 259.4f, 280.0f, 202.5f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 203.4f, "71100.00"),
            PdfWordToken(0, 259.4f, 278.0f, 211.4f, "HRA"),
            PdfWordToken(0, 321.0f, 349.0f, 212.3f, "7110.00"),
            PdfWordToken(0, 357.3f, 370.0f, 202.5f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 203.4f, "41,238.00"),
            PdfWordToken(0, 470.7f, 508.0f, 203.7f, "119,448.00"),
            PdfWordToken(0, 518.4f, 536.0f, 202.5f, "ITax"),
            PdfWordToken(0, 578.2f, 608.0f, 203.4f, "9,000.00"),
            PdfWordToken(0, 518.4f, 542.0f, 211.4f, "RGHS"),
            PdfWordToken(0, 583.4f, 608.0f, 212.3f, "875.00"),
            PdfWordToken(0, 518.4f, 532.0f, 220.3f, "SIL"),
            PdfWordToken(0, 574.7f, 608.0f, 221.2f, "20,000.00"),
            PdfWordToken(0, 626.2f, 644.0f, 202.5f, "GPF"),
            PdfWordToken(0, 691.0f, 720.0f, 202.5f, "4,200.00"),
            PdfWordToken(0, 626.2f, 640.0f, 210.3f, "SIP"),
            PdfWordToken(0, 691.0f, 720.0f, 210.3f, "3,000.00"),
            PdfWordToken(0, 725.6f, 758.0f, 202.5f, "37,075.00"),
            PdfWordToken(0, 775.2f, 808.0f, 202.8f, "82,373.00"),

            // June Regular right above July
            PdfWordToken(0, 36.0f, 56.0f, 373.5f, "June"),
            PdfWordToken(0, 36.0f, 55.0f, 381.6f, "2026"),
            PdfWordToken(0, 98.5f, 128.0f, 373.6f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 381.5f, "Salary"),
            PdfWordToken(0, 151.4f, 190.0f, 373.6f, "509404295"),
            PdfWordToken(0, 154.9f, 185.0f, 381.5f, "1164690"),
            PdfWordToken(0, 211.4f, 242.0f, 370.1f, "22/06/26"),
            PdfWordToken(0, 211.4f, 242.0f, 378.0f, "01/07/26"),
            PdfWordToken(0, 259.4f, 280.0f, 368.1f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 369.0f, "71100.00"),
            PdfWordToken(0, 259.4f, 278.0f, 377.0f, "HRA"),
            PdfWordToken(0, 321.0f, 349.0f, 377.9f, "7110.00"),
            PdfWordToken(0, 357.3f, 370.0f, 368.1f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 369.0f, "42,660.00"),
            PdfWordToken(0, 470.7f, 508.0f, 369.3f, "120,870.00"),
            PdfWordToken(0, 518.4f, 536.0f, 368.1f, "ITax"),
            PdfWordToken(0, 578.2f, 608.0f, 369.0f, "9,000.00"),
            PdfWordToken(0, 518.4f, 542.0f, 377.0f, "RGHS"),
            PdfWordToken(0, 583.4f, 608.0f, 377.9f, "875.00"),
            PdfWordToken(0, 518.4f, 532.0f, 385.9f, "SIL"),
            PdfWordToken(0, 574.7f, 608.0f, 386.8f, "20,000.00"),
            PdfWordToken(0, 626.2f, 644.0f, 368.1f, "GPF"),
            PdfWordToken(0, 691.0f, 720.0f, 368.1f, "4,200.00"),
            PdfWordToken(0, 626.2f, 640.0f, 375.9f, "SIP"),
            PdfWordToken(0, 691.0f, 720.0f, 375.9f, "3,000.00"),
            PdfWordToken(0, 725.6f, 758.0f, 368.1f, "37,075.00"),
            PdfWordToken(0, 775.2f, 808.0f, 368.4f, "83,795.00"),

            // July Regular: July centered at 418.3, while top line (Basic/DA/Gross/Net/ITax/GPF) is 15.4pt higher at 402.9!
            PdfWordToken(0, 36.0f, 55.0f, 418.3f, "July"),
            PdfWordToken(0, 36.0f, 55.0f, 426.5f, "2026"),
            PdfWordToken(0, 98.5f, 128.0f, 418.5f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 426.3f, "Salary"),
            PdfWordToken(0, 151.4f, 190.0f, 418.5f, "509904523"),
            PdfWordToken(0, 154.9f, 185.0f, 426.3f, "1676052"),
            PdfWordToken(0, 211.4f, 242.0f, 415.0f, "22/07/26"),
            PdfWordToken(0, 211.4f, 242.0f, 422.8f, "01/08/26"),
            PdfWordToken(0, 259.4f, 280.0f, 402.9f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 403.7f, "73200.00"),
            PdfWordToken(0, 259.4f, 278.0f, 411.8f, "HRA"),
            PdfWordToken(0, 321.0f, 349.0f, 412.7f, "7320.00"),
            PdfWordToken(0, 357.3f, 370.0f, 402.9f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 403.7f, "43,920.00"),
            PdfWordToken(0, 470.7f, 508.0f, 404.1f, "124,440.00"),
            PdfWordToken(0, 518.4f, 536.0f, 402.9f, "ITax"),
            PdfWordToken(0, 578.2f, 608.0f, 403.7f, "9,000.00"),
            PdfWordToken(0, 518.4f, 542.0f, 411.8f, "RGHS"),
            PdfWordToken(0, 583.4f, 608.0f, 412.7f, "875.00"),
            PdfWordToken(0, 518.4f, 532.0f, 420.7f, "SIL"),
            PdfWordToken(0, 574.7f, 608.0f, 421.6f, "20,000.00"),
            PdfWordToken(0, 626.2f, 644.0f, 402.9f, "GPF"),
            PdfWordToken(0, 691.0f, 720.0f, 402.9f, "4,800.00"),
            PdfWordToken(0, 626.2f, 640.0f, 410.7f, "SIP"),
            PdfWordToken(0, 691.0f, 720.0f, 410.7f, "3,000.00"),
            PdfWordToken(0, 626.2f, 656.0f, 418.5f, "DINESH"),
            PdfWordToken(0, 699.7f, 720.0f, 418.5f, "45.00"),
            PdfWordToken(0, 626.2f, 668.0f, 426.3f, "CHOUDHAR"),
            PdfWordToken(0, 626.2f, 650.0f, 434.1f, "Y ILD"),
            PdfWordToken(0, 626.2f, 672.0f, 441.9f, "DEDUCTION"),
            PdfWordToken(0, 725.6f, 758.0f, 402.9f, "37,720.00"),
            PdfWordToken(0, 775.2f, 808.0f, 403.2f, "86,720.00")
        )

        // Page 2 without column headers, followed by single-token "Total Allowances" summary section
        val p2 = listOf(
            PdfWordToken(1, 649.7f, 705.0f, 60.3f, "Financial Year"),
            PdfWordToken(1, 730.0f, 775.0f, 60.3f, "2026-2027"),
            PdfWordToken(1, 36.0f, 70.0f, 155.8f, "November"),
            PdfWordToken(1, 36.0f, 55.0f, 163.9f, "2026"),
            PdfWordToken(1, 98.5f, 128.0f, 155.9f, "Regular"),
            PdfWordToken(1, 101.5f, 126.0f, 163.7f, "Salary"),
            PdfWordToken(1, 151.4f, 190.0f, 155.9f, "512473644"),
            PdfWordToken(1, 154.9f, 185.0f, 163.7f, "3769103"),
            PdfWordToken(1, 211.4f, 242.0f, 152.4f, "23/11/26"),
            PdfWordToken(1, 211.4f, 242.0f, 160.2f, "01/12/26"),
            PdfWordToken(1, 259.4f, 280.0f, 150.3f, "Basic"),
            PdfWordToken(1, 317.5f, 349.0f, 151.2f, "73200.00"),
            PdfWordToken(1, 259.4f, 278.0f, 159.2f, "HRA"),
            PdfWordToken(1, 321.0f, 349.0f, 160.1f, "7320.00"),
            PdfWordToken(1, 357.3f, 370.0f, 150.3f, "DA"),
            PdfWordToken(1, 418.8f, 452.0f, 151.2f, "46,116.00"),
            PdfWordToken(1, 470.7f, 508.0f, 151.6f, "126,636.00"),
            PdfWordToken(1, 518.4f, 536.0f, 150.3f, "ITax"),
            PdfWordToken(1, 578.2f, 608.0f, 151.2f, "9,000.00"),
            PdfWordToken(1, 518.4f, 542.0f, 159.2f, "RGHS"),
            PdfWordToken(1, 583.4f, 608.0f, 160.1f, "875.00"),
            PdfWordToken(1, 518.4f, 532.0f, 168.2f, "SIL"),
            PdfWordToken(1, 574.7f, 608.0f, 169.1f, "20,000.00"),
            PdfWordToken(1, 626.2f, 644.0f, 150.3f, "GPF"),
            PdfWordToken(1, 691.0f, 720.0f, 150.3f, "4,800.00"),
            PdfWordToken(1, 626.2f, 640.0f, 158.1f, "SIP"),
            PdfWordToken(1, 691.0f, 720.0f, 158.1f, "3,000.00"),
            PdfWordToken(1, 725.6f, 758.0f, 150.3f, "37,675.00"),
            PdfWordToken(1, 775.2f, 808.0f, 150.6f, "88,961.00"),
            // Single-token "Total Allowances" summary row that must stop parsing on Page 2
            PdfWordToken(1, 99.6f, 168.0f, 198.6f, "Total Allowances"),
            PdfWordToken(1, 341.3f, 412.0f, 198.6f, "Total Deductions"),
            PdfWordToken(1, 283.4f, 305.0f, 211.7f, "ITax"),
            PdfWordToken(1, 431.0f, 462.0f, 211.7f, "81,000.00")
        )

        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1, p2),
            pageWidths = listOf(841.9f, 841.9f),
            rawText = rawHeader
        )

        assertEquals(4, res.parsedEntryCount)
        assertEquals(491394L, res.matchedTotalGross)
        assertEquals(149545L, res.matchedTotalDeduction)
        assertEquals(36000L, res.bundle.rows.sumOf { it.incomeTaxTds })
        assertEquals(false, res.hasAnyWarning)
        assertEquals(71100L, res.bundle.rows[0].basicPay) // March
        assertEquals(71100L, res.bundle.rows[3].basicPay) // June
        assertEquals(73200L, res.bundle.rows[4].basicPay) // July
        assertEquals(45L, res.bundle.rows[4].otherDeduction)
        assertEquals(73200L, res.bundle.rows[8].basicPay) // November
        assertEquals(0L, res.bundle.rows[8].otherAllowance) // Summary ITax 81,000 didn't leak!
    }

    @Test
    fun parsePositionedPages_detectsSalaryFixationOtherBillsAndRoutesOnYesOrNo() {
        val rawHeader = """
            DDO Code : 803916 Office Name : PEEO SIDDIYAS TAN :
            Employee Name : Raju Jat Pay Scale : L10
            Total Allowances: 81,464.00 Total Deductions: 9,533.00 Total Net Amount : 71,931.00
        """.trimIndent()

        val p1 = listOf(
            PdfWordToken(0, 36.0f, 75.0f, 176.8f, "Pay Month"),
            PdfWordToken(0, 94.8f, 130.0f, 181.4f, "Bill Type"),
            PdfWordToken(0, 154.3f, 185.0f, 176.8f, "Bill No."),
            PdfWordToken(0, 208.8f, 240.0f, 176.8f, "Bill Date"),
            PdfWordToken(0, 273.5f, 440.0f, 181.4f, "-----------------------Allowances---------------------"),
            PdfWordToken(0, 470.8f, 495.0f, 176.8f, "Gross"),
            PdfWordToken(0, 467.8f, 502.0f, 186.0f, "Amount"),
            PdfWordToken(0, 535.1f, 700.0f, 181.4f, "---------------------Deductions--------------------"),
            PdfWordToken(0, 724.1f, 745.0f, 176.8f, "Total"),
            PdfWordToken(0, 715.1f, 758.0f, 186.0f, "Deductions"),
            PdfWordToken(0, 778.8f, 795.0f, 176.8f, "Net"),

            // Row 1: March Regular Salary
            PdfWordToken(0, 36.0f, 60.0f, 204.6f, "March"),
            PdfWordToken(0, 36.0f, 55.0f, 212.8f, "2026"),
            PdfWordToken(0, 98.5f, 128.0f, 204.8f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 212.6f, "Salary"),
            PdfWordToken(0, 149.6f, 190.0f, 204.8f, "508251420*"),
            PdfWordToken(0, 211.4f, 240.0f, 201.3f, "30/03/26"),
            PdfWordToken(0, 259.4f, 280.0f, 201.3f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 202.2f, "34800.00"),
            PdfWordToken(0, 259.4f, 278.0f, 210.2f, "HRA"),
            PdfWordToken(0, 321.0f, 349.0f, 211.1f, "3480.00"),
            PdfWordToken(0, 357.3f, 370.0f, 201.3f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 202.2f, "20,184.00"),
            PdfWordToken(0, 474.2f, 506.0f, 204.8f, "58,464.00"),
            PdfWordToken(0, 518.4f, 560.0f, 203.5f, "GPF 2004"),
            PdfWordToken(0, 578.2f, 610.0f, 204.4f, "3,575.00"),
            PdfWordToken(0, 518.4f, 534.0f, 212.4f, "SIP"),
            PdfWordToken(0, 578.2f, 610.0f, 213.3f, "3,000.00"),
            PdfWordToken(0, 626.2f, 650.0f, 203.5f, "RGHS"),
            PdfWordToken(0, 696.2f, 718.0f, 203.5f, "658.00"),
            PdfWordToken(0, 729.0f, 758.0f, 203.5f, "7,233.00"),
            PdfWordToken(0, 775.2f, 808.0f, 203.8f, "51,231.00"),

            // Row 2: July Fixation Arrear
            PdfWordToken(0, 36.0f, 55.0f, 238.0f, "July"),
            PdfWordToken(0, 36.0f, 55.0f, 246.0f, "2026"),
            PdfWordToken(0, 95.0f, 130.0f, 238.0f, "Fixation"),
            PdfWordToken(0, 98.0f, 126.0f, 246.0f, "Arrear"),
            PdfWordToken(0, 149.6f, 190.0f, 238.0f, "510000111"),
            PdfWordToken(0, 211.4f, 240.0f, 238.0f, "15/07/26"),
            PdfWordToken(0, 259.4f, 280.0f, 236.0f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 236.0f, "10000.00"),
            PdfWordToken(0, 357.3f, 370.0f, 236.0f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 236.0f, "5,000.00"),
            PdfWordToken(0, 474.2f, 506.0f, 236.0f, "15,000.00"),
            PdfWordToken(0, 518.4f, 540.0f, 236.0f, "GPF"),
            PdfWordToken(0, 578.2f, 610.0f, 236.0f, "1,500.00"),
            PdfWordToken(0, 729.0f, 758.0f, 236.0f, "1,500.00"),
            PdfWordToken(0, 775.2f, 808.0f, 236.0f, "13,500.00"),

            // Row 3: October Other Bill (Medical Reimbursement)
            PdfWordToken(0, 36.0f, 65.0f, 270.0f, "October"),
            PdfWordToken(0, 36.0f, 55.0f, 278.0f, "2026"),
            PdfWordToken(0, 95.0f, 130.0f, 270.0f, "Medical"),
            PdfWordToken(0, 149.6f, 190.0f, 270.0f, "512000222"),
            PdfWordToken(0, 211.4f, 240.0f, 270.0f, "18/10/26"),
            PdfWordToken(0, 259.4f, 290.0f, 268.0f, "Other"),
            PdfWordToken(0, 317.5f, 349.0f, 268.0f, "8000.00"),
            PdfWordToken(0, 474.2f, 506.0f, 268.0f, "8,000.00"),
            PdfWordToken(0, 518.4f, 540.0f, 268.0f, "ITax"),
            PdfWordToken(0, 578.2f, 610.0f, 268.0f, "800.00"),
            PdfWordToken(0, 729.0f, 758.0f, 268.0f, "800.00"),
            PdfWordToken(0, 775.2f, 808.0f, 268.0f, "7,200.00")
        )

        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1),
            pageWidths = listOf(841.9f),
            rawText = rawHeader
        )

        assertEquals(2, res.extraOtherBills.size)
        assertEquals(18, res.extraOtherBills[0].targetRowIndex)
        assertEquals(19, res.extraOtherBills[1].targetRowIndex)
        assertEquals(81464L, res.matchedTotalGross)
        assertEquals(15000L, res.bundle.rows[18].grossSalary)
        assertEquals(8000L, res.bundle.rows[19].grossSalary)
        assertEquals(false, res.hasAnyWarning)

        // When user taps No (exclude from Other rows)
        val excluded = res.withExtraOtherBills(false)
        assertEquals(0L, excluded.bundle.rows[18].grossSalary)
        assertEquals(0L, excluded.bundle.rows[19].grossSalary)
        assertEquals(58464L, excluded.matchedTotalGross)
        assertEquals(7233L, excluded.matchedTotalDeduction)
        assertEquals(false, excluded.hasAnyWarning)

        // When user toggles back to Yes (put in Other 1 / Other 2)
        val reIncluded = excluded.withExtraOtherBills(true)
        assertEquals(15000L, reIncluded.bundle.rows[18].grossSalary)
        assertEquals(8000L, reIncluded.bundle.rows[19].grossSalary)
        assertEquals(81464L, reIncluded.matchedTotalGross)
        assertEquals(false, reIncluded.hasAnyWarning)
    }

    @Test
    fun parsePositionedPages_zeroLicInPdfDoesNotInheritStaleBaseMasterLic() {
        val rawHeader = """
            Government Of Rajasthan
            GA55 A
            DDO Code : 803916 Office Name : GPS TEST SCHOOL TAN : JDHS12345A
            Employee Name : Test Teacher Employee ID : RJBW202300000001
            Designation : Teacher Pay Scale : L-10
            GPF Number : GPF000001 Account No : 1234567890 PAN : ABCDE1234F
        """.trimIndent()

        val p1 = listOf(
            PdfWordToken(0, 36.0f, 75.0f, 176.8f, "Pay Month"),
            PdfWordToken(0, 94.8f, 130.0f, 181.4f, "Bill Type"),
            PdfWordToken(0, 154.3f, 185.0f, 176.8f, "Bill No."),
            PdfWordToken(0, 208.8f, 240.0f, 176.8f, "Bill Date"),
            PdfWordToken(0, 273.5f, 440.0f, 181.4f, "-----------------------Allowances---------------------"),
            PdfWordToken(0, 470.8f, 495.0f, 176.8f, "Gross"),
            PdfWordToken(0, 535.1f, 700.0f, 181.4f, "---------------------Deductions--------------------"),
            PdfWordToken(0, 724.1f, 745.0f, 176.8f, "Total"),
            PdfWordToken(0, 778.8f, 795.0f, 176.8f, "Net"),
            PdfWordToken(0, 36.0f, 60.0f, 204.6f, "March"),
            PdfWordToken(0, 36.0f, 55.0f, 212.8f, "2026"),
            PdfWordToken(0, 98.5f, 128.0f, 204.8f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 212.6f, "Salary"),
            PdfWordToken(0, 149.6f, 190.0f, 204.8f, "508251420"),
            PdfWordToken(0, 211.4f, 240.0f, 201.3f, "30/03/26"),
            PdfWordToken(0, 259.4f, 280.0f, 201.3f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 202.2f, "35800.00"),
            PdfWordToken(0, 357.3f, 370.0f, 201.3f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 202.2f, "20,764.00"),
            PdfWordToken(0, 474.2f, 506.0f, 204.8f, "56,564.00"),
            PdfWordToken(0, 518.4f, 560.0f, 203.5f, "GPF 2004"),
            PdfWordToken(0, 578.2f, 610.0f, 204.4f, "3,575.00"),
            PdfWordToken(0, 626.2f, 650.0f, 203.5f, "RGHS"),
            PdfWordToken(0, 696.2f, 718.0f, 203.5f, "658.00"),
            PdfWordToken(0, 729.0f, 758.0f, 203.5f, "4,233.00"),
            PdfWordToken(0, 775.2f, 808.0f, 203.8f, "52,331.00")
        )

        val staleSampleBase = EmployeeProfileBundle(
            master = MasterData(
                licMonthly = 3804L,
                siMonthlyDeduction = 5000L,
                groupInsuranceAccidental = 1400L
            )
        )

        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1),
            pageWidths = listOf(841.9f),
            rawText = rawHeader,
            baseBundle = staleSampleBase
        )

        assertEquals(0L, res.bundle.rows[0].lic)
        assertEquals(0L, res.bundle.master.licMonthly)
        assertEquals(0L, res.bundle.master.siMonthlyDeduction)
        assertEquals(0L, res.bundle.master.groupInsuranceAccidental)
    }

    @Test
    fun parsePositionedPages_doesNotMisclassifyPolicyAsLicExtractsCcaAndUsesFyConfig() {
        val rawHeader = """
            Government Of Rajasthan
            GA55 A
            DDO Code : 803916 Office Name : GPS TEST SCHOOL TAN : JDHS12345A
            Employee Name : Test Teacher Employee ID : RJBW202300000002
            Designation : Teacher Pay Scale : L-10
            GPF Number : GPF000002 Account No : 1234567890 PAN : ABCDE1234F
        """.trimIndent()

        val p1 = listOf(
            PdfWordToken(0, 36.0f, 75.0f, 176.8f, "Pay Month"),
            PdfWordToken(0, 94.8f, 130.0f, 181.4f, "Bill Type"),
            PdfWordToken(0, 154.3f, 185.0f, 176.8f, "Bill No."),
            PdfWordToken(0, 208.8f, 240.0f, 176.8f, "Bill Date"),
            PdfWordToken(0, 273.5f, 440.0f, 181.4f, "-----------------------Allowances---------------------"),
            PdfWordToken(0, 470.8f, 495.0f, 176.8f, "Gross"),
            PdfWordToken(0, 535.1f, 700.0f, 181.4f, "---------------------Deductions--------------------"),
            PdfWordToken(0, 724.1f, 745.0f, 176.8f, "Total"),
            PdfWordToken(0, 778.8f, 795.0f, 176.8f, "Net"),
            PdfWordToken(0, 36.0f, 60.0f, 204.6f, "March"),
            PdfWordToken(0, 36.0f, 55.0f, 212.8f, "2027"),
            PdfWordToken(0, 98.5f, 128.0f, 204.8f, "Regular"),
            PdfWordToken(0, 101.5f, 126.0f, 212.6f, "Salary"),
            PdfWordToken(0, 149.6f, 190.0f, 204.8f, "508251420"),
            PdfWordToken(0, 211.4f, 240.0f, 201.3f, "30/03/27"),
            PdfWordToken(0, 259.4f, 280.0f, 201.3f, "Basic"),
            PdfWordToken(0, 317.5f, 349.0f, 202.2f, "35800.00"),
            PdfWordToken(0, 259.4f, 275.0f, 210.2f, "CCA"),
            PdfWordToken(0, 326.0f, 349.0f, 211.1f, "320.00"),
            PdfWordToken(0, 357.3f, 370.0f, 201.3f, "DA"),
            PdfWordToken(0, 418.8f, 452.0f, 202.2f, "20,764.00"),
            PdfWordToken(0, 474.2f, 506.0f, 204.8f, "56,884.00"),
            PdfWordToken(0, 518.4f, 555.0f, 203.5f, "Policy Fee"),
            PdfWordToken(0, 582.0f, 610.0f, 204.4f, "500.00"),
            PdfWordToken(0, 626.2f, 650.0f, 203.5f, "RGHS"),
            PdfWordToken(0, 696.2f, 718.0f, 203.5f, "658.00"),
            PdfWordToken(0, 729.0f, 758.0f, 203.5f, "1,158.00"),
            PdfWordToken(0, 775.2f, 808.0f, 203.8f, "55,726.00")
        )

        val fy2027 = com.rajtax.calculator.model.BudgetConfig(startYear = 2027)
        val res = IfmsGa55aPdfParser.parsePositionedPages(
            tokensByPage = listOf(p1),
            pageWidths = listOf(841.9f),
            rawText = rawHeader,
            config = fy2027
        )

        assertEquals("Mar/2027", res.bundle.rows[0].label)
        assertEquals(320L, res.bundle.rows[0].cca)
        assertEquals("320", res.bundle.master.ccaAmount)
        assertEquals(0L, res.bundle.rows[0].lic)
        assertEquals(0L, res.bundle.master.licMonthly)
        assertEquals(500L, res.bundle.rows[0].otherDeduction)
        assertEquals(false, res.hasAnyWarning)
    }
}
