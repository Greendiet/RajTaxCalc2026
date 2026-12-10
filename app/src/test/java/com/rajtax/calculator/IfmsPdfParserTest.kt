package com.rajtax.calculator

import com.rajtax.calculator.importpdf.IfmsGa55aPdfParser
import com.rajtax.calculator.importpdf.PdfWordToken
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
}
