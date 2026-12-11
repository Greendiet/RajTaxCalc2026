package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Savings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.IncomeDeductionInputs

@Composable
fun IncomeDeductionScreen(
    inputs: IncomeDeductionInputs,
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
        SectionCard(
            title = "कटौतियाँ एवं करमुक्त भत्ते (Deductions & Exemptions)",
            icon = Icons.Default.Savings
        ) {
            DropdownSelector(
                label = "1. स्टैण्डर्ड डिडक्शन धारा 16 (ia) (Standard Deduction)",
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
                label = "3. धारा 80CCD(2) एनपीएस नियोक्ता अंशदान (upto ${config.npsMaxPercent}%)",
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
