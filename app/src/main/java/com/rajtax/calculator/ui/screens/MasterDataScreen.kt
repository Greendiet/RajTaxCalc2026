package com.rajtax.calculator.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.MasterData

@Composable
fun MasterDataScreen(
    master: MasterData,
    config: BudgetConfig = BudgetConfig.default(),
    onUpdate: (MasterData, Boolean) -> Unit,
    onImportIfmsPdf: () -> Unit,
    onRequestAutoFill: (MasterData) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        GradientActionButton(
            text = "IFMS 3.0 GA55A PDF अपलोड करें",
            subtitle = "मौजूदा प्रोफ़ाइल में वेतन व कटौती डेटा Auto-Fill करें",
            icon = Icons.Default.UploadFile,
            onClick = onImportIfmsPdf,
            gradientColors = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981)),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        SectionCard(
            title = "कार्यालय विवरण (Office Details)",
            icon = Icons.Default.AccountBalance
        ) {
            TextInputField("कार्यालय का नाम (Office Name)", master.officeName, {
                onUpdate(master.copy(officeName = it), false)
            })
            TextInputField("कार्यालय का TAN (Office TAN)", master.officeTan, {
                onUpdate(master.copy(officeTan = it.uppercase()), false)
            })
            TextInputField("DDO का नाम (DDO Name)", master.ddoName, {
                onUpdate(master.copy(ddoName = it), false)
            })
        }

        SectionCard(
            title = "कार्मिक विवरण (Employee Details)",
            icon = Icons.Default.Badge
        ) {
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
        }

        SectionCard(
            title = "वेतन एवं कटौती सेटिंग्स (Salary & Deductions)",
            icon = Icons.Default.Calculate
        ) {
            NumberInputField("मार्च ${config.startYear} का मूल वेतन (March Basic Pay)", master.marchBasicPay, {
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
                    options = config.hraOptions,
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
                    options = config.gisOptions,
                    onSelected = { onUpdate(master.copy(groupInsuranceAccidental = it), false) },
                    modifier = Modifier.weight(1f)
                )
                DropdownSelector(
                    label = "शहरी क्षतिपूर्ति भत्ता (CCA)",
                    selected = master.ccaAmount,
                    options = config.ccaOptions,
                    onSelected = { onUpdate(master.copy(ccaAmount = it), false) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            ToggleTile(
                title = "क्या FY ${config.fyLabel} में समर्पित (Surrender) लिया है?",
                checked = master.surrenderTaken,
                onCheckedChange = { onUpdate(master.copy(surrenderTaken = it), false) }
            )
            if (master.surrenderTaken) {
                DropdownSelector(
                    label = "समर्पित बिल बनाने का माह (Month)",
                    selected = master.surrenderBillMonth,
                    options = TaxCalculationEngine.SURRENDER_MONTH_OPTIONS,
                    displayText = { m -> m?.toString() ?: "NA" },
                    onSelected = { onUpdate(master.copy(surrenderBillMonth = it), false) }
                )
            }

            ToggleTile(
                title = "क्या FY ${config.prevFyLabel} का बोनस (Bonus) मिला है?",
                checked = master.bonusReceived,
                onCheckedChange = { onUpdate(master.copy(bonusReceived = it), false) }
            )

            ToggleTile(
                title = "हितकारी निधि (Hitkari Nidhi) कटौती करनी है?",
                checked = master.hitkariNidhi,
                onCheckedChange = { onUpdate(master.copy(hitkariNidhi = it), false) }
            )
        }

        SectionCard(
            title = "DA % सेटिंग्स (भविष्य में बदलाव हेतु)",
            icon = Icons.Default.Percent,
            badgeText = "${master.daRateMarApr}% → ${master.daRateMayOct}% → ${master.daRateNovFeb}%"
        ) {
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
        }

        Spacer(modifier = Modifier.height(10.dp))
        GradientActionButton(
            text = "GA55A शीट Auto-Fill करें और देखें",
            icon = Icons.Default.AutoFixHigh,
            onClick = { onRequestAutoFill(master) },
            height = 50.dp
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onUpdate(master, false) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text("केवल Master Data Save करें (GA55A बिना बदले)")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ToggleTile(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = if (checked) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (checked) Color(0xFF93C5FD) else Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1E293B),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
