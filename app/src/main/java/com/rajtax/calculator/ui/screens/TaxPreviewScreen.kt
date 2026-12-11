package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.TaxComputationResult
import kotlin.math.abs

@Composable
fun TaxPreviewScreen(
    bundle: EmployeeProfileBundle,
    tax: TaxComputationResult,
    config: BudgetConfig = BudgetConfig.default(),
    onOpenCombinedPdf: () -> Unit,
    onSaveCombinedPdf: () -> Unit,
    onShareCombinedPdf: () -> Unit,
    onPrintGa55a: () -> Unit,
    onPrintTaxSheet: () -> Unit
) {
    val fmt = IndianFormat::format
    val slabDescs = config.slabDescriptions(fmt)
    val isPayable = tax.payableOrRefundable > 0L
    val isRefundable = tax.payableOrRefundable < 0L
    val heroGradient = when {
        isPayable -> listOf(Color(0xFF991B1B), Color(0xFFC00000))
        isRefundable -> listOf(Color(0xFF065F46), Color(0xFF059669))
        else -> listOf(Color(0xFF065F46), Color(0xFF0D9488))
    }
    val heroBorder = if (isPayable) Color(0xFFFECACA) else Color(0xFFA7F3D0)
    val statusBadgeText = when {
        isPayable -> "टैक्स देय (Payable)"
        isRefundable -> "रिफंड मिलेगा (Refundable)"
        else -> "पूर्ण जमा (Nil Due)"
    }
    val statusRowColor = if (isPayable) Color(0xFFB91C1C) else Color(0xFF047857)
    val statusRowBg = if (isPayable) Color(0xFFFEF2F2) else Color(0xFFECFDF5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        // Modern Tax Summary Hero Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, heroBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(colors = heroGradient))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tax.payableLabel,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = statusBadgeText,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isRefundable) {
                                "₹ ${fmt(abs(tax.payableOrRefundable))} (Refund)"
                            } else {
                                "₹ ${fmt(tax.payableOrRefundable)}"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 27.sp
                        )
                        if (isPayable) {
                            val perMonth3 = (tax.payableOrRefundable + 2L) / 3L
                            Text(
                                text = "सुझाव: शेष 3 माह (दिस–फर) में ~₹${fmt(perMonth3)}/माह TDS समायोजित कर सकते हैं",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        } else if (isRefundable) {
                            Text(
                                text = "अतिरिक्त ₹${fmt(abs(tax.payableOrRefundable))} टैक्स पहले ही कट चुका है — ITR में रिफंड मिलेगा ✅",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMiniBox("Gross Salary", "₹${fmt(tax.row2GrossSalary)}", Color(0xFF0F2D6B), Modifier.weight(1f))
                        SummaryMiniBox("Tax Liability", "₹${fmt(tax.row31TotalTaxLiability)}", Color(0xFF1D4ED8), Modifier.weight(1f))
                        SummaryMiniBox("TDS Paid", "₹${fmt(tax.row39TotalTaxDeposited)}", Color(0xFF047857), Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onOpenCombinedPdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text(" Open A4 PDF (GA55A + Tax)", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onSaveCombinedPdf,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(" Save PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        FilledTonalButton(
                            onClick = onShareCombinedPdf,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(" Share PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onPrintGa55a,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Print GA55A", fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = onPrintTaxSheet,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Print Tax Sheet", fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Modern Ledger Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    text = "Office of the ${bundle.master.officeName}",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC00000),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                )
                Text(
                    text = "आयकर गणना प्रपत्र वित्तीय वर्ष : ${config.fyLabel} (New Tax Regime)",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7030A0),
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                TaxRow("1", "नाम कर्मचारी : ${bundle.master.employeeName} | पद : ${bundle.master.employeePost} (${bundle.master.payLevel})", "PAN: ${bundle.master.pan}")
                TaxRow("2", "आय : वित्तीय वर्ष ${config.fyLabel} में प्राप्त कुल वेतन", fmt(tax.row2GrossSalary))
                TaxRow("3", "घटायें- धारा 10(14) कर मुक्त भत्ते", fmt(tax.row3ExemptSec10_14))
                TaxRow("4", "शेष (2-3)", fmt(tax.row4Balance), bold = true)
                TaxRow("5", "स्टैण्डर्ड डिडक्शन ${fmt(config.stdDeductionDefault)} (अधिकतम) धारा 16(ia)", fmt(tax.row5StdDeduction))
                TaxRow("6", "एनपीएस में नियोक्ता अंशदान धारा 80CCD(2) upto ${config.npsMaxPercent}%", fmt(tax.row6NpsEmployer))
                TaxRow("7", "पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम ${fmt(config.familyPensionMaxLimit)})", fmt(tax.row7FamilyPensionDed))
                TaxRow("8", "नई कर व्यवस्था के तहत कोई अन्य कटौती", fmt(tax.row8OtherDeduction))
                TaxRow("9", "कुल कटौती (5 + 6 + 7 + 8)", fmt(tax.row9TotalDeduction), bold = true)
                TaxRow("10", "शेष (4-9)", fmt(tax.row10Balance), bold = true)
                TaxRow("11", "गृह सम्पति से आय", fmt(tax.row11HousePropertyIncome))
                TaxRow("12", "अन्य आय (बचत ब्याज/FD/RD/MIS/अन्य)", fmt(tax.row12OtherIncome))
                TaxRow("13", "योग (11+12)", fmt(tax.row13TotalOtherIncome), bold = true)
                TaxRow("14", "कर योग्य आय (10 + 13)", fmt(tax.row14TaxableIncome), bold = true, color = Color(0xFFC00000))
                TaxRow("15", "कुल आय को सम्पूर्ण करना (10 के गुणक में) धारा 288A", fmt(tax.row15RoundedIncome288A), bold = true, color = Color(0xFFC00000))
                TaxRow("16-17", "नई कर व्यवस्था की स्लैब (For Individuals & HUFs)", "दर / राशि", bold = true)
                TaxRow("18", "${slabDescs[0].first} (${slabDescs[0].second})", fmt(tax.slab0To4L))
                TaxRow("19", "${slabDescs[1].first} (${slabDescs[1].second})", fmt(tax.slab4LTo8L))
                TaxRow("20", "${slabDescs[2].first} (${slabDescs[2].second})", fmt(tax.slab8LTo12L))
                TaxRow("21", "${slabDescs[3].first} (${slabDescs[3].second})", fmt(tax.slab12LTo16L))
                TaxRow("22", "${slabDescs[4].first} (${slabDescs[4].second})", fmt(tax.slab16LTo20L))
                TaxRow("23", "${slabDescs[5].first} (${slabDescs[5].second})", fmt(tax.slab20LTo24L))
                TaxRow("24", "${slabDescs[6].first} (${slabDescs[6].second})", fmt(tax.slabAbove24L))
                TaxRow("25", "योग आयकर", fmt(tax.row25TotalIncomeTax), bold = true, color = Color(0xFFC00000))
                TaxRow("26", "छूट धारा 87(A) / Marginal Relief U/S 115BAC(1A)", fmt(tax.row26Rebate87AOrMarginalRelief))
                TaxRow("27", "शेष आयकर (25-26)", fmt(tax.row27BalanceTax), bold = true, color = Color(0xFFC00000))
                TaxRow("28", "आयकर पर उपकर (शिक्षा उपकर 2% + उच्च शिक्षा 2%) कुल ${config.cessPercent}%", fmt(tax.row28Cess4Percent))
                TaxRow("29", "कुल आयकर (27 + 28)", fmt(tax.row29TotalTaxWithCess), bold = true, color = Color(0xFFC00000))
                TaxRow("30", "घटाइये :- धारा 89 के तहत राहत", fmt(tax.row30ReliefSec89))
                TaxRow("31", "कुल आयकर देयता (Total Income Tax Liability)", fmt(tax.row31TotalTaxLiability), bold = true, color = Color(0xFFC00000))
                TaxRow("32", "वेतन बिल से आयकर कटौती का विवरण", "", bold = true)
                TaxRow("33", "नवम्बर ${config.startYear} तक आयकर कटौती", fmt(tax.row33TdsUptoNov))
                TaxRow("34", "दिसम्बर ${config.startYear} में आयकर कटौती", fmt(tax.row34TdsDec))
                TaxRow("35", "जनवरी ${config.endYear} में आयकर कटौती", fmt(tax.row35TdsJan))
                TaxRow("36", "फरवरी ${config.endYear} में आयकर कटौती", fmt(tax.row36TdsFeb))
                TaxRow("37", "अन्य बिलों से आयकर कटौती (बोनस, एरियर, सरेण्डर आदि)", fmt(tax.row37TdsOtherBills))
                TaxRow("38", "वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर आदि)", fmt(tax.row38TdsOtherThanSalary))
                TaxRow("39", "कुल आयकर जमा (Total of 33 to 38)", fmt(tax.row39TotalTaxDeposited), bold = true, color = Color(0xFF0070C0))
                TaxRow(
                    sn = "Pay",
                    label = tax.payableLabel,
                    value = fmt(tax.payableOrRefundable),
                    bold = true,
                    color = statusRowColor,
                    bgOverride = statusRowBg
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryMiniBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
        ) {
            Text(text = label, fontSize = 10.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
            Text(text = value, fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TaxRow(
    sn: String,
    label: String,
    value: String,
    bold: Boolean = false,
    color: Color = Color(0xFF002060),
    bgOverride: Color? = null
) {
    Column {
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(bgOverride ?: if (bold) Color(0xFFF8FAFF) else Color.White)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Surface(
                color = Color(0xFFEFF6FF),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.width(34.dp)
            ) {
                Text(
                    text = sn,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E3A8A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                color = color,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            Text(
                text = value,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.End
            )
        }
    }
}
