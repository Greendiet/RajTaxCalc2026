package com.rajtax.calculator.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.importpdf.IfmsImportResult
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.Ga55aRow

data class StructuredNoteData(
    val title: String,
    val isWarning: Boolean,
    val headline: String,
    val grossText: String,
    val dedText: String,
    val netText: String,
    val warnings: List<String> = emptyList(),
    val infoNotes: List<String> = emptyList(),
    val customItems: List<String> = emptyList(),
    val missingFields: List<String> = emptyList()
)

data class RowChangeDiff(
    val rowIndex: Int,
    val rowLabel: String,
    val oldRow: Ga55aRow,
    val newRow: Ga55aRow,
    val changes: List<String>
)

data class AutoFillDiffNote(
    val sourceFromIfmsPdf: Boolean,
    val oldGross: Long,
    val newGross: Long,
    val oldDed: Long,
    val newDed: Long,
    val oldNet: Long,
    val newNet: Long,
    val rowDiffs: List<RowChangeDiff>
) {
    val hasChanges: Boolean get() = rowDiffs.isNotEmpty()
}

fun buildAutoFillDiff(
    oldRows: List<Ga55aRow>,
    newRows: List<Ga55aRow>,
    sourceFromIfmsPdf: Boolean
): AutoFillDiffNote {
    val fmt = IndianFormat::format
    val oldByIdx = oldRows.associateBy { it.rowIndex }
    val diffs = mutableListOf<RowChangeDiff>()

    for (n in newRows) {
        val o = oldByIdx[n.rowIndex] ?: continue
        val changes = mutableListOf<String>()
        if (o.basicPay != n.basicPay) changes.add("Basic: ₹${fmt(o.basicPay)} → ₹${fmt(n.basicPay)}")
        if (o.da != n.da) changes.add("DA: ₹${fmt(o.da)} → ₹${fmt(n.da)}")
        if (o.hra != n.hra) changes.add("HRA: ₹${fmt(o.hra)} → ₹${fmt(n.hra)}")
        if (o.cca != n.cca) changes.add("CCA: ₹${fmt(o.cca)} → ₹${fmt(n.cca)}")
        if (o.bonus != n.bonus) changes.add("Bonus: ₹${fmt(o.bonus)} → ₹${fmt(n.bonus)}")
        if (o.otherAllowance != n.otherAllowance) changes.add("Other Allow: ₹${fmt(o.otherAllowance)} → ₹${fmt(n.otherAllowance)}")
        if (o.gpf != n.gpf) changes.add("GPF: ₹${fmt(o.gpf)} → ₹${fmt(n.gpf)}")
        if (o.si != n.si) changes.add("SI: ₹${fmt(o.si)} → ₹${fmt(n.si)}")
        if (o.rghs != n.rghs) changes.add("RGHS: ₹${fmt(o.rghs)} → ₹${fmt(n.rghs)}")
        if (o.lic != n.lic) changes.add("LIC: ₹${fmt(o.lic)} → ₹${fmt(n.lic)}")
        if (o.groupInsurance != n.groupInsurance) changes.add("GIS: ₹${fmt(o.groupInsurance)} → ₹${fmt(n.groupInsurance)}")
        if (o.hitkariNidhi != n.hitkariNidhi) changes.add("Hitkari: ₹${fmt(o.hitkariNidhi)} → ₹${fmt(n.hitkariNidhi)}")
        if (o.otherDeduction != n.otherDeduction) changes.add("Other Ded: ₹${fmt(o.otherDeduction)} → ₹${fmt(n.otherDeduction)}")
        if (o.incomeTaxTds != n.incomeTaxTds) changes.add("TDS: ₹${fmt(o.incomeTaxTds)} → ₹${fmt(n.incomeTaxTds)}")
        if (changes.isNotEmpty()) {
            diffs.add(
                RowChangeDiff(
                    rowIndex = n.rowIndex,
                    rowLabel = n.label.replace("\n", " "),
                    oldRow = o,
                    newRow = n,
                    changes = changes
                )
            )
        }
    }

    return AutoFillDiffNote(
        sourceFromIfmsPdf = sourceFromIfmsPdf,
        oldGross = oldRows.sumOf { it.grossSalary },
        newGross = newRows.sumOf { it.grossSalary },
        oldDed = oldRows.sumOf { it.totalDeduction },
        newDed = newRows.sumOf { it.totalDeduction },
        oldNet = oldRows.sumOf { it.netPayment },
        newNet = newRows.sumOf { it.netPayment },
        rowDiffs = diffs
    )
}

