package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.OldRegimeComputationResult
import com.rajtax.calculator.model.SelectedTaxRegime
import com.rajtax.calculator.model.TaxComparisonSummary
import com.rajtax.calculator.model.TaxComputationResult
import kotlin.math.abs

@Composable
fun TaxPreviewScreen(
    bundle: EmployeeProfileBundle,
    tax: TaxComputationResult,
    comparison: TaxComparisonSummary? = null,
    config: BudgetConfig = BudgetConfig.default(),
    onSelectRegime: (SelectedTaxRegime) -> Unit = {},
    onOpenCombinedPdf: () -> Unit,
    onSaveCombinedPdf: () -> Unit,
    onShareCombinedPdf: () -> Unit,
    onPrintGa55a: () -> Unit,
    onPrintTaxSheet: () -> Unit
) {
    val fmt = IndianFormat::format
    val slabDescs = config.slabDescriptions(fmt)

    val effectiveComparison = comparison ?: TaxCalculationEngine.calculateComparison(
        bundle.rows,
        bundle.deductions,
        config
    )
    val selectedRegime = effectiveComparison.selectedRegime
    val oldTax = effectiveComparison.oldRegime
    val activePayable = if (selectedRegime == SelectedTaxRegime.NEW) {
        tax.payableOrRefundable
    } else {
        oldTax.payableOrRefundable
    }
    val activePayableLabel = if (selectedRegime == SelectedTaxRegime.NEW) {
        tax.payableLabel
    } else {
        oldTax.payableLabel
    }
    val activeLiability = if (selectedRegime == SelectedTaxRegime.NEW) {
        tax.row31TotalTaxLiability
    } else {
        oldTax.totalTaxLiability
    }
    val activeDeposited = if (selectedRegime == SelectedTaxRegime.NEW) {
        tax.row39TotalTaxDeposited
    } else {
        oldTax.totalTaxDeposited
    }
    val activeGross = if (selectedRegime == SelectedTaxRegime.NEW) {
        tax.row2GrossSalary
    } else {
        oldTax.grossSalary
    }

    val isPayable = activePayable > 0L
    val isRefundable = activePayable < 0L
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
        // Eye-Catching Tax-Saving Spotlight Banner
        val hasSavings = effectiveComparison.savingsAmount > 0L
        val bannerGradient = if (hasSavings) {
            listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0D9488))
        } else {
            listOf(Color(0xFF0B1E4B), Color(0xFF1E3A8A), Color(0xFF2563EB))
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 4.dp,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
        ) {
            val recTitle = if (effectiveComparison.recommendedRegime == SelectedTaxRegime.NEW) {
                "New Tax Regime"
            } else {
                "Old Tax Regime"
            }
            val recSub = if (effectiveComparison.recommendedRegime == SelectedTaxRegime.NEW) {
                "Sec 115BAC"
            } else {
                "80C / HRA / 80D"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(bannerGradient))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Surface(
                    color = if (hasSavings) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasSavings) Icons.Default.Star else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (hasSavings) "कर बचत सुझाव • Best Choice" else "कर तुलना परिणाम",
                        color = if (hasSavings) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasSavings) {
                            "$recTitle ($recSub) आपके लिए सबसे बेहतर है"
                        } else {
                            "दोनों कर व्यवस्थाओं में समान टैक्स (₹${fmt(effectiveComparison.newLiability)}) देय है"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    )
                }
                if (hasSavings) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "आपकी बचत",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = "₹${fmt(effectiveComparison.savingsAmount)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF064E3B),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Side-by-Side Selectable Comparison Cards (New Regime vs Old Regime)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RegimeCompareCard(
                title = "New Regime",
                subtitle = "Sec 115BAC",
                isSelected = selectedRegime == SelectedTaxRegime.NEW,
                isBestChoice = effectiveComparison.recommendedRegime == SelectedTaxRegime.NEW && effectiveComparison.savingsAmount > 0L,
                totalIncome = "₹${fmt(tax.row2GrossSalary)}",
                taxableIncome = "₹${fmt(tax.row15RoundedIncome288A)}",
                netTax = "₹${fmt(tax.row31TotalTaxLiability)}",
                onClick = { onSelectRegime(SelectedTaxRegime.NEW) },
                modifier = Modifier.weight(1f)
            )
            RegimeCompareCard(
                title = "Old Regime",
                subtitle = "80C / HRA / 80D",
                isSelected = selectedRegime == SelectedTaxRegime.OLD,
                isBestChoice = effectiveComparison.recommendedRegime == SelectedTaxRegime.OLD && effectiveComparison.savingsAmount > 0L,
                totalIncome = "₹${fmt(oldTax.grossSalary)}",
                taxableIncome = "₹${fmt(oldTax.roundedTaxableIncome288A)}",
                netTax = "₹${fmt(oldTax.totalTaxLiability)}",
                onClick = { onSelectRegime(SelectedTaxRegime.OLD) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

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
                                text = activePayableLabel,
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
                                "₹ ${fmt(abs(activePayable))} (Refund)"
                            } else {
                                "₹ ${fmt(activePayable)}"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 27.sp
                        )
                        if (isPayable) {
                            val perMonth3 = (activePayable + 2L) / 3L
                            Text(
                                text = "सुझाव: शेष 3 माह (दिस–फर) में ~₹${fmt(perMonth3)}/माह TDS समायोजित कर सकते हैं",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        } else if (isRefundable) {
                            Text(
                                text = "अतिरिक्त ₹${fmt(abs(activePayable))} टैक्स पहले ही कट चुका है — ITR में रिफंड मिलेगा ✅",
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
                        SummaryMiniBox("Gross Salary", "₹${fmt(activeGross)}", Color(0xFF0F2D6B), Color(0xFFF4F7FD), Modifier.weight(1f))
                        SummaryMiniBox("Tax Liability", "₹${fmt(activeLiability)}", Color(0xFF1D4ED8), Color(0xFFEFF6FF), Modifier.weight(1f))
                        SummaryMiniBox("TDS Paid", "₹${fmt(activeDeposited)}", Color(0xFF047857), Color(0xFFECFDF5), Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val activeRegimeShort = if (selectedRegime == SelectedTaxRegime.NEW) "New Regime" else "Old Regime"
                    GradientActionButton(
                        text = "Open A4 PDF (GA55A + $activeRegimeShort)",
                        icon = Icons.Default.PictureAsPdf,
                        onClick = onOpenCombinedPdf,
                        height = 50.dp
                    )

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

        // Modern Ledger Card (shows exact New Regime Row 1..39 or complete Old Regime ledger)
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
                    text = if (selectedRegime == SelectedTaxRegime.NEW) {
                        "आयकर गणना प्रपत्र वित्तीय वर्ष : ${config.fyLabel} (New Tax Regime)"
                    } else {
                        "आयकर गणना प्रपत्र वित्तीय वर्ष : ${config.fyLabel} (Old Tax Regime)"
                    },
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7030A0),
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (selectedRegime == SelectedTaxRegime.NEW) {
                    NewRegimeLedgerRows(
                        bundle = bundle,
                        tax = tax,
                        config = config,
                        slabDescs = slabDescs,
                        statusRowColor = statusRowColor,
                        statusRowBg = statusRowBg,
                        fmt = fmt
                    )
                } else {
                    OldRegimeLedgerRows(
                        bundle = bundle,
                        oldTax = oldTax,
                        config = config,
                        statusRowColor = statusRowColor,
                        statusRowBg = statusRowBg,
                        fmt = fmt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Verified Old Tax Regime Slab & Rules Reference Card (Screenshot 3 inspired)
        OldRegimeSlabReferenceCard(
            ageCategory = oldTax.ageCategory,
            config = config
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun NewRegimeLedgerRows(
    bundle: EmployeeProfileBundle,
    tax: TaxComputationResult,
    config: BudgetConfig,
    slabDescs: List<Pair<String, String>>,
    statusRowColor: Color,
    statusRowBg: Color,
    fmt: (Long) -> String
) {
    TaxRow("1", "नाम कर्मचारी : ${bundle.master.employeeName} | पद : ${bundle.master.employeePost} (${bundle.master.payLevel})", "PAN: ${bundle.master.pan}")
    TaxRow("2", "आय : वित्तीय वर्ष ${config.fyLabel} में प्राप्त कुल वेतन", fmt(tax.row2GrossSalary))
    TaxRow("3", "घटायें- धारा 10(14) कर मुक्त भत्ते", fmt(tax.row3ExemptSec10_14))
    TaxRow("4", "शेष (2-3)", fmt(tax.row4Balance), bold = true)
    TaxRow("5", "स्टैंडर्ड डिडक्शन ${fmt(config.stdDeductionDefault)} (अधिकतम) धारा 16(ia)", fmt(tax.row5StdDeduction))
    TaxRow("6", "एनपीएस में नियोक्ता अंशदान धारा 80CCD(2) अधिकतम ${config.npsMaxPercent}%", fmt(tax.row6NpsEmployer))
    TaxRow("7", "पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम ${fmt(config.familyPensionMaxLimit)})", fmt(tax.row7FamilyPensionDed))
    TaxRow("8", "नई कर व्यवस्था के तहत कोई अन्य कटौती", fmt(tax.row8OtherDeduction))
    TaxRow("9", "कुल कटौती (5 + 6 + 7 + 8)", fmt(tax.row9TotalDeduction), bold = true)
    TaxRow("10", "शेष (4-9)", fmt(tax.row10Balance), bold = true)
    TaxRow("11", "गृह संपत्ति से आय", fmt(tax.row11HousePropertyIncome))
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

@Composable
private fun OldRegimeLedgerRows(
    bundle: EmployeeProfileBundle,
    oldTax: OldRegimeComputationResult,
    config: BudgetConfig,
    statusRowColor: Color,
    statusRowBg: Color,
    fmt: (Long) -> String
) {
    val exL = fmt(oldTax.basicExemptionLimit)
    val ayStart = config.endYear
    val ayEnd = ayStart + 1
    TaxRow("AY", "कर निर्धारण वर्ष : $ayStart-$ayEnd (${oldTax.ageCategory.labelHi})", "Old Tax Regime", bold = true)
    TaxRow("1", "नाम कर्मचारी : ${bundle.master.employeeName} | पद : ${bundle.master.employeePost} (${bundle.master.payLevel})", "PAN: ${bundle.master.pan}")
    TaxRow("2", "आय : वर्ष ${config.fyLabel} में प्राप्त कुल आय (कर योग्य मूल्यों सहित)", fmt(oldTax.grossSalary))
    TaxRow("3", "गृह किराया धारा 10(13-A) (₹${fmt(oldTax.hraExemptionSec10_13A)}) व धारा 10(14) (₹${fmt(oldTax.otherExemptSec10_14)}) कर मुक्त भत्ते", fmt(oldTax.totalExemptionsSec10))
    TaxRow("4", "शेष (2 - 3)", fmt(oldTax.balanceSalaryAfterSec10), bold = true)
    TaxRow("5(i)", "मनोरंजन भत्ता धारा 16(ii) के अंतर्गत (अधिकतम 5,000)", fmt(oldTax.entertainmentAllow16ii))
    TaxRow("5(ii)", "व्यवसाय कर धारा 16(iii) के अंतर्गत (अधिकतम 2,500)", fmt(oldTax.professionalTax16iii))
    TaxRow("5(iii)", "पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम 15,000)", fmt(oldTax.familyPensionDedOld))
    TaxRow("5(iv)", "स्टैंडर्ड डिडक्शन (Standard Deduction) 50,000 (अधिकतम)", fmt(oldTax.stdDeductionSec16))
    TaxRow("6", "शेष (4 - 5) [कुल धारा 16/57 कटौती ₹${fmt(oldTax.totalSec16And57Deductions)}]", fmt(oldTax.netSalaryIncome), bold = true)
    TaxRow("7(अ)", "गृह संपत्ति से आय : प्राप्त किराया (अन्य: ₹${fmt(bundle.deductions.housePropertyIncome)})", fmt(oldTax.receivedHouseRent))
    TaxRow("7(ब)", "घटाइये: 30% (₹${fmt(oldTax.rentThirtyPercentDed)}) + ऋण ब्याज 24(b) (₹${fmt(oldTax.homeLoan24bClaimed)}) + गृह कर (₹${fmt(oldTax.municipalHouseTax)})", fmt(oldTax.totalHousePropDeduction))
    TaxRow("7", "शेष -/+ (7(अ) व 7(ब) का, अधिकतम हानि छूट ₹2,00,000)", fmt(oldTax.housePropertyNetIncome), bold = true)
    TaxRow("8", "बचत खाता ब्याज ₹${fmt(oldTax.savingBankInterest)} + अन्य स्रोत ₹${fmt(oldTax.otherIncome)} | कुल शेष (6+7)", fmt(oldTax.netSalaryIncome + oldTax.housePropertyNetIncome))
    TaxRow("9", "FD ब्याज ₹${fmt(oldTax.fdOtherInterest)} + Bonds ब्याज ₹${fmt(oldTax.bondsInterest)} | योग (8+9)", fmt(oldTax.totalOtherIncomeSection9))
    TaxRow("10", "सकल आय (Gross Total Income = 6 + 7 + 8 + 9)", fmt(oldTax.grossTotalIncome), bold = true)

    TaxRow("11A", "घटाए कटौतियाँ : धारा 80C / 80CCC / 80CCD(1) (अधिकतम 1,50,000)", "योग ₹${fmt(oldTax.total80cGrossRaw)}", bold = true)
    TaxRow("(i)-(ii)", "राज्य बीमा (SI): ₹${fmt(oldTax.ga55aSi)}  |  वेतन L.I.C.: ₹${fmt(oldTax.ga55aLic)}", fmt(oldTax.ga55aSi + oldTax.ga55aLic))
    TaxRow("(vi)-(vii)", "GPF/GPF-2004: ₹${fmt(oldTax.ga55aGpf)}  |  G.Ins.: ₹${fmt(oldTax.ga55aGis)}", fmt(oldTax.ga55aGpf + oldTax.ga55aGis))
    if (oldTax.extra80cManual > 0L) {
        TaxRow("(iii)-(xxi)", "अतिरिक्त 80C (PPF/NSC/HBA/ELSS/Tuition/SSY/Extra LIC/FD/अन्य)", fmt(oldTax.extra80cManual))
    }
    TaxRow("11(A)", "अधिकतम कटौती राशि 1.50 लाख तक (धारा 80CCE)", fmt(oldTax.sec80cEligible), bold = true)
    TaxRow("11(B1)", "धारा 80CCD(2) नियोक्ता द्वारा पेंशन अंशदान", fmt(oldTax.sec80ccd2EmployerNps))
    TaxRow("11(B2)", "धारा 80CCD(1B) नवीन पेंशन में अतिरिक्त अंशदान (अधिकतम 50,000)", fmt(oldTax.sec80ccd1bEligible))
    TaxRow("11", "योग 11(A+B)", fmt(oldTax.totalSection11AB), bold = true)

    TaxRow("12(1)", "धारा 80D चिकित्सा बीमा प्रीमियम", fmt(oldTax.sec80dEligible))
    TaxRow("12(2-4)", "80DD: ₹${fmt(oldTax.sec80ddEligible)} | 80DDB: ₹${fmt(oldTax.sec80ddbEligible)} | 80E: ₹${fmt(oldTax.sec80eEligible)}", fmt(oldTax.sec80ddEligible + oldTax.sec80ddbEligible + oldTax.sec80eEligible))
    TaxRow("12(5-7)", "80G: ₹${fmt(oldTax.sec80gEligible)} | 80U: ₹${fmt(oldTax.sec80uEligible)} | 80TTA/B: ₹${fmt(oldTax.sec80ttaTtbEligible)}", fmt(oldTax.sec80gEligible + oldTax.sec80uEligible + oldTax.sec80ttaTtbEligible))
    TaxRow("12(8-10)", "80GGA: ₹${fmt(oldTax.sec80ggaEligible)} | 80EEA/Oth: ₹${fmt(oldTax.sec80eeaOtherEligible)} | 80EEB: ₹${fmt(oldTax.sec80eebEligible)}", fmt(oldTax.sec80ggaEligible + oldTax.sec80eeaOtherEligible + oldTax.sec80eebEligible))
    TaxRow("12", "कुल योग 12 (1 से 10 तक)", fmt(oldTax.totalSection12Chapter6A), bold = true)
    TaxRow("13", "कुल कटौती (11 + 12)", fmt(oldTax.totalChapter6ADeductions), bold = true)
    TaxRow("14", "कर योग्य आय (10 - 13)", fmt(oldTax.taxableIncomeRaw), bold = true, color = Color(0xFFC00000))
    TaxRow("15", "कुल आय की राशि को सम्पूर्ण करना (दस के गुणांक में) धारा 288A", fmt(oldTax.roundedTaxableIncome288A), bold = true, color = Color(0xFFC00000))

    TaxRow("16", "पुरानी आयकर स्लैब (Old Tax Slab — ${oldTax.ageCategory.labelHi})", "दर / राशि", bold = true)
    TaxRow("16a", "Up to Rs. $exL (0%)", "0")
    if (oldTax.basicExemptionLimit < 500_000L) {
        TaxRow("16b", "Rs. ${fmt(oldTax.basicExemptionLimit + 1L)} to 5,00,000 (5%)", fmt(oldTax.slab5PercentTax))
        TaxRow("16c", "Rs. 5,00,001 to 10,00,000 (20%)", fmt(oldTax.slab20PercentTax))
        TaxRow("16d", "Above Rs. 10,00,000 (30%)", fmt(oldTax.slab30PercentTax))
    } else {
        TaxRow("16b", "Rs. 5,00,001 to 10,00,000 (20%)", fmt(oldTax.slab20PercentTax))
        TaxRow("16c", "Above Rs. 10,00,000 (30%)", fmt(oldTax.slab30PercentTax))
    }
    TaxRow("(1)", "योग आयकर", fmt(oldTax.totalSlabTax), bold = true, color = Color(0xFFC00000))
    TaxRow("(2)", "छूट धारा 87(A) (5 लाख तक कर योग्य आय पर अधिकतम 12,500/-)", fmt(oldTax.rebate87A))
    TaxRow("(3)", "शेष आयकर (1 - 2)", fmt(oldTax.balanceTax), bold = true, color = Color(0xFFC00000))
    TaxRow("(4)", "शिक्षा एवं चिकित्सा उपकर ${config.cessPercent}% (आयकर पर)", fmt(oldTax.cess4Percent))
    TaxRow("16", "कुल आयकर (3 + 4)", fmt(oldTax.totalTaxWithCess), bold = true, color = Color(0xFFC00000))
    TaxRow("17", "घटाइये :- राहत धारा 89 के तहत", fmt(oldTax.reliefSec89))
    TaxRow("18", "कुल शेष आयकर", fmt(oldTax.totalTaxLiability), bold = true, color = Color(0xFFC00000))
    TaxRow("19", "आयकर कटौती का विवरण: सितम्बर तक ₹${fmt(oldTax.tdsUptoSep)} | अक्टू–दिस ₹${fmt(oldTax.tdsOctToDec)} | जन ₹${fmt(oldTax.tdsJan)} | फर ₹${fmt(oldTax.tdsFeb)} | अन्य ₹${fmt(oldTax.tdsOtherBillsAndAdvance)}", fmt(oldTax.totalTaxDeposited), bold = true, color = Color(0xFF0070C0))
    TaxRow(
        sn = "Pay",
        label = "${oldTax.payableLabel} (Old Tax Regime)",
        value = fmt(oldTax.payableOrRefundable),
        bold = true,
        color = statusRowColor,
        bgOverride = statusRowBg
    )
}

@Composable
private fun RegimeCompareCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isBestChoice: Boolean,
    totalIncome: String,
    taxableIncome: String,
    netTax: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isSelected && isBestChoice -> Color(0xFF059669)
        isSelected -> Color(0xFF1E3A8A)
        isBestChoice -> Color(0xFF10B981)
        else -> Color(0xFFCBD5E1)
    }
    val topBarGradient = when {
        isSelected && isBestChoice -> listOf(Color(0xFF047857), Color(0xFF0D9488))
        isSelected -> listOf(Color(0xFF0B1E4B), Color(0xFF2563EB))
        isBestChoice -> listOf(Color(0xFF10B981), Color(0xFF14B8A6))
        else -> listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0))
    }
    val bg = when {
        isSelected && isBestChoice -> Color(0xFFF0FDF8)
        isSelected -> Color(0xFFF0F5FF)
        isBestChoice -> Color(0xFFF7FEFB)
        else -> Color.White
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isSelected) 2.dp else 1.2.dp, borderColor),
        shadowElevation = if (isSelected) 6.dp else if (isBestChoice) 3.dp else 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column {
            // Vivid top focus accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(Brush.horizontalGradient(topBarGradient))
            )
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected",
                            tint = if (isBestChoice) Color(0xFF059669) else Color(0xFF1E3A8A),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))
                Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.CenterStart) {
                    if (isBestChoice) {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(50),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF059669), Color(0xFF0D9488))
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Best Choice",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))
                CompareMetricLine("Gross Salary", totalIncome, bold = false)
                CompareMetricLine("Taxable", taxableIncome, bold = false)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = if (isBestChoice) Color(0xFFDCFCE7) else Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (isBestChoice) Color(0xFF86EFAC) else Color(0xFFFECACA)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Net Tax",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBestChoice) Color(0xFF065F46) else Color(0xFF991B1B)
                        )
                        Text(
                            text = netTax,
                            fontSize = 11.8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isBestChoice) Color(0xFF047857) else Color(0xFFB91C1C),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = if (isSelected) "PDF के लिए चयनित" else "चुनने के लिए टैप करें",
                    fontSize = 9.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        if (isBestChoice) Color(0xFF047857) else Color(0xFF1D4ED8)
                    } else Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CompareMetricLine(
    label: String,
    value: String,
    bold: Boolean,
    valueColor: Color = Color(0xFF0F172A)
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) Color(0xFF0F172A) else Color(0xFF475569)
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun OldRegimeSlabReferenceCard(
    ageCategory: OldRegimeAgeCategory,
    config: BudgetConfig
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Old Tax Regime (पुरानी व्यवस्था • FY ${config.fyLabel})",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "स्टैंडर्ड डिडक्शन: ₹50,000 • 80C (GPF/SI/LIC/PPF): ₹1,50,000 तक",
                fontSize = 11.sp,
                color = Color(0xFF475569),
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF3EFE6))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("कर योग्य आय (${ageCategory.labelHi})", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF1E293B))
                        Text("कर की दर", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF1E293B))
                    }
                    when (ageCategory) {
                        OldRegimeAgeCategory.UNDER_60 -> {
                            SlabRefRow("₹0 – ₹2,50,000*", "Nil")
                            SlabRefRow("₹2,50,001 – ₹5,00,000", "5%")
                        }
                        OldRegimeAgeCategory.SENIOR_60_80 -> {
                            SlabRefRow("₹0 – ₹3,00,000*", "Nil")
                            SlabRefRow("₹3,00,001 – ₹5,00,000", "5%")
                        }
                        OldRegimeAgeCategory.SUPER_SENIOR_80_PLUS -> {
                            SlabRefRow("₹0 – ₹5,00,000*", "Nil")
                        }
                    }
                    SlabRefRow("₹5,00,001 – ₹10,00,000", "20%")
                    SlabRefRow("₹10,00,000 से अधिक", "30%")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "*वरिष्ठ नागरिक (60–79 वर्ष): ₹3L तक Nil • अति-वरिष्ठ (80+): ₹5L तक Nil। धारा 87A छूट ₹5,00,000 तक (अधिकतम ₹12,500)।\nअतिरिक्त छूट: HRA 10(13A), 80CCD(1B) ₹50,000, 80D मेडिकल बीमा, होम लोन ब्याज 24(b) ₹2,00,000 तक।",
                fontSize = 10.5.sp,
                lineHeight = 14.5.sp,
                color = Color(0xFF475569)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "सामान्य नियम: (1) कुल आयकर पर ${config.cessPercent}% स्वास्थ्य एवं शिक्षा उपकर (Cess) देय है। (2) धारा 288A: कर योग्य आय को निकटतम ₹10 के गुणक में पूर्णांकित किया जाता है। (3) वेतन चक्र: मार्च ${config.startYear} से फरवरी ${config.endYear} तक। (4) अंतिम पुष्टि हेतु आयकर विभाग (incometax.gov.in) के नियम ही मान्य होंगे।",
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color(0xFF334155),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun SlabRefRow(rangeText: String, rateText: String) {
    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(rangeText, fontSize = 11.5.sp, color = Color(0xFF0F172A))
        Text(rateText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
    }
}

@Composable
private fun SummaryMiniBox(
    label: String,
    value: String,
    color: Color,
    bgColor: Color = Color(0xFFF8FAFC),
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(text = label, fontSize = 10.sp, color = color.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
            Text(text = value, fontSize = 12.sp, color = color, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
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
