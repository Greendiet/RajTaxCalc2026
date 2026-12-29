package com.rajtax.calculator.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun NewRegimeDeductionScreen(
    inputs: IncomeDeductionInputs,
    comparison: TaxComparisonSummary? = null,
    config: BudgetConfig = BudgetConfig.default(),
    onUpdate: (IncomeDeductionInputs) -> Unit
) {
    val fmt = IndianFormat::format

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        LiveComparisonBanner(
            comparison = comparison,
            tabRegime = SelectedTaxRegime.NEW,
            activeRegime = inputs.selectedRegime,
            onActivateThisRegime = { onUpdate(inputs.copy(selectedRegime = SelectedTaxRegime.NEW)) },
            fmt = fmt
        )

        SectionCard(
            title = "नई कर व्यवस्था कटौतियाँ (Sec 115BAC)",
            icon = Icons.Default.Savings
        ) {
            DropdownSelector(
                label = "1. स्टैंडर्ड डिडक्शन धारा 16 (ia)",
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
                label = "3. धारा 80CCD(2) एनपीएस नियोक्ता अंशदान (अधिकतम ${config.npsMaxPercent}%)",
                value = inputs.npsEmployerSec80CCD2,
                onValueChange = { onUpdate(inputs.copy(npsEmployerSec80CCD2 = it)) }
            )

            NumberInputField(
                label = "4. पारिवारिक पेंशन मानक कटौती धारा 57 (अधिकतम ₹${fmt(config.familyPensionMaxLimit)})",
                value = inputs.familyPensionSec57,
                onValueChange = { onUpdate(inputs.copy(familyPensionSec57 = it)) }
            )

            NumberInputField(
                label = "5. नई कर व्यवस्था के तहत कोई अन्य छूट / कटौती",
                value = inputs.otherNewRegimeDeduction,
                onValueChange = { onUpdate(inputs.copy(otherNewRegimeDeduction = it)) }
            )
        }

        CommonOtherIncomeAndTaxCard(
            inputs = inputs,
            includeHousePropertyNote = "6. गृह संपत्ति से शुद्ध आय (किराया / अन्य)",
            onUpdate = onUpdate
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun OldRegimeDeductionScreen(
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
    val extra80cSubItemsSum = remember(inputs) {
        inputs.oldNsc80C + inputs.oldNss80C + inputs.oldUlip80C +
            inputs.oldExtraLic80C + inputs.oldEcpf80Ccd1 + inputs.oldPension80Ccc +
            inputs.oldNscInterest80C + inputs.oldTuitionFee80C + inputs.oldElss80C +
            inputs.oldDeferredAnnuity80C + inputs.oldPli80C + inputs.oldMutualFund80C +
            inputs.oldSukanya80C + inputs.oldFd5Yr80C
    }
    val extra80cDetailedSum = remember(inputs, extra80cSubItemsSum) {
        inputs.oldPpf80C + inputs.oldHbaPrincipal80C + inputs.oldExtra80C + extra80cSubItemsSum
    }
    val otherChapter6aSubSum = remember(inputs) {
        inputs.oldSec80DD + inputs.oldSec80DDB + inputs.oldSec80E +
            inputs.oldSec80GCat100 + inputs.oldSec80GCat50 + inputs.oldSec80U +
            inputs.oldSec80TtaTtb + inputs.oldSec80GGA + inputs.oldSec80EEA +
            inputs.oldSec80EEB + inputs.oldOtherChapter6A
    }
    val sec16AndInterestSum = remember(inputs) {
        inputs.exemptAllowancesSec10_14 + inputs.oldEntertainmentAllow16ii +
            inputs.oldProfessionalTax16iii + inputs.familyPensionSec57 +
            inputs.oldReceivedHouseRent + inputs.oldMunicipalHouseTax +
            inputs.oldSavingBankInterest + inputs.oldFdOtherInterest + inputs.oldBondsInterest
    }
    val autoHraExempt = remember(rows, inputs.oldAnnualRentPaid, inputs.oldIsMetroCity, inputs.oldSec10_13aHraExempt) {
        TaxCalculationEngine.calculateHraExemption10_13A(rows, inputs)
    }
    val total80cEligible = remember(ga55a80c, extra80cDetailedSum) {
        minOf(150_000L, ga55a80c + extra80cDetailedSum.coerceAtLeast(0L))
    }

    var expandDetailed80C by rememberSaveable { mutableStateOf(false) }
    var expandChapter6A by rememberSaveable { mutableStateOf(false) }
    var expandInterestAndSec16 by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        LiveComparisonBanner(
            comparison = comparison,
            tabRegime = SelectedTaxRegime.OLD,
            activeRegime = inputs.selectedRegime,
            onActivateThisRegime = { onUpdate(inputs.copy(selectedRegime = SelectedTaxRegime.OLD)) },
            fmt = fmt
        )

        // 1. PF, LIC, Home Loan Principal & All 80C / 80CCD Deductions
        SectionCard(
            title = "PF / PPF / LIC / होम लोन मूलधन व धारा 80C",
            icon = Icons.Default.Savings
        ) {
            DropdownSelector(
                label = "आयु वर्ग (Old Regime Slab व 80TTB छूट के लिए)",
                selected = inputs.ageCategory,
                options = OldRegimeAgeCategory.entries,
                displayText = { it.labelHi },
                onSelected = { onUpdate(inputs.copy(ageCategory = it)) }
            )

            val progress80c = (total80cEligible / 150_000f).coerceIn(0f, 1f)
            val is80cFull = total80cEligible >= 150_000L
            Surface(
                color = if (is80cFull) Color(0xFFECFDF5) else Color(0xFFEFF6FF),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (is80cFull) Color(0xFF86EFAC) else Color(0xFFBFDBFE)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GA55A से स्वतः 80C: ₹${fmt(ga55a80c)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (is80cFull) Color(0xFF065F46) else Color(0xFF0F2D6B)
                        )
                        Text(
                            text = if (is80cFull) "सीमा पूर्ण ✓" else "शेष: ₹${fmt((150_000L - total80cEligible).coerceAtLeast(0L))}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = if (is80cFull) Color(0xFF047857) else Color(0xFF1D4ED8)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress80c },
                        color = if (is80cFull) Color(0xFF059669) else Color(0xFF2563EB),
                        trackColor = Color.White,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "कुल मान्य 80C (धारा 80CCE): ₹${fmt(total80cEligible)} / ₹1,50,000" +
                            if (ga55a80c + extra80cDetailedSum > 150_000L) " (कच्चा योग ₹${fmt(ga55a80c + extra80cDetailedSum)})" else "",
                        fontSize = 10.5.sp,
                        color = if (is80cFull) Color(0xFF047857) else Color(0xFF1E40AF)
                    )
                }
            }

            NumberInputField(
                label = "(iv) लोक भविष्य निधि (PPF — 80C)",
                value = inputs.oldPpf80C,
                onValueChange = { onUpdate(inputs.copy(oldPpf80C = it)) }
            )

            NumberInputField(
                label = "(ix) गृह ऋण मूल किस्त (Home Loan Principal — 80C)",
                value = inputs.oldHbaPrincipal80C,
                onValueChange = { onUpdate(inputs.copy(oldHbaPrincipal80C = it)) }
            )

            NumberInputField(
                label = "(xxi) अन्य अतिरिक्त 80C कटौती (Extra 80C)",
                value = inputs.oldExtra80C,
                onValueChange = { onUpdate(inputs.copy(oldExtra80C = it)) }
            )

            ExpandableHeaderBar(
                title = "अन्य 80C मदें (NSC, ELSS, Tuition, PLI, Extra LIC, SSY, FD आदि)",
                badgeText = if (extra80cSubItemsSum > 0L) "₹${fmt(extra80cSubItemsSum)}" else "खोलें",
                expanded = expandDetailed80C,
                onToggle = { expandDetailed80C = !expandDetailed80C }
            )

            AnimatedVisibility(visible = expandDetailed80C) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    NumberInputField("(iii) राष्ट्रीय बचत पत्र (NSC)", inputs.oldNsc80C, { onUpdate(inputs.copy(oldNsc80C = it)) })
                    NumberInputField("(v) राष्ट्रीय बचत स्कीम (NSS)", inputs.oldNss80C, { onUpdate(inputs.copy(oldNss80C = it)) })
                    NumberInputField("(viii) ULIP / वार्षिक प्लान", inputs.oldUlip80C, { onUpdate(inputs.copy(oldUlip80C = it)) })
                    NumberInputField("(x) जीवन बीमा (Extra LIC — वेतन से अतिरिक्त)", inputs.oldExtraLic80C, { onUpdate(inputs.copy(oldExtraLic80C = it)) })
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
            if (inputs.oldSec80CCD1B > 50_000L) {
                Text(
                    text = "⚠️ 80CCD(1B) सीमा अधिकतम ₹50,000 तक ही गणना में शामिल होगी।",
                    fontSize = 10.5.sp,
                    color = Color(0xFFB45309),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            NumberInputField(
                label = "धारा 80CCD(2) नियोक्ता NPS अंशदान (अधिकतम ${config.npsMaxPercent}%)",
                value = inputs.npsEmployerSec80CCD2,
                onValueChange = { onUpdate(inputs.copy(npsEmployerSec80CCD2 = it)) }
            )
        }

        // 2. Home Loan 24(b), HRA 10(13A), House Property & Sec 16/57
        SectionCard(
            title = "होम लोन 24(b), HRA 10(13A) व धारा 16 कटौती",
            icon = Icons.Default.HomeWork
        ) {
            NumberInputField(
                label = "गृह ऋण ब्याज धारा 24(b) (स्व-अधिकृत/किराया, अधिकतम ₹2,00,000)",
                value = inputs.oldHomeLoanInterest24b,
                onValueChange = { onUpdate(inputs.copy(oldHomeLoanInterest24b = it)) }
            )
            if (inputs.oldHomeLoanInterest24b > 200_000L) {
                Text(
                    text = "⚠️ धारा 24(b) सीमा अधिकतम ₹2,00,000 तक ही मान्य होगी।",
                    fontSize = 10.5.sp,
                    color = Color(0xFFB45309),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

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

            DropdownSelector(
                label = "5(iv) पुरानी व्यवस्था स्टैंडर्ड डिडक्शन धारा 16(ia) (अधिकतम ₹50,000)",
                selected = inputs.oldStdDeduction,
                options = listOf(0L, 50_000L),
                displayText = { "₹${fmt(it)}" },
                onSelected = { onUpdate(inputs.copy(oldStdDeduction = it)) }
            )

            ExpandableHeaderBar(
                title = "धारा 16(ii)/(iii), प्राप्त किराया 7(अ), गृह कर, बैंक/FD/Bonds ब्याज",
                badgeText = if (sec16AndInterestSum > 0L) "₹${fmt(sec16AndInterestSum)}" else "विस्तृत",
                expanded = expandInterestAndSec16,
                onToggle = { expandInterestAndSec16 = !expandInterestAndSec16 }
            )

            AnimatedVisibility(visible = expandInterestAndSec16) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    NumberInputField("धारा 10(14) अन्य करमुक्त भत्ते", inputs.exemptAllowancesSec10_14, { onUpdate(inputs.copy(exemptAllowancesSec10_14 = it)) })
                    NumberInputField("5(i) मनोरंजन भत्ता धारा 16(ii) (अधिकतम ₹5,000)", inputs.oldEntertainmentAllow16ii, { onUpdate(inputs.copy(oldEntertainmentAllow16ii = it)) })
                    NumberInputField("5(ii) व्यवसाय कर धारा 16(iii) (अधिकतम ₹2,500)", inputs.oldProfessionalTax16iii, { onUpdate(inputs.copy(oldProfessionalTax16iii = it)) })
                    NumberInputField("5(iii) पारिवारिक पेंशन धारा 57 (Old max ₹15,000)", inputs.familyPensionSec57, { onUpdate(inputs.copy(familyPensionSec57 = it)) })
                    NumberInputField("7(अ) गृह संपत्ति से प्राप्त किराया (30% स्वतः घटेगा)", inputs.oldReceivedHouseRent, { onUpdate(inputs.copy(oldReceivedHouseRent = it)) })
                    NumberInputField("7(ब) गृह कर (Municipal House Tax)", inputs.oldMunicipalHouseTax, { onUpdate(inputs.copy(oldMunicipalHouseTax = it)) })
                    NumberInputField("8. बचत खाते पर ब्याज (Saving Bank Interest)", inputs.oldSavingBankInterest, { onUpdate(inputs.copy(oldSavingBankInterest = it)) })
                    NumberInputField("9(a) एफडी व अन्य जमा पर ब्याज (FD Interest)", inputs.oldFdOtherInterest, { onUpdate(inputs.copy(oldFdOtherInterest = it)) })
                    NumberInputField("9(b) Bonds से प्राप्त ब्याज", inputs.oldBondsInterest, { onUpdate(inputs.copy(oldBondsInterest = it)) })
                }
            }
        }

        // 3. Medical Insurance 80D & Other Chapter VI-A
        SectionCard(
            title = "चिकित्सा बीमा 80D व अन्य Chapter VI-A (12)",
            icon = Icons.Default.HealthAndSafety
        ) {
            NumberInputField(
                label = "12(1) धारा 80D चिकित्सा बीमा प्रीमियम (स्वयं + माता-पिता, अधिकतम ₹1,00,000)",
                value = inputs.oldSec80D,
                onValueChange = { onUpdate(inputs.copy(oldSec80D = it)) }
            )
            if (inputs.oldSec80D > 100_000L) {
                Text(
                    text = "⚠️ धारा 80D सीमा अधिकतम ₹1,00,000 (दोनों सीनियर सिटीज़न) तक ही मान्य होगी।",
                    fontSize = 10.5.sp,
                    color = Color(0xFFB45309),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            ExpandableHeaderBar(
                title = "80DD, 80DDB, 80E, 80G, 80U, 80TTA/TTB, 80GGA, 80EEA, 80EEB",
                badgeText = if (otherChapter6aSubSum > 0L) "₹${fmt(otherChapter6aSubSum)}" else "खोलें",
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

        // 4. Shared Other Income / Relief 89 / Advance TDS
        CommonOtherIncomeAndTaxCard(
            inputs = inputs,
            includeHousePropertyNote = "अन्य गृह संपत्ति शुद्ध आय (यदि ऊपर प्राप्त किराया न भरा हो)",
            onUpdate = onUpdate
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun LiveComparisonBanner(
    comparison: TaxComparisonSummary?,
    tabRegime: SelectedTaxRegime,
    activeRegime: SelectedTaxRegime,
    onActivateThisRegime: () -> Unit,
    fmt: (Long) -> String
) {
    if (comparison == null) return
    val isNewBetter = comparison.recommendedRegime == SelectedTaxRegime.NEW
    val isTie = comparison.savingsAmount == 0L
    val isThisTabActive = activeRegime == tabRegime

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFD5E1F3)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Column {
            // Subtle royal-navy tinted header bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF4F7FD))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Surface(
                        color = Color(0xFFE0ECFF),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = Color(0xFF0F2D6B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "कर व्यवस्था तुलना",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF0B1E4B),
                        maxLines = 1
                    )
                }

                if (isThisTabActive) {
                    Surface(
                        color = Color(0xFF0F2D6B),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "PDF हेतु चयनित",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onActivateThisRegime,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFF1D4ED8)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(27.dp)
                    ) {
                        Text(
                            text = "यह चुनें",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Two crisp side-by-side tax tiles
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                CompareRegimeTile(
                    title = "New Regime",
                    amountText = "₹${fmt(comparison.newLiability)}",
                    isLower = !isTie && isNewBetter,
                    isCurrentTab = tabRegime == SelectedTaxRegime.NEW,
                    modifier = Modifier.weight(1f)
                )
                CompareRegimeTile(
                    title = "Old Regime",
                    amountText = "₹${fmt(comparison.oldLiability)}",
                    isLower = !isTie && !isNewBetter,
                    isCurrentTab = tabRegime == SelectedTaxRegime.OLD,
                    modifier = Modifier.weight(1f)
                )
            }

            // Refined savings summary strip
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            ) {
                Text(
                    text = when {
                        isTie -> "दोनों कर व्यवस्थाओं में समान टैक्स देय है।"
                        isNewBetter -> "कर बचत सुझाव: New Regime में ₹${fmt(comparison.savingsAmount)} कम टैक्स देय है।"
                        else -> "कर बचत सुझाव: Old Regime में ₹${fmt(comparison.savingsAmount)} कम टैक्स देय है।"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E3A8A),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CompareRegimeTile(
    title: String,
    amountText: String,
    isLower: Boolean,
    isCurrentTab: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isLower -> Color(0xFF1D4ED8)
        isCurrentTab -> Color(0xFF93C5FD)
        else -> Color(0xFFE2E8F0)
    }
    val bgColor = if (isLower) Color(0xFFEFF6FF) else Color(0xFFF8FAFC)
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (isLower) 1.2.dp else 0.8.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569),
                    maxLines = 1
                )
                if (isLower) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F766E))
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amountText,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isLower) Color(0xFF0B1E4B) else Color(0xFF334155),
                maxLines = 1
            )
            Text(
                text = if (isLower) "सबसे कम टैक्स" else "कुल देय टैक्स",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isLower) Color(0xFF0F766E) else Color(0xFF64748B),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CommonOtherIncomeAndTaxCard(
    inputs: IncomeDeductionInputs,
    includeHousePropertyNote: String,
    onUpdate: (IncomeDeductionInputs) -> Unit
) {
    SectionCard(
        title = "अन्य आय, धारा 89 राहत व अग्रिम कर (दोनों हेतु)",
        icon = Icons.Default.AccountBalanceWallet
    ) {
        NumberInputField(
            label = includeHousePropertyNote,
            value = inputs.housePropertyIncome,
            onValueChange = { onUpdate(inputs.copy(housePropertyIncome = it)) },
            allowNegative = true
        )

        NumberInputField(
            label = "अन्य स्रोत से आय (FD / बचत ब्याज — दोनों में मान्य)",
            value = inputs.otherIncome,
            onValueChange = { onUpdate(inputs.copy(otherIncome = it)) }
        )

        NumberInputField(
            label = "धारा 89 के अंतर्गत राहत (Relief u/s 89)",
            value = inputs.reliefSec89,
            onValueChange = { onUpdate(inputs.copy(reliefSec89 = it)) }
        )

        NumberInputField(
            label = "वेतन बिल के अतिरिक्त आयकर कटौती (अग्रिम कर, TDS आदि)",
            value = inputs.advanceTaxOtherTds,
            onValueChange = { onUpdate(inputs.copy(advanceTaxOtherTds = it)) }
        )
        Text(
            text = "नोट: यहाँ दर्ज अन्य आय दोनों कर व्यवस्थाओं में जुड़ती है। Old Regime के धारा 8/9 में दर्ज ब्याज केवल Old Regime पर लागू होते हैं।",
            fontSize = 10.sp,
            lineHeight = 13.5.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(top = 4.dp)
        )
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