fun IfmsImportResult.toStructuredNote(): StructuredNoteData {
    val fmt = IndianFormat::format
    val gSum = effectivePdfSummaryGross
    val dSum = effectivePdfSummaryDeduction
    val allWarnings = mutableListOf<String>()
    if (projectedMonthsCount == 0 && gSum != null && gSum != matchedTotalGross) {
        allWarnings.add("कुल Gross अंतर: PDF ₹${fmt(gSum)} ≠ पढ़ा गया ₹${fmt(matchedTotalGross)}")
    }
    if (projectedMonthsCount == 0 && dSum != null && dSum != matchedTotalDeduction) {
        allWarnings.add("कुल Deduction अंतर: PDF ₹${fmt(dSum)} ≠ पढ़ा गया ₹${fmt(matchedTotalDeduction)}")
    }
    allWarnings.addAll(rowWarnings)

    val headline = when {
        allWarnings.isNotEmpty() -> "PDF डेटा पढ़ा गया ($parsedEntryCount बिल) — कृपया चेतावनी वाले बिंदु जाँचें"
        projectedMonthsCount > 0 -> "PDF के $parsedEntryCount बिल 100% मैच हुए + $projectedMonthsCount आगे के माह सिस्टम से तैयार ✅"
        else -> "IFMS PDF के कुल टोटल से 100% सटीक मिलान हुआ ($parsedEntryCount बिल)"
    }

    return StructuredNoteData(
        title = "IFMS PDF Cross-Check Note",
        isWarning = allWarnings.isNotEmpty(),
        headline = headline,
        grossText = "₹${fmt(matchedTotalGross)}",
        dedText = "₹${fmt(matchedTotalDeduction)}",
        netText = "₹${fmt(matchedTotalNet)}",
        warnings = allWarnings,
        infoNotes = infoNotes,
        customItems = customDeductionNotes,
        missingFields = missingMasterFields
    )
}

