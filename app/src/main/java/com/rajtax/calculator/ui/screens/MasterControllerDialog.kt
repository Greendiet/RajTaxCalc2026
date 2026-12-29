package com.rajtax.calculator.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.PaySlabRule

@Composable
fun MasterControllerAuthDialog(
    isDefaultPassword: Boolean,
    onVerify: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A1D47), Color(0xFF1E3A8A))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Master Controller लॉक है",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "वित्तीय वर्ष, टैक्स स्लैब, DA व बोनस नियम बदलने हेतु पासवर्ड दर्ज करें",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(18.dp)) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        label = { Text("Controller Password / PIN") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMsg!!,
                            color = Color(0xFFC00000),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (isDefaultPassword) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "डिफ़ॉल्ट पासवर्ड: 2026 (खोलने के बाद 'Change Password' से बदल सकते हैं)",
                                fontSize = 11.sp,
                                color = Color(0xFF1E40AF),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("रद्द करें")
                        }
                        Button(
                            onClick = {
                                if (onVerify(password)) {
                                    onUnlocked()
                                } else {
                                    errorMsg = "गलत पासवर्ड! कृपया सही पासवर्ड दर्ज करें।"
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                            modifier = Modifier.weight(1.2f).height(46.dp)
                        ) {
                            Text("Unlock करें", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MasterControllerDialog(
    initialConfig: BudgetConfig,
    onSave: (BudgetConfig, Boolean) -> Unit,
    onResetDefault: () -> BudgetConfig,
    onChangePassword: (String) -> Unit,
    onExportRulesJson: () -> Unit,
    onImportRulesJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    var applyToAllEmployees by remember { mutableStateOf(false) }
    var showChangePwdDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    var incPctText by remember(initialConfig) { mutableStateOf(initialConfig.incrementPercent.toString()) }
    var stdOptsText by remember(initialConfig) { mutableStateOf(initialConfig.stdDeductionOptions.joinToString(", ")) }
    var hraOptsText by remember(initialConfig) { mutableStateOf(initialConfig.hraOptions.joinToString(", ")) }
    var gisOptsText by remember(initialConfig) { mutableStateOf(initialConfig.gisOptions.joinToString(", ")) }
    var ccaOptsText by remember(initialConfig) { mutableStateOf(initialConfig.ccaOptions.joinToString(", ")) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FAFC),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
        ) {
            Column {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A1D47), Color(0xFF1D4ED8))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "बजट & FY मास्टर कंट्रोलर",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp
                                )
                                Text(
                                    text = "सक्रिय FY: ${draft.fyLabel} • बिना कोडिंग के नियम बदलें",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { showChangePwdDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text(" पासवर्ड", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Scrollable Controller Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    // Quick Rules Backup / Restore Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = onExportRulesJson,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Export Rules", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        FilledTonalButton(
                            onClick = onImportRulesJson,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Import Rules", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Reset", fontSize = 11.5.sp)
                        }
                    }

                    // 1. Financial Year Section
                    ControllerExpandableCard(
                        title = "1. वित्तीय वर्ष (Financial Year: ${draft.fyLabel})",
                        icon = Icons.Default.CalendarMonth,
                        initiallyExpanded = true
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { draft = draft.copy(startYear = (draft.startYear - 1).coerceAtLeast(2024)) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) { Text("-1 वर्ष", fontWeight = FontWeight.Bold) }

                            CtrlNumberField(
                                label = "प्रारंभ वर्ष (Start Year)",
                                value = draft.startYear.toLong(),
                                onValueChange = {
                                    val yr = it.toInt().coerceIn(2024, 2099)
                                    draft = draft.copy(startYear = yr)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedButton(
                                onClick = { draft = draft.copy(startYear = (draft.startYear + 1).coerceAtMost(2099)) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) { Text("+1 वर्ष", fontWeight = FontWeight.Bold) }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ऑटो अपडेट: FY ${draft.fyLabel} • Mar/${draft.startYear} से Feb/${draft.endYear} • Bonus ${draft.prevFyLabel} • PDF हेडर & TDS माह नाम",
                            fontSize = 11.sp,
                            color = Color(0xFF1D4ED8),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // 2. Tax Slabs & Budget Rebate / Cess
                    ControllerExpandableCard(
                        title = "2. New Regime स्लैब, 87(A) छूट, Std Ded व उपकर (%)",
                        icon = Icons.Default.Percent,
                        initiallyExpanded = false
                    ) {
                        Text(
                            text = "नोट: ये स्लैब केवल New Regime के लिए हैं। Old Regime स्लैब आयु वर्ग (<60 / 60-79 / 80+) अनुसार स्थिर रहते हैं, जबकि Cess (%) दोनों पर लागू होता है।",
                            fontSize = 10.5.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        val slabs = draft.normalizedTaxSlabs()
                        slabs.forEachIndexed { idx, slab ->
                            val isLast = idx == slabs.lastIndex
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Text(
                                    text = "स्लैब ${idx + 1}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F2D6B),
                                    modifier = Modifier.width(50.dp)
                                )
                                if (!isLast) {
                                    CtrlNumberField(
                                        label = "सीमा तक (₹)",
                                        value = slab.upperLimit ?: 0L,
                                        onValueChange = { newLimit ->
                                            val updated = slabs.toMutableList()
                                            updated[idx] = slab.copy(upperLimit = newLimit)
                                            draft = draft.copy(taxSlabs = updated)
                                        },
                                        modifier = Modifier.weight(1.4f)
                                    )
                                } else {
                                    Surface(
                                        color = Color(0xFFF1F5F9),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1.4f).padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "अधिकतम सीमा से ऊपर (Above)",
                                            fontSize = 11.sp,
                                            color = Color(0xFF475569),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                CtrlNumberField(
                                    label = "दर %",
                                    value = slab.ratePercent.toLong(),
                                    onValueChange = { newRate ->
                                        val updated = slabs.toMutableList()
                                        updated[idx] = slab.copy(ratePercent = newRate.toInt().coerceIn(0, 60))
                                        draft = draft.copy(taxSlabs = updated)
                                    },
                                    modifier = Modifier.weight(0.75f)
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "Std Deduction डिफ़ॉल्ट (₹)",
                                value = draft.stdDeductionDefault,
                                onValueChange = { draft = draft.copy(stdDeductionDefault = it) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "Cess / उपकर (%)",
                                value = draft.cessPercent.toLong(),
                                onValueChange = { draft = draft.copy(cessPercent = it.toInt().coerceIn(0, 25)) },
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "87(A) टैक्स-फ्री आय सीमा (₹)",
                                value = draft.rebate87aMaxIncome,
                                onValueChange = {
                                    draft = draft.copy(
                                        rebate87aMaxIncome = it,
                                        rebate87aMarginalCap = 0L // Auto marginal relief for updated limit
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "Marginal Cap (0 = Auto)",
                                value = draft.rebate87aMarginalCap,
                                onValueChange = { draft = draft.copy(rebate87aMarginalCap = it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "पारिवारिक पेंशन सीमा (₹)",
                                value = draft.familyPensionMaxLimit,
                                onValueChange = { draft = draft.copy(familyPensionMaxLimit = it) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "NPS 80CCD(2) %",
                                value = draft.npsMaxPercent.toLong(),
                                onValueChange = { draft = draft.copy(npsMaxPercent = it.toInt().coerceIn(0, 30)) },
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "धारा 10(14) सीमा संकेत (₹)",
                                value = draft.sec10_14TransportMax,
                                onValueChange = { draft = draft.copy(sec10_14TransportMax = it) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = stdOptsText,
                                onValueChange = {
                                    stdOptsText = it
                                    val parsed = it.split(",").mapNotNull { s -> s.trim().toLongOrNull() }
                                    if (parsed.isNotEmpty()) draft = draft.copy(stdDeductionOptions = parsed)
                                },
                                label = { Text("Std Ded विकल्प (CSV)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }

                    // 3. DA %, HRA, Increment, Bonus, Hitkari, GIS, CCA
                    ControllerExpandableCard(
                        title = "3. DA %, HRA, बोनस, वेतन वृद्धि (Increment), हितकारी व भत्ते",
                        icon = Icons.Default.Savings,
                        initiallyExpanded = false
                    ) {
                        Text("डिफ़ॉल्ट DA दरें (%):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2D6B))
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "Mar-Apr %",
                                value = draft.daMarApr.toLong(),
                                onValueChange = { draft = draft.copy(daMarApr = it.toInt()) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "May-Oct %",
                                value = draft.daMayOct.toLong(),
                                onValueChange = { draft = draft.copy(daMayOct = it.toInt()) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "Nov-Feb %",
                                value = draft.daNovFeb.toLong(),
                                onValueChange = { draft = draft.copy(daNovFeb = it.toInt()) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "बोनस राशि (Bonus ₹)",
                                value = draft.bonusAmount,
                                onValueChange = { draft = draft.copy(bonusAmount = it) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "बोनस GPF %",
                                value = draft.bonusGpfPercent.toLong(),
                                onValueChange = { draft = draft.copy(bonusGpfPercent = it.toInt().coerceIn(0, 100)) },
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = incPctText,
                                onValueChange = {
                                    incPctText = it
                                    val p = it.toDoubleOrNull()
                                    if (p != null && p >= 0.0) draft = draft.copy(incrementPercent = p)
                                },
                                label = { Text("Increment %", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "Increment Round (₹)",
                                value = draft.incrementRoundStep,
                                onValueChange = { draft = draft.copy(incrementRoundStep = it.coerceAtLeast(1L)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "हितकारी (State Svc ₹)",
                                value = draft.hitkariStateServiceAmount,
                                onValueChange = { draft = draft.copy(hitkariStateServiceAmount = it) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "हितकारी (अन्य संवर्ग ₹)",
                                value = draft.hitkariOtherCadreAmount,
                                onValueChange = { draft = draft.copy(hitkariOtherCadreAmount = it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CtrlNumberField(
                                label = "हितकारी माह (1..12)",
                                value = draft.hitkariMonth.toLong(),
                                onValueChange = { draft = draft.copy(hitkariMonth = it.toInt().coerceIn(1, 12)) },
                                modifier = Modifier.weight(1f)
                            )
                            CtrlNumberField(
                                label = "GIS माह (1..12)",
                                value = draft.gisMonth.toLong(),
                                onValueChange = { draft = draft.copy(gisMonth = it.toInt().coerceIn(1, 12)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        DropdownSelector(
                            label = "डिफ़ॉल्ट HRA दर (Default HRA %)",
                            selected = draft.defaultHraRate,
                            options = draft.hraOptions,
                            onSelected = { draft = draft.copy(defaultHraRate = it) }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = hraOptsText,
                            onValueChange = {
                                hraOptsText = it
                                val parsed = it.split(",")
                                    .map { raw -> raw.trim() }
                                    .filter { raw -> raw.isNotEmpty() }
                                    .map { raw ->
                                        when {
                                            raw.equals("NA", ignoreCase = true) -> "NA"
                                            raw.endsWith("%") -> raw
                                            raw.toDoubleOrNull() != null -> "$raw%"
                                            else -> raw
                                        }
                                    }
                                if (parsed.isNotEmpty()) {
                                    val nextDefault = if (draft.defaultHraRate in parsed) {
                                        draft.defaultHraRate
                                    } else {
                                        parsed.firstOrNull { opt -> !opt.equals("NA", true) } ?: parsed.first()
                                    }
                                    draft = draft.copy(hraOptions = parsed, defaultHraRate = nextDefault)
                                }
                            },
                            label = { Text("HRA दर विकल्प (Comma separated, जैसे: NA, 10%, 20%, 30%)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gisOptsText,
                            onValueChange = {
                                gisOptsText = it
                                val parsed = it.split(",").mapNotNull { s -> s.trim().toLongOrNull() }
                                if (parsed.isNotEmpty()) draft = draft.copy(gisOptions = parsed)
                            },
                            label = { Text("GIS विकल्प (Comma separated)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = ccaOptsText,
                            onValueChange = {
                                ccaOptsText = it
                                val parsed = it.split(",").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
                                if (parsed.isNotEmpty()) draft = draft.copy(ccaOptions = parsed)
                            },
                            label = { Text("CCA विकल्प (Comma separated)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 4. GPF Slabs
                    ControllerExpandableCard(
                        title = "4. GPF / GPF 2004 न्यूनतम कटौती स्लैब (${draft.gpfSlabs.size})",
                        icon = Icons.Default.Savings,
                        initiallyExpanded = false
                    ) {
                        PaySlabListEditor(
                            slabs = draft.gpfSlabs,
                            onUpdated = { draft = draft.copy(gpfSlabs = it) }
                        )
                    }

                    // 5. RGHS Slabs
                    ControllerExpandableCard(
                        title = "5. RGHS कटौती स्लैब (${draft.rghsSlabs.size})",
                        icon = Icons.Default.Savings,
                        initiallyExpanded = false
                    ) {
                        PaySlabListEditor(
                            slabs = draft.rghsSlabs,
                            onUpdated = { draft = draft.copy(rghsSlabs = it) }
                        )
                    }
                }

                // Bottom Bar
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { applyToAllEmployees = !applyToAllEmployees }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = applyToAllEmployees,
                                onCheckedChange = { applyToAllEmployees = it }
                            )
                            Text(
                                text = "मौजूदा सभी कर्मचारियों पर नए DA%, डिफ़ॉल्ट HRA व FY माह नाम लागू करें",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1E293B)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("बंद करें")
                            }
                            Button(
                                onClick = {
                                    onSave(draft, applyToAllEmployees)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                                modifier = Modifier.weight(1.35f).height(46.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                                Text(" Save & Apply", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePwdDialog) {
        ChangeControllerPasswordDialog(
            onDismiss = { showChangePwdDialog = false },
            onSavePassword = { newPwd ->
                onChangePassword(newPwd)
                showChangePwdDialog = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("FY 2026-27 डिफ़ॉल्ट पर रीसेट करें?") },
            text = { Text("क्या आप सभी टैक्स स्लैब, DA%, बोनस, GPF व RGHS नियमों को वापस FY 2026-27 के डिफ़ॉल्ट मानों पर सेट करना चाहते हैं?") },
            confirmButton = {
                Button(onClick = {
                    val reset = onResetDefault()
                    draft = reset
                    incPctText = reset.incrementPercent.toString()
                    stdOptsText = reset.stdDeductionOptions.joinToString(", ")
                    hraOptsText = reset.hraOptions.joinToString(", ")
                    gisOptsText = reset.gisOptions.joinToString(", ")
                    ccaOptsText = reset.ccaOptions.joinToString(", ")
                    showResetConfirm = false
                }) { Text("हाँ, रीसेट करें") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("नहीं") }
            }
        )
    }
}

@Composable
private fun PaySlabListEditor(
    slabs: List<PaySlabRule>,
    onUpdated: (List<PaySlabRule>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        slabs.forEachIndexed { idx, rule ->
            val isLast = idx == slabs.lastIndex
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!isLast) {
                    CtrlNumberField(
                        label = "Basic तक (₹)",
                        value = rule.upToBasic ?: 0L,
                        onValueChange = { v ->
                            val list = slabs.toMutableList()
                            list[idx] = rule.copy(upToBasic = v)
                            onUpdated(list)
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                } else {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text(
                            text = "अधिकतम स्लैब (Above)",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                CtrlNumberField(
                    label = "मासिक ₹",
                    value = rule.amount,
                    onValueChange = { v ->
                        val list = slabs.toMutableList()
                        list[idx] = rule.copy(amount = v)
                        onUpdated(list)
                    },
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun ControllerExpandableCard(
    title: String,
    icon: ImageVector,
    initiallyExpanded: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color(0xFF0F2D6B),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF64748B)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CtrlNumberField(
    label: String,
    value: Long,
    onValueChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = if (value == 0L) "" else value.toString(),
        onValueChange = { txt ->
            val clean = txt.filter { it.isDigit() }
            onValueChange(clean.toLongOrNull() ?: 0L)
        },
        label = { Text(label, fontSize = 10.5.sp, maxLines = 1) },
        placeholder = { Text("0", fontSize = 11.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun ChangeControllerPasswordDialog(
    onDismiss: () -> Unit,
    onSavePassword: (String) -> Unit
) {
    var pwd1 by remember { mutableStateOf("") }
    var pwd2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Controller पासवर्ड बदलें", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pwd1,
                    onValueChange = { pwd1 = it; err = null },
                    label = { Text("नया पासवर्ड (कम से कम 4 अक्षर)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = pwd2,
                    onValueChange = { pwd2 = it; err = null },
                    label = { Text("पासवर्ड दोबारा दर्ज करें") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (err != null) {
                    Text(err!!, color = Color(0xFFC00000), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pwd1.length < 4 -> err = "पासवर्ड कम से कम 4 अक्षर/अंक का होना चाहिए।"
                    pwd1 != pwd2 -> err = "दोनों पासवर्ड मेल नहीं खाते।"
                    else -> onSavePassword(pwd1)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
