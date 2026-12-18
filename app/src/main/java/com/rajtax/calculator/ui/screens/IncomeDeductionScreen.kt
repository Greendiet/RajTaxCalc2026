package com.rajtax.calculator.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val actualHraReceived = remember(rows) { rows.sumOf { it.hra }.coerceAtLeast(0L) }
    val ga55a80c = remember(rows) {
        rows.sumOf { it.gpf + it.si + it.lic + it.groupInsurance }.coerceAtLeast(0L)
    }
    val extra80cDetailedSum = remember(inputs) {
        inputs.oldNsc80C + inputs.oldPpf80C + inputs.oldNss80C + inputs.oldUlip80C +
            inputs.oldHbaPrincipal80C + inputs.oldExtraLic80C + inputs.oldEcpf80Ccd1 +
            inputs.oldPension80Ccc + inputs.oldNscInterest80C + inputs.oldTuitionFee80C +
            inputs.oldElss80C + inputs.oldDeferredAnnuity80C + inputs.oldPli80C +
            inputs.oldMutualFund80C + inputs.oldSukanya80C + inputs.oldFd5Yr80C + inputs.oldExtra80C
    }
    val autoHraExempt = remember(rows, inputs.oldAnnualRentPaid, inputs.oldIsMetroCity, inputs.oldSec10_13aHraExempt) {
        TaxCalculationEngine.calculateHraExemption10_13A(rows, inputs)
    }
    val total80cEligible = remember(ga55a80c, extra80cDetailedSum) {
        minOf(150_000L, ga55a80c + extra80cDetailedSum.coerceAtLeast(0L))
    }

    var expandDetailed80C by rememberSaveable { mutableStateOf(false) }
    var expandChapter6A by rememberSaveable { mutableStateOf(false) }
    var expandOldSalaryHouse by rememberSaveable { mutableStateOf(false) }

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
                        Icon(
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

        // 1. Old Regime Core: Age, HRA 10(13A), 80C, 80CCD(1B), 80D, 24(b)
        SectionCard(
            title = "पुरानी कर व्यवस्था (Old Regime • मुख्य छूट व 80C)",
            icon = Icons.Default.HealthAndSafety
        ) {
            DropdownSelector(
                label = "आयु वर्ग (Old Regime Slab & 80TTB के लिए)",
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
                        text = "GA55A से स्वतः प्राप्त 80C (SI + LIC + GPF + G.Ins.): ₹${fmt(ga55a80c)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF0F2D6B)
                    )
                    Text(
                        text = "कुल मान्य 80C (धारा 80CCE): ₹${fmt(total80cEligible)} / ₹1,50,000 (शेष: ₹${fmt((150_000L - total80cEligible).coerceAtLeast(0L))})",
                        fontSize = 11.sp,
                        color = Color(0xFF1D4ED8)
                    )
                }
            }

            NumberInputField(
                label = "अतिरिक्त / अन्य 80C (एकमुश्त या नीचे अलग-अलग मदें खोलें)",
                value = inputs.oldExtra80C,
                onValueChange = { onUpdate(inputs.copy(oldExtra80C = it)) }
            )

            ExpandableHeaderBar(
                title = "80C की विस्तृत मदें (PPF, NSC, ELSS, Tuition, PLI, HBA, SSY आदि)",
                badgeText = if (extra80cDetailedSum > 0L) "₹${fmt(extra80cDetailedSum)}" else "खोलें",
                expanded = expandDetailed80C,
                onToggle = { expandDetailed80C = !expandDetailed80C }
            )

            AnimatedVisibility(visible = expandDetailed80C) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    NumberInputField("(iii) राष्ट्रीय बचत पत्र (NSC)", inputs.oldNsc80C, { onUpdate(inputs.copy(oldNsc80C = it)) })
                    NumberInputField("(iv) लोक भविष्य निधि (PPF)", inputs.oldPpf80C, { onUpdate(inputs.copy(oldPpf80C = it)) })
                    NumberInputField("(v) राष्ट्रीय बचत स्कीम (NSS)", inputs.oldNss80C, { onUpdate(inputs.copy(oldNss80C = it)) })
                    NumberInputField("(viii) ULIP / वार्षिक प्लान", inputs.oldUlip80C, { onUpdate(inputs.copy(oldUlip80C = it)) })
                    NumberInputField("(ix) गृह ऋण मूल किस्त (HBA Principal)", inputs.oldHbaPrincipal80C, { onUpdate(inputs.copy(oldHbaPrincipal80C = it)) })
                    NumberInputField("(x) जीवन बीमा (Extra LIC — वेतन के अतिरिक्त)", inputs.oldExtraLic80C, { onUpdate(inputs.copy(oldExtraLic80C = it)) })
                    NumberInputField("(xi) पेंशन योजना योगदान ECPF u/s 80CCD(1)", inputs.oldEcpf80Ccd1, { onUpdate(inputs.copy(oldEcpf80Ccd1 = it)) })
                    NumberInputField("(xii) पेंशन प्लान योगदान u/s 80CCC", inputs.oldPension80Ccc, { onUpdate(inputs.copy(oldPension80Ccc = it)) })
                    NumberInputField("(xiii) NSC पर अदत ब्याज", inputs.oldNscInterest80C, { onUpdate(inputs.copy(oldNscInterest80C = it)) })
                    NumberInputField("(xiv) ट्यूशन फीस (Tuition Fee)", inputs.oldTuitionFee80C, { onUpdate(inputs.copy(oldTuitionFee80C = it)) })
                    NumberInputField("(xv) इक्विटी लिंक सेविंग स्कीम (ELSS)", inputs.oldElss80C, { onUpdate(inputs.copy(oldElss80C = it)) })
                    NumberInputField("(xvi) स्थगत वार्षिकी (Deferred Annuity)", inputs.oldDeferredAnnuity80C, { onUpdate(inputs.copy(oldDeferredAnnuity80C = it)) })
                    NumberInputField("(xvii) पी.एल.आई. (PLI)", inputs.oldPli80C, { onUpdate(inputs.copy(oldPli80C = it)) })
                    NumberInputField("(xviii) म्यूच्यूअल फण्ड व अन्य 80C राशि", inputs.oldMutualFund80C, { onUpdate(inputs.copy(oldMutualFund80C = it)) })
                    NumberInputField("(xix) सुकन्या समृद्धि योजना (SSY)", inputs.oldSukanya80C, { onUpdate(inputs.copy(oldSukanya80C = it)) })
                    NumberInputField("(xx) 5 वर्ष फिक्स डिपोजिट (Tax Saver FD)", inputs.oldFd5Yr80C, { onUpdate(inputs.copy(oldFd5Yr80C = it)) })
                }
            }

            NumberInputField(
                label = "धारा 80CCD(1B) स्वैच्छिक NPS (अधिकतम ₹50,000)",
                value = inputs.oldSec80CCD1B,
                onValueChange = { onUpdate(inputs.copy(oldSec80CCD1B = it)) }
            )

            NumberInputField(
                label = "धारा 80D चिकित्सा बीमा प्रीमियम (स्वयं + माता-पिता)",
                value = inputs.oldSec80D,
                onValueChange = { onUpdate(inputs.copy(oldSec80D = it)) }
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

            if ((inputs.oldAnnualRentPaid > 0L || inputs.oldSec10_13aHraExempt > 0L) && actualHraReceived == 0L) {
                Text(
                    text = "⚠️ GA55A में H.R.A. ₹0 है, इसलिए धारा 10(13A) छूट ₹0 रहेगी (प्राप्त HRA से अधिक छूट मान्य नहीं)।",
                    fontSize = 11.sp,
                    color = Color(0xFFB45309),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else if (autoHraExempt > 0L) {
                Text(
                    text = "स्वतः गणना की गई HRA छूट u/s 10(13A): ₹${fmt(autoHraExempt)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF047857),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            NumberInputField(
                label = "या सीधी HRA छूट u/s 10(13A) (0 = स्वतः किराये से लें)",
                value = inputs.oldSec10_13aHraExempt,
                onValueChange = { onUpdate(inputs.copy(oldSec10_13aHraExempt = it)) }
            )

            ExpandableHeaderBar(
                title = "अन्य Chapter VI-A (80DD, 80DDB, 80E, 80G, 80U, 80TTA/TTB, 80GGA, 80EEA/B)",
                badgeText = "विस्तृत",
                expanded = expandChapter6A,
                onToggle = { expandChapter6A = !expandChapter6A }
            )

            AnimatedVisibility(visible = expandChapter6A) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    NumberInputField("12(2) धारा 80DD विकलांग आश्रित उपचार (₹75k / ₹1.25L)", inputs.oldSec80DD, { onUpdate(inputs.copy(oldSec80DD = it)) })
                    NumberInputField("12(3) धारा 80DDB विशिष्ट रोग उपचार (₹40k / ₹1L)", inputs.oldSec80DDB, { onUpdate(inputs.copy(oldSec80DDB = it)) })
                    NumberInputField("12(4) धारा 80E उच्च शिक्षा ऋण ब्याज", inputs.oldSec80E, { onUpdate(inputs.copy(oldSec80E = it)) })
                    NumberInputField("12(5a) धारा 80G दान ('क' श्रेणी — 100% मान्य)", inputs.oldSec80GCat100, { onUpdate(inputs.copy(oldSec80GCat100 = it)) })
                    NumberInputField("12(5b) धारा 80G दान ('ख' श्रेणी — 50% मान्य)", inputs.oldSec80GCat50, { onUpdate(inputs.copy(oldSec80GCat50 = it)) })
                    NumberInputField("12(6) धारा 80U स्वयं शारीरिक असमर्थता (₹75k / ₹1.25L)", inputs.oldSec80U, { onUpdate(inputs.copy(oldSec80U = it)) })
                    NumberInputField(
                        if (inputs.ageCategory == OldRegimeAgeCategory.UNDER_60)
                            "12(7) धारा 80TTA बचत खाता ब्याज छूट (अधिकतम ₹10,000)"
                        else "12(7) धारा 80TTB वरिष्ठ नागरिक ब्याज छूट (अधिकतम ₹50,000)",
                        inputs.oldSec80TtaTtb,
                        { onUpdate(inputs.copy(oldSec80TtaTtb = it)) }
                    )
                    NumberInputField("12(8) धारा 80GGA वैज्ञानिक/ग्रामीण विकास दान", inputs.oldSec80GGA, { onUpdate(inputs.copy(oldSec80GGA = it)) })
                    NumberInputField("12(9) धारा 80EEA होम लोन अतिरिक्त ब्याज व अन्य", inputs.oldSec80EEA, { onUpdate(inputs.copy(oldSec80EEA = it)) })
                    NumberInputField("12(10) धारा 80EEB इलेक्ट्रिक वाहन ऋण ब्याज", inputs.oldSec80EEB, { onUpdate(inputs.copy(oldSec80EEB = it)) })
                    NumberInputField("अन्य विविध Chapter VI-A (Old Misc)", inputs.oldOtherChapter6A, { onUpdate(inputs.copy(oldOtherChapter6A = it)) })
                }
            }
        }

        // 2. Old Regime Salary Sec 16 & House Property S.N. 7 (matching Excel COMPUTATION Rows 7-15)
        SectionCard(
            title = "Old Regime: धारा 16 कटौती व गृह सम्पति 7(अ)/(ब)",
            icon = Icons.Default.HomeWork
        ) {
            DropdownSelector(
                label = "5(iv) Old Regime स्टैण्डर्ड डिडक्शन धारा 16(ia) (अधिकतम ₹50,000)",
                selected = inputs.oldStdDeduction,
                options = listOf(0L, 50_000L),
                displayText = { "₹${fmt(it)}" },
                onSelected = { onUpdate(inputs.copy(oldStdDeduction = it)) }
            )

            NumberInputField(
                label = "गृह ऋण ब्याज धारा 24(b) (स्व-अधिकृत/किराया, अधिकतम ₹2,00,000)",
                value = inputs.oldHomeLoanInterest24b,
                onValueChange = { onUpdate(inputs.copy(oldHomeLoanInterest24b = it)) }
            )

            ExpandableHeaderBar(
                title = "धारा 16(ii)/(iii), किराया आय 7(अ), गृह कर, बैंक/FD/Bonds ब्याज",
                badgeText = "अतिरिक्त",
                expanded = expandOldSalaryHouse,
                onToggle = { expandOldSalaryHouse = !expandOldSalaryHouse }
            )

            AnimatedVisibility(visible = expandOldSalaryHouse) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    NumberInputField("5(i) मनोरंजन भत्ता धारा 16(ii) (अधिकतम ₹5,000)", inputs.oldEntertainmentAllow16ii, { onUpdate(inputs.copy(oldEntertainmentAllow16ii = it)) })
                    NumberInputField("5(ii) व्यवसाय कर धारा 16(iii) (अधिकतम ₹2,500)", inputs.oldProfessionalTax16iii, { onUpdate(inputs.copy(oldProfessionalTax16iii = it)) })
                    NumberInputField("7(अ) गृह सम्पति से प्राप्त किराया (30% स्वतः घटेगा)", inputs.oldReceivedHouseRent, { onUpdate(inputs.copy(oldReceivedHouseRent = it)) })
                    NumberInputField("7(ब) गृह कर (Municipal House Tax)", inputs.oldMunicipalHouseTax, { onUpdate(inputs.copy(oldMunicipalHouseTax = it)) })
                    NumberInputField("8. बचत खाते पर ब्याज (Saving Bank Interest)", inputs.oldSavingBankInterest, { onUpdate(inputs.copy(oldSavingBankInterest = it)) })
                    NumberInputField("9(a) एफडी व अन्य जमा पर ब्याज (FD Interest)", inputs.oldFdOtherInterest, { onUpdate(inputs.copy(oldFdOtherInterest = it)) })
                    NumberInputField("9(b) Bonds से प्राप्त ब्याज", inputs.oldBondsInterest, { onUpdate(inputs.copy(oldBondsInterest = it)) })
                }
            }
        }

        // 3. New & Common Deductions
        SectionCard(
            title = "नई व्यवस्था व सामान्य कटौतियाँ (New Regime Untouched)",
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

        // 4. Other Income, Sec 89 & Advance Tax
        SectionCard(
            title = "अन्य आय, राहत व अग्रिम कर (Other Income & Tax)",
            icon = Icons.Default.AccountBalanceWallet
        ) {
            NumberInputField(
                label = "6. अन्य गृह सम्पति से शुद्ध आय (यदि Old किराया ऊपर न भरा हो)",
                value = inputs.housePropertyIncome,
                onValueChange = { onUpdate(inputs.copy(housePropertyIncome = it)) },
                allowNegative = true
            )

            NumberInputField(
                label = "7. अन्य स्रोत से आय (FD/बचत/ब्याज — New & Old दोनों में)",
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

@Composable
private fun ExpandableHeaderBar(
    title: String,
    badgeText: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggle() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1E3A8A),
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            Text(
                text = badgeText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF047857),
                modifier = Modifier.padding(end = 4.dp)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = Color(0xFF1E3A8A)
            )
        }
    }
}
