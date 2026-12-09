package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.TaxComputationResult

@Composable
fun TaxPreviewScreen(
    bundle: EmployeeProfileBundle,
    tax: TaxComputationResult,
    onOpenCombinedPdf: () -> Unit,
    onSaveCombinedPdf: () -> Unit,
    onShareCombinedPdf: () -> Unit,
    onPrintGa55a: () -> Unit,
    onPrintTaxSheet: () -> Unit
) {
    val fmt = IndianFormat::format

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDF2F2)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = tax.payableLabel,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC00000),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "₹ ${fmt(tax.payableOrRefundable)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFC00000),
                    fontSize = 24.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenCombinedPdf,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Text(" Open A4 PDF (GA55A + Tax)", modifier = Modifier.padding(start = 6.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSaveCombinedPdf, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null)
                        Text(" Save PDF", fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    OutlinedButton(onClick = onShareCombinedPdf, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Text(" Share PDF", fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPrintGa55a, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Text(" Print GA55A", fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    OutlinedButton(onClick = onPrintTaxSheet, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Text(" Print Tax Sheet", fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Office of the ${bundle.master.officeName}",
            fontWeight = FontWeight.Bold,
            color = Color(0xFFC00000),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "आयकर गणना प्रपत्र वित्तीय वर्ष : 2026-27 (New Tax Regime)",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF7030A0),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))

        TaxRow("1", "नाम कर्मचारी : ${bundle.master.employeeName} | पद : ${bundle.master.employeePost} (${bundle.master.payLevel})", "PAN: ${bundle.master.pan}")
        TaxRow("2", "आय : वित्तीय वर्ष 2026-27 में प्राप्त कुल वेतन", fmt(tax.row2GrossSalary))
        TaxRow("3", "घटायें- धारा 10(14) कर मुक्त भत्ते", fmt(tax.row3ExemptSec10_14))
        TaxRow("4", "शेष (2-3)", fmt(tax.row4Balance), bold = true)
        TaxRow("5", "स्टैण्डर्ड डिडक्शन 75,000 (अधिकतम) धारा 16(ia)", fmt(tax.row5StdDeduction))
        TaxRow("6", "एनपीएस में नियोक्ता अंशदान धारा 80CCD(2) upto 14%", fmt(tax.row6NpsEmployer))
        TaxRow("7", "पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम 25,000)", fmt(tax.row7FamilyPensionDed))
        TaxRow("8", "नई कर व्यवस्था के तहत कोई अन्य कटौती", fmt(tax.row8OtherDeduction))
        TaxRow("9", "कुल कटौती (5 + 6 + 7 + 8)", fmt(tax.row9TotalDeduction), bold = true)
        TaxRow("10", "शेष (4-9)", fmt(tax.row10Balance), bold = true)
        TaxRow("11", "गृह सम्पति से आय", fmt(tax.row11HousePropertyIncome))
        TaxRow("12", "अन्य आय (बचत ब्याज/FD/RD/MIS/अन्य)", fmt(tax.row12OtherIncome))
        TaxRow("13", "योग (11+12)", fmt(tax.row13TotalOtherIncome), bold = true)
        TaxRow("14", "कर योग्य आय (10 + 13)", fmt(tax.row14TaxableIncome), bold = true, color = Color(0xFFC00000))
        TaxRow("15", "कुल आय को सम्पूर्ण करना (10 के गुणक में) धारा 288A", fmt(tax.row15RoundedIncome288A), bold = true, color = Color(0xFFC00000))
        TaxRow("16-17", "नई कर व्यवस्था की स्लैब (For Individuals & HUFs)", "दर / राशि", bold = true)
        TaxRow("18", "रूपये 4,00,000 तक (Nil)", fmt(tax.slab0To4L))
        TaxRow("19", "रूपये 4,00,001 से 8,00,000 तक (5%)", fmt(tax.slab4LTo8L))
        TaxRow("20", "रूपये 8,00,001 से 12,00,000 तक (10%)", fmt(tax.slab8LTo12L))
        TaxRow("21", "रूपये 12,00,001 से 16,00,000 तक (15%)", fmt(tax.slab12LTo16L))
        TaxRow("22", "रूपये 16,00,001 से 20,00,000 तक (20%)", fmt(tax.slab16LTo20L))
        TaxRow("23", "रूपये 20,00,001 से 24,00,000 तक (25%)", fmt(tax.slab20LTo24L))
        TaxRow("24", "रूपये 24,00,001 से अधिक (30%)", fmt(tax.slabAbove24L))
        TaxRow("25", "योग आयकर", fmt(tax.row25TotalIncomeTax), bold = true, color = Color(0xFFC00000))
        TaxRow("26", "छूट धारा 87(A) / Marginal Relief U/S 115BAC(1A)", fmt(tax.row26Rebate87AOrMarginalRelief))
        TaxRow("27", "शेष आयकर (25-26)", fmt(tax.row27BalanceTax), bold = true, color = Color(0xFFC00000))
        TaxRow("28", "आयकर पर उपकर (शिक्षा उपकर 2% + उच्च शिक्षा 2%) कुल 4%", fmt(tax.row28Cess4Percent))
        TaxRow("29", "कुल आयकर (27 + 28)", fmt(tax.row29TotalTaxWithCess), bold = true, color = Color(0xFFC00000))
        TaxRow("30", "घटाइये :- धारा 89 के तहत राहत", fmt(tax.row30ReliefSec89))
        TaxRow("31", "कुल आयकर देयता (Total Income Tax Liability)", fmt(tax.row31TotalTaxLiability), bold = true, color = Color(0xFFC00000))
        TaxRow("32", "वेतन बिल से आयकर कटौती का विवरण", "", bold = true)
        TaxRow("33", "नवम्बर 2026 तक आयकर कटौती", fmt(tax.row33TdsUptoNov))
        TaxRow("34", "दिसम्बर 2026 में आयकर कटौती", fmt(tax.row34TdsDec))
        TaxRow("35", "जनवरी 2027 में आयकर कटौती", fmt(tax.row35TdsJan))
        TaxRow("36", "फरवरी 2027 में आयकर कटौती", fmt(tax.row36TdsFeb))
        TaxRow("37", "अन्य बिलों से आयकर कटौती (बोनस, एरियर, सरेण्डर आदि)", fmt(tax.row37TdsOtherBills))
        TaxRow("38", "वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर आदि)", fmt(tax.row38TdsOtherThanSalary))
        TaxRow("39", "कुल आयकर जमा (Total of 33 to 38)", fmt(tax.row39TotalTaxDeposited), bold = true, color = Color(0xFF0070C0))
        TaxRow("Pay", tax.payableLabel, fmt(tax.payableOrRefundable), bold = true, color = Color(0xFFC00000))

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TaxRow(
    sn: String,
    label: String,
    value: String,
    bold: Boolean = false,
    color: Color = Color(0xFF002060)
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, Color.Gray)
            .background(if (bold) Color(0xFFF6F8FC) else Color.White)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(
            text = sn,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.End
        )
    }
}
