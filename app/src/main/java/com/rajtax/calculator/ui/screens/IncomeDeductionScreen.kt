package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.OldRegimeAgeCategory
import com.rajtax.calculator.model.SelectedTaxRegime
import com.rajtax.calculator.model.TaxComparisonSummary

@Composable
fun IncomeDeductionScreen(
    inputs: IncomeDeductionInputs,
    rows: List<Ga55aRow> = emptyList(),
    comparison: TaxComparisonSummary? = null,
    config: BudgetConfig = BudgetConfig.default(),
    onUpdate: (IncomeDeductionInputs) -> Unit
) {
    val fmt = IndianFormat::format
    val ga55a80c = remember(rows) {
        rows.sumOf { it.gpf + it.si + it.lic + it.groupInsurance }.coerceAtLeast(0L)
    }
    val autoHraExempt = remember(rows, inputs.oldAnnualRentPaid, inputs.oldIsMetroCity, inputs.oldSec10_13aHraExempt) {
        TaxCalculationEngine.calculateHraExemption10_13A(rows, inputs)
    }
    val total80cEligible = remember(ga55a80c, inputs.oldExtra80C) {
        minOf(150_000L, ga55a80c + inputs.oldExtra80C.coerceAtLeast(0L))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (comparison != null) {
            val isNewBetter = comparison.recommendedRegime == SelectedTaxRegime.NEW
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = Color(0xFF047857)
                        )
                        Text(
                            text = " लाइव तुलना: New Tax ₹${fmt(comparison.newLiability)}  vs  Old Tax ₹${fmt(comparison.oldLiability)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF065F46)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (comparison.savingsAmount == 0L) {
                            "दोनों कर व्यवस्थाओं में कुल देय टैक्स बराबर है।"
                        } else if (isNewBetter) {
                            "✅ Best Choice: New Regime (₹${fmt(comparison.savingsAmount)} की बचत)"
                        } else {
                            "✅ Best Choice: Old Regime (₹${fmt(comparison.savingsAmount)} की बचत)"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF047857)
                    )
                }
            }
        }

        SectionCard(
            title = "पुरानी कर व्यवस्था छूट (Old Regime: 80C / HRA / 80D / 24b)",
            icon = Icons.Default.HealthAndSafety
        ) {
            DropdownSelector(
                label = "आयु वर्ग (Old Regime Slab के लिए)",
                selected = inputs.ageCategory,
                options = OldRegimeAgeCategory.entries,
                displayText = { it.labelHi },
                onSelected = { onUpdate(inputs.copy(ageCategory = it)) }
            )

            Surface(
                color = Color(0xFFEFF6FF),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "GA55A से स्वतः प्राप्त 80C (GPF + SI + LIC + GIS): ₹${fmt(ga55a80c)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF0F2D6B)
                    )
                    Text(
                        text = "कुल मान्य 80C: ₹${fmt(total80cEligible)} / ₹1,50,000 (शेष सीमा: ₹${fmt((150_000L - total80cEligible).coerceAtLeast(0L))})",
                        fontSize = 11.sp,
                        color = Color(0xFF1D4ED8)
                    )
                }
            }

            NumberInputField(
                label = "अतिरिक्त धारा 80C (PPF, NSC, ELSS, बच्चों की फीस, होम लोन मूलधन)",
                value = inputs.oldExtra80C,
                onValueChange = { onUpdate(inputs.copy(oldExtra80C = it)) }
            )

            NumberInputField(
                label = "धारा 80CCD(1B) स्वैच्छिक NPS (अधिकतम ₹50,000)",
                value = inputs.oldSec80CCD1B,
                onValueChange = { onUpdate(inputs.copy(oldSec80CCD1B = it)) }
            )

            NumberInputField(
                label = "धारा 80D स्वास्थ्य / मेडिकल बीमा (स्वयं + माता-पिता)",
                value = inputs.oldSec80D,
                onValueChange = { onUpdate(inputs.copy(oldSec80D = it)) }
            )

            NumberInputField(
                label = "धारा 24(b) होम लोन ब्याज (स्व-अधिकृत अधिकतम ₹2,00,000)",
                value = inputs.oldHomeLoanInterest24b,
                onValueChange = { onUpdate(inputs.copy(oldHomeLoanInterest24b = it)) }
            )

            NumberInputField(
                label = "HRA छूट धारा 10(13A) हेतु वार्षिक किराया (Annual Rent Paid)",
                value = inputs.oldAnnualRentPaid,
                onValueChange = { onUpdate(inputs.copy(oldAnnualRentPaid = it)) }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Text(
                    text = "मेट्रो सिटी (50% सीमा) — अन्यथा 40% (राजस्थान सामान्य)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Switch(
                    checked = inputs.oldIsMetroCity,
                    onCheckedChange = { onUpdate(inputs.copy(oldIsMetroCity = it)) }
                )
            }

            if (autoHraExempt > 0L) {
                Text(
                    text = "स्वतः गणना की गई HRA छूट u/s 10(13A): ₹${fmt(autoHraExempt)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF047857),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            NumberInputField(
                label = "या सीधी HRA छूट u/s 10(13A) दर्ज करें (0 = स्वतः किराये से लें)",
                value = inputs.oldSec10_13aHraExempt,
                onValueChange = { onUpdate(inputs.copy(oldSec10_13aHraExempt = it)) }
            )

            NumberInputField(
                label = "अन्य Chapter VI-A (80E शिक्षा ऋण, 80G, 80TTA/80TTB, 80DD/80U)",
                value = inputs.oldOtherChapter6A,
                onValueChange = { onUpdate(inputs.copy(oldOtherChapter6A = it)) }
            )

            DropdownSelector(
                label = "Old Regime स्टैण्डर्ड डिडक्शन धारा 16(ia) (अधिकतम ₹50,000)",
                selected = inputs.oldStdDeduction,
                options = listOf(0L, 50_000L),
                displayText = { "₹${fmt(it)}" },
                onSelected = { onUpdate(inputs.copy(oldStdDeduction = it)) }
            )
        }

        SectionCard(
            title = "नई व्यवस्था व सामान्य कटौतियाँ (New & Common)",
            icon = Icons.Default.Savings
        ) {
            DropdownSelector(
                label = "1. New Regime स्टैण्डर्ड डिडक्शन धारा 16 (ia)",
                selected = inputs.standardDeduction,
                options = config.stdDeductionOptions,
                displayText = { "₹${fmt(it)}" },
                onSelected = { onUpdate(inputs.copy(standardDeduction = it)) }
            )

            NumberInputField(
                label = "2. धारा 10(14) करमुक्त भत्ते (वाहन भत्ता अधिकतम ₹${fmt(config.sec10_14TransportMax)})",
                value = inputs.exemptAllowancesSec10_14,
                onValueChange = { onUpdate(inputs.copy(exemptAllowancesSec10_14 = it)) }
            )

            NumberInputField(
                label = "3. धारा 80CCD(2) एनपीएस नियोक्ता अंशदान (upto ${config.npsMaxPercent}% — दोनों व्यवस्थाओं में मान्य)",
                value = inputs.npsEmployerSec80CCD2,
                onValueChange = { onUpdate(inputs.copy(npsEmployerSec80CCD2 = it)) }
            )

            NumberInputField(
                label = "4. पारिवारिक पेंशन मानक कटौती धारा 57 (New: ₹${fmt(config.familyPensionMaxLimit)}, Old: ₹15,000)",
                value = inputs.familyPensionSec57,
                onValueChange = { onUpdate(inputs.copy(familyPensionSec57 = it)) }
            )

            NumberInputField(
                label = "5. नई कर व्यवस्था के तहत कोई अन्य छूट / कटौती",
                value = inputs.otherNewRegimeDeduction,
                onValueChange = { onUpdate(inputs.copy(otherNewRegimeDeduction = it)) }
            )
        }

        SectionCard(
            title = "अन्य आय, राहत व अग्रिम कर (Other Income & Tax)",
            icon = Icons.Default.AccountBalanceWallet
        ) {
            NumberInputField(
                label = "6. गृह सम्पति से आय (किराया आदि)",
                value = inputs.housePropertyIncome,
                onValueChange = { onUpdate(inputs.copy(housePropertyIncome = it)) },
                allowNegative = true
            )

            NumberInputField(
                label = "7. अन्य आय (बचत ब्याज / FD / RD / MIS / अन्य)",
                value = inputs.otherIncome,
                onValueChange = { onUpdate(inputs.copy(otherIncome = it)) }
            )

            NumberInputField(
                label = "8. धारा 89 के अन्तर्गत राहत (Relief u/s 89)",
                value = inputs.reliefSec89,
                onValueChange = { onUpdate(inputs.copy(reliefSec89 = it)) }
            )

            NumberInputField(
                label = "9. वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर, TDS आदि)",
                value = inputs.advanceTaxOtherTds,
                onValueChange = { onUpdate(inputs.copy(advanceTaxOtherTds = it)) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