@Composable
fun ExtraPaymentsToOtherDialog(
    result: IfmsImportResult,
    onChoice: (includeInOtherRow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val fmt = IndianFormat::format
    val bills = result.extraOtherBills
    val totalGross = bills.sumOf { it.grossAmount }
    val totalDed = bills.sumOf { it.deductionAmount }
    val totalNet = bills.sumOf { it.netAmount }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF1E3A8A), Color(0xFF0F766E))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Label,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "अतिरिक्त भुगतान मिला (Arrear / Other)",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                            Text(
                                text = "नियमित वेतन से हटकर ${bills.size} विशेष भुगतान PDF में मिले",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .heightIn(max = 390.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteMetricPill("अतिरिक्त Gross", "₹${fmt(totalGross)}", Color(0xFFECFDF5), Color(0xFF047857), Modifier.weight(1f))
                        NoteMetricPill("Deduction", "₹${fmt(totalDed)}", Color(0xFFEFF6FF), Color(0xFF1D4ED8), Modifier.weight(1f))
                        NoteMetricPill("Net Pay", "₹${fmt(totalNet)}", Color(0xFFFEF2F2), Color(0xFFC00000), Modifier.weight(1f))
                    }

                    bills.forEach { b ->
                        val rowTitle = if (b.targetRowIndex == 18) "Other 1" else "Other 2"
                        Surface(
                            color = Color(0xFFF8FAFF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${b.monthDisplay} • ${b.billTypeLabel}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF0F2D6B),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    Surface(
                                        color = Color(0xFFDBEAFE),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text(
                                            text = "→ $rowTitle",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E40AF),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Gross: ₹${fmt(b.grossAmount)}   |   Ded: ₹${fmt(b.deductionAmount)}   |   Net: ₹${fmt(b.netAmount)}",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF334155),
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (b.rowContribution.billInfo.isNotBlank()) {
                                    Text(
                                        text = "Bill: ${b.rowContribution.billInfo}",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = Color(0xFFFFFBEB),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "क्या इस राशि को GA55A की 'Other (Other 1 / Other 2)' रो में डाल दें?",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = Color(0xFF92400E)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Salary Arrear, Fixation Arrear या अन्य भुगतान के लिए 'हाँ' चुनने पर यह Other रो में जुड़ेगा; 'नहीं' चुनने पर इसे छोड़ दिया जाएगा।",
                                fontSize = 11.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    OutlinedButton(
                        onClick = { onChoice(false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("नहीं, छोड़ दें (No)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onChoice(true) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                        modifier = Modifier.weight(1.25f).height(46.dp)
                    ) {
                        Text("हाँ, Other में डालें (Yes)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IfmsImportPreviewDialog(
    result: IfmsImportResult,
    budgetConfig: BudgetConfig = BudgetConfig.default(),
    onConfirm: (IfmsImportResult) -> Unit,
    onDismiss: () -> Unit
) {
    val missingMonths = remember(result) { result.missingRegularMonthLabels() }
    var includeExtraBills by remember(result) { mutableStateOf(result.includeExtraOtherBills) }
    var includeFutureMonths by remember(result) { mutableStateOf(missingMonths.isNotEmpty()) }
    val effectiveResult = remember(result, includeExtraBills, includeFutureMonths, budgetConfig) {
        val withExtra = if (result.extraOtherBills.isNotEmpty()) {
            result.withExtraOtherBills(includeExtraBills)
        } else {
            result
        }
        if (includeFutureMonths && missingMonths.isNotEmpty()) {
            withExtra.withProjectedMissingMonths(budgetConfig)
        } else {
            withExtra
        }
    }
    val note = remember(effectiveResult) { effectiveResult.toStructuredNote() }
    val m = effectiveResult.bundle.master

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column {
                // Gradient Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = if (note.isWarning) {
                                    listOf(Color(0xFFB45309), Color(0xFFD97706))
                                } else {
                                    listOf(Color(0xFF065F46), Color(0xFF059669))
                                }
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (note.isWarning) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (note.isWarning) "IFMS डेटा मिला — जाँच लें" else "IFMS डेटा 100% मैच हुआ",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${m.employeeName.ifBlank { "-" }} • ${m.payLevel} • ${m.officeName.ifBlank { "-" }}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 3 Metric Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteMetricPill("Gross", note.grossText, Color(0xFFECFDF5), Color(0xFF047857), Modifier.weight(1f))
                        NoteMetricPill("Deduction", note.dedText, Color(0xFFEFF6FF), Color(0xFF1D4ED8), Modifier.weight(1f))
                        NoteMetricPill("Net Pay", note.netText, Color(0xFFFEF2F2), Color(0xFFC00000), Modifier.weight(1f))
                    }

                    StructuredNoteSections(note)

                    if (result.extraOtherBills.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFF0FDF4),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, Color(0xFF86EFAC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "अतिरिक्त भुगतान (${result.extraOtherBills.size}) → Other 1 / Other 2",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF065F46)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = if (includeExtraBills) Color(0xFF065F46) else Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (includeExtraBills) Color(0xFF065F46) else Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { includeExtraBills = true }
                                    ) {
                                        Text(
                                            text = "हाँ, Other में डालें",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (includeExtraBills) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                    Surface(
                                        color = if (!includeExtraBills) Color(0xFF065F46) else Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (!includeExtraBills) Color(0xFF065F46) else Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { includeExtraBills = false }
                                    ) {
                                        Text(
                                            text = "नहीं, छोड़ दें",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (!includeExtraBills) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (missingMonths.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, Color(0xFF93C5FD)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "आगे के खाली महीने मिले (${missingMonths.joinToString(", ")})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF0F2D6B)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "क्या इन बाकी महीनों की सैलरी मेरे सिस्टम (Master नियमों) के हिसाब से आगे की बना दूँ?",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF334155)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = if (includeFutureMonths) Color(0xFF0F2D6B) else Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (includeFutureMonths) Color(0xFF0F2D6B) else Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { includeFutureMonths = true }
                                    ) {
                                        Text(
                                            text = "हाँ, आगे के महीने बना दें",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (includeFutureMonths) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                    Surface(
                                        color = if (!includeFutureMonths) Color(0xFF0F2D6B) else Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (!includeFutureMonths) Color(0xFF0F2D6B) else Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { includeFutureMonths = false }
                                    ) {
                                        Text(
                                            text = "नहीं, केवल PDF रखें",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (!includeFutureMonths) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("रद्द करें")
                    }
                    Button(
                        onClick = { onConfirm(effectiveResult) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                        modifier = Modifier.weight(1.4f).height(46.dp)
                    ) {
                        Text("शीट में Auto-Fill करें", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AutoFillDiffConfirmDialog(
    diff: AutoFillDiffNote,
    onConfirmApply: (Set<Int>) -> Unit,
    onKeepExisting: () -> Unit
) {
    val fmt = IndianFormat::format
    var selectedIndices by remember(diff) {
        mutableStateOf(diff.rowDiffs.map { it.rowIndex }.toSet())
    }
    val selectedDiffs = diff.rowDiffs.filter { it.rowIndex in selectedIndices }
    val effNewGross = diff.oldGross + selectedDiffs.sumOf { it.newRow.grossSalary - it.oldRow.grossSalary }
    val effNewDed = diff.oldDed + selectedDiffs.sumOf { it.newRow.totalDeduction - it.oldRow.totalDeduction }
    val effNewNet = diff.oldNet + selectedDiffs.sumOf { it.newRow.netPayment - it.oldRow.netPayment }
    val allSelected = selectedIndices.size == diff.rowDiffs.size

    Dialog(
        onDismissRequest = onKeepExisting,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column {
                // Gradient Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0F2D6B), Color(0xFF2563EB))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Auto-Fill बदलाव समीक्षा (Cross-Check)",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (diff.sourceFromIfmsPdf) {
                                    "अपलोड की गई PDF और नए Auto-Fill में ये बदलाव होंगे"
                                } else {
                                    "मौजूदा GA55A और नए Auto-Fill में ये बदलाव होंगे"
                                },
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Old vs New Summary Comparison Card
                    Surface(
                        color = Color(0xFFF8FAFF),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFDBEAFE))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            CompareTotalRow(
                                label = "Gross Salary",
                                oldVal = "₹${fmt(diff.oldGross)}",
                                newVal = "₹${fmt(effNewGross)}"
                            )
                            CompareTotalRow(
                                label = "Total Deduction",
                                oldVal = "₹${fmt(diff.oldDed)}",
                                newVal = "₹${fmt(effNewDed)}"
                            )
                            CompareTotalRow(
                                label = "Net Payment",
                                oldVal = "₹${fmt(diff.oldNet)}",
                                newVal = "₹${fmt(effNewNet)}"
                            )
                        }
                    }

                    if (diff.sourceFromIfmsPdf) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF047857),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "GPF / GPF 2004 सुरक्षित: PDF वाली GPF राशि Auto-Fill में भी नहीं बदलेगी।",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "बदलने वाली पंक्तियाँ (${selectedIndices.size}/${diff.rowDiffs.size} चयनित)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF0F2D6B)
                            )
                            Text(
                                text = "जिसे नहीं बदलना हो उसका ✔ टिक हटा दें",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier.clickable {
                                selectedIndices = if (allSelected) {
                                    emptySet()
                                } else {
                                    diff.rowDiffs.map { it.rowIndex }.toSet()
                                }
                            }
                        ) {
                            Text(
                                text = if (allSelected) "सभी हटाएँ" else "सभी चुनें",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    diff.rowDiffs.forEach { rowDiff ->
                        val isChecked = rowDiff.rowIndex in selectedIndices
                        val toggleRow = {
                            selectedIndices = if (isChecked) {
                                selectedIndices - rowDiff.rowIndex
                            } else {
                                selectedIndices + rowDiff.rowIndex
                            }
                        }
                        Surface(
                            color = if (isChecked) Color(0xFFFFFBEB) else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isChecked) 1.3.dp else 1.dp,
                                color = if (isChecked) Color(0xFFF59E0B) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { toggleRow() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { toggleRow() },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color(0xFF0F2D6B),
                                        uncheckedColor = Color(0xFF94A3B8),
                                        checkmarkColor = Color.White
                                    )
                                )
                                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rowDiff.rowLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = if (isChecked) Color(0xFF92400E) else Color(0xFF64748B),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Surface(
                                            color = if (isChecked) Color(0xFFDBEAFE) else Color(0xFFE2E8F0),
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            Text(
                                                text = if (isChecked) "अपडेट होगा" else "पुराना ही रहेगा",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isChecked) Color(0xFF1E40AF) else Color(0xFF475569),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    rowDiff.changes.forEach { ch ->
                                        Text(
                                            text = "• $ch",
                                            fontSize = 11.5.sp,
                                            color = if (isChecked) Color(0xFF334155) else Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (diff.sourceFromIfmsPdf) {
                        NoteCategoryCard(
                            title = "ध्यान दें",
                            icon = Icons.Default.Info,
                            bg = Color(0xFFEFF6FF),
                            border = Color(0xFFBFDBFE),
                            accent = Color(0xFF1D4ED8),
                            items = listOf("जिन महीनों का ✔ टिक आप हटा देंगे, उनका PDF वाला डेटा बिल्कुल नहीं बदलेगा।")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    OutlinedButton(
                        onClick = onKeepExisting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = if (diff.sourceFromIfmsPdf) "PDF डेटा रखें" else "रद्द करें",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = { onConfirmApply(selectedIndices) },
                        enabled = selectedIndices.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                        modifier = Modifier.weight(1.35f).height(48.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        val btnText = when {
                            selectedIndices.isEmpty() -> " कोई चयन नहीं"
                            allSelected -> " सभी (${selectedIndices.size}) लागू करें"
                            else -> " चयनित (${selectedIndices.size}) लागू करें"
                        }
                        Text(btnText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CompactCrossCheckNoteBanner(
    note: StructuredNoteData,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(note.isWarning) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.2.dp, if (note.isWarning) Color(0xFFFDBA74) else Color(0xFF86EFAC)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (note.isWarning) Color(0xFFFFF7ED) else Color(0xFFF0FDF4))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Surface(
                    color = if (note.isWarning) Color(0xFFF59E0B) else Color(0xFF16A34A),
                    shape = CircleShape,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (note.isWarning) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = if (note.isWarning) Color(0xFF9A3412) else Color(0xFF166534)
                    )
                    Text(
                        text = note.headline,
                        fontSize = 11.sp,
                        color = Color(0xFF334155)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle",
                    tint = Color(0xFF475569)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    StructuredNoteSections(note)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("नोट हटाएं (Dismiss)", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredNoteSections(note: StructuredNoteData) {
    if (note.warnings.isNotEmpty()) {
        NoteCategoryCard(
            title = "जाँच करने योग्य बिंदु (Warnings)",
            icon = Icons.Default.Warning,
            bg = Color(0xFFFFF7ED),
            border = Color(0xFFFDBA74),
            accent = Color(0xFFC2410C),
            items = note.warnings
        )
    }

    if (note.infoNotes.isNotEmpty()) {
        NoteCategoryCard(
            title = "विशेष / अरियर जानकारी",
            icon = Icons.Default.Info,
            bg = Color(0xFFEFF6FF),
            border = Color(0xFFBFDBFE),
            accent = Color(0xFF1D4ED8),
            items = note.infoNotes
        )
    }

    if (note.customItems.isNotEmpty()) {
        NoteCategoryCard(
            title = "Other Deduction में जोड़ी गई कटौतियाँ",
            icon = Icons.AutoMirrored.Filled.Label,
            bg = Color(0xFFF5F3FF),
            border = Color(0xFFDDD6FE),
            accent = Color(0xFF6D28D9),
            items = note.customItems
        )
    }

    if (note.missingFields.isNotEmpty()) {
        Surface(
            color = Color(0xFFFEFCE8),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFFDE047)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Color(0xFFA16207),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Master टैब में भरें (PDF में खाली थे):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF854D0E)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    note.missingFields.forEach { field ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFFACC15))
                        ) {
                            Text(
                                text = field,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF713F12),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCategoryCard(
    title: String,
    icon: ImageVector,
    bg: Color,
    border: Color,
    accent: Color,
    items: List<String>
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent)
            }
            Spacer(modifier = Modifier.height(4.dp))
            items.forEach { line ->
                Text(
                    text = "• $line",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = Color(0xFF1E293B)
                )
            }
        }
    }
}

@Composable
private fun NoteMetricPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(text = label, fontSize = 10.sp, color = fg.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            Text(text = value, fontSize = 12.sp, color = fg, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun CompareTotalRow(label: String, oldVal: String, newVal: String) {
    val changed = oldVal != newVal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = oldVal, fontSize = 12.sp, color = Color(0xFF64748B))
            Text(text = "  →  ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (changed) Color(0xFFC00000) else Color(0xFF16A34A))
            Text(
                text = newVal,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (changed) Color(0xFFC00000) else Color(0xFF16A34A)
            )
        }
    }
}
