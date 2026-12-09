package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.MasterData

@Composable
fun MasterDataScreen(
    master: MasterData,
    onUpdate: (MasterData, Boolean) -> Unit,
    onAutoFillAndGoToGa55a: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        SectionHeader("कार्यालय विवरण (Office Details)")
        TextInputField("कार्यालय का नाम (Office Name)", master.officeName, {
            onUpdate(master.copy(officeName = it), false)
        })
        TextInputField("कार्यालय का TAN (Office TAN)", master.officeTan, {
            onUpdate(master.copy(officeTan = it.uppercase()), false)
        })
        TextInputField("DDO का नाम (DDO Name)", master.ddoName, {
            onUpdate(master.copy(ddoName = it), false)
        })

        SectionHeader("कार्मिक विवरण (Employee Details)")
        TextInputField("कार्मिक का नाम (Employee Name)", master.employeeName, {
            onUpdate(master.copy(employeeName = it), false)
        })
        TextInputField("कार्मिक का पद (Post)", master.employeePost, {
            onUpdate(master.copy(employeePost = it), false)
        })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownSelector(
                label = "पे लेवल (Pay Level)",
                selected = master.payLevel,
                options = TaxCalculationEngine.PAY_LEVELS,
                onSelected = { onUpdate(master.copy(payLevel = it), false) },
                modifier = Modifier.weight(1f)
            )
            DropdownSelector(
                label = "संवर्ग (Cadre)",
                selected = master.serviceCadre,
                options = TaxCalculationEngine.SERVICE_CADRES,
                onSelected = { onUpdate(master.copy(serviceCadre = it), false) },
                modifier = Modifier.weight(1f)
            )
        }
        TextInputField("कार्मिक का PAN", master.pan, {
            onUpdate(master.copy(pan = it.uppercase()), false)
        })
        TextInputField("बैंक खाता संख्या (Bank A/c)", master.bankAccount, {
            onUpdate(master.copy(bankAccount = it), false)
        })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextInputField("SI Number", master.siNumber, {
                onUpdate(master.copy(siNumber = it), false)
            }, modifier = Modifier.weight(1f))
            TextInputField("GPF No", master.gpfNumber, {
                onUpdate(master.copy(gpfNumber = it), false)
            }, modifier = Modifier.weight(1f))
        }
        TextInputField("Mobile No", master.mobileNo, {
            onUpdate(master.copy(mobileNo = it), false)
        })

        SectionHeader("वेतन एवं कटौती सेटिंग्स (Salary & Deductions)")
        NumberInputField("मार्च 2026 का मूल वेतन (March Basic Pay)", master.marchBasicPay, {
            onUpdate(master.copy(marchBasicPay = it), false)
        })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownSelector(
                label = "वेतन वृद्धि माह (Increment)",
                selected = master.incrementMonth,
                options = TaxCalculationEngine.INCREMENT_OPTIONS,
                onSelected = { onUpdate(master.copy(incrementMonth = it), false) },
                modifier = Modifier.weight(1f)
            )
            DropdownSelector(
                label = "HRA दर (Rate)",
                selected = master.hraRate,
                options = TaxCalculationEngine.HRA_OPTIONS,
                onSelected = { onUpdate(master.copy(hraRate = it), false) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInputField("राज्य बीमा मासिक (SI)", master.siMonthlyDeduction, {
                onUpdate(master.copy(siMonthlyDeduction = it), false)
            }, modifier = Modifier.weight(1f))
            NumberInputField("LIC मासिक कटौती", master.licMonthly, {
                onUpdate(master.copy(licMonthly = it), false)
            }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownSelector(
                label = "समूह दुर्घटना बीमा (GIS)",
                selected = master.groupInsuranceAccidental,
                options = TaxCalculationEngine.GIS_OPTIONS,
                onSelected = { onUpdate(master.copy(groupInsuranceAccidental = it), false) },
                modifier = Modifier.weight(1f)
            )
            DropdownSelector(
                label = "शहरी क्षतिपूर्ति भत्ता (CCA)",
                selected = master.ccaAmount,
                options = TaxCalculationEngine.CCA_OPTIONS,
                onSelected = { onUpdate(master.copy(ccaAmount = it), false) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("क्या FY 2026-27 में समर्पित (Surrender) लिया है?")
            Switch(
                checked = master.surrenderTaken,
                onCheckedChange = { onUpdate(master.copy(surrenderTaken = it), false) }
            )
        }
        if (master.surrenderTaken) {
            DropdownSelector(
                label = "समर्पित बिल बनाने का माह (Month)",
                selected = master.surrenderBillMonth,
                options = TaxCalculationEngine.SURRENDER_MONTH_OPTIONS,
                displayText = { m -> m?.toString() ?: "NA" },
                onSelected = { onUpdate(master.copy(surrenderBillMonth = it), false) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("क्या FY 2025-26 का बोनस (Bonus) मिला है?")
            Switch(
                checked = master.bonusReceived,
                onCheckedChange = { onUpdate(master.copy(bonusReceived = it), false) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("हितकारी निधि (Hitkari Nidhi) कटौती करनी है?")
            Switch(
                checked = master.hitkariNidhi,
                onCheckedChange = { onUpdate(master.copy(hitkariNidhi = it), false) }
            )
        }

        SectionHeader("DA % सेटिंग्स (भविष्य में बदलाव हेतु)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInputField("Mar-Apr %", master.daRateMarApr.toLong(), {
                onUpdate(master.copy(daRateMarApr = it.toInt()), false)
            }, modifier = Modifier.weight(1f))
            NumberInputField("May-Oct %", master.daRateMayOct.toLong(), {
                onUpdate(master.copy(daRateMayOct = it.toInt()), false)
            }, modifier = Modifier.weight(1f))
            NumberInputField("Nov-Feb %", master.daRateNovFeb.toLong(), {
                onUpdate(master.copy(daRateNovFeb = it.toInt()), false)
            }, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                onUpdate(master, true)
                onAutoFillAndGoToGa55a()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("GA55A शीट Auto-Fill करें और देखें")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onUpdate(master, false) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("केवल Master Data Save करें (GA55A बिना बदले)")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
