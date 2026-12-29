package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.Ga55aHeadings
import com.rajtax.calculator.model.Ga55aRow

private enum class Ga55aEditableColumn(
    val width: Dp,
    val headerLabel: (Ga55aHeadings) -> String,
    val headerShort: (Ga55aHeadings) -> String,
    val readLong: (Ga55aRow) -> Long = { 0L },
    val writeLong: (Ga55aRow, Long) -> Ga55aRow = { r, _ -> r },
    val isText: Boolean = false,
    val allowNegative: Boolean = false,
    val boldCell: Boolean = false
) {
    BASIC_PAY(92.dp, { "Basic Pay" }, { "Basic Pay" }, { it.basicPay }, { r, v -> r.copy(basicPay = v) }),
    DA(88.dp, { "D.A." }, { "D.A." }, { it.da }, { r, v -> r.copy(da = v) }),
    HRA(80.dp, { "H.R.A." }, { "H.R.A." }, { it.hra }, { r, v -> r.copy(hra = v) }),
    SPL_PAY(72.dp, { "Spl. Pay" }, { "Spl. Pay" }, { it.splPay }, { r, v -> r.copy(splPay = v) }),
    CCA(68.dp, { "CCA" }, { "CCA" }, { it.cca }, { r, v -> r.copy(cca = v) }),
    WASHING(76.dp, { "Washing\nAllow." }, { "Washing Allow." }, { it.washingAllow }, { r, v -> r.copy(washingAllow = v) }),
    ROP(68.dp, { "ROP" }, { "ROP (-ve allowed)" }, { it.rop }, { r, v -> r.copy(rop = v) }, allowNegative = true),
    BONUS(72.dp, { "BONUS" }, { "BONUS" }, { it.bonus }, { r, v -> r.copy(bonus = v) }),
    OTHER_ALLOW(90.dp, { it.otherAllowanceTitle }, { it.otherAllowanceTitle }, { it.otherAllowance }, { r, v -> r.copy(otherAllowance = v) }),
    GPF(84.dp, { "GPF /\n2004" }, { "GPF / GPF 2004" }, { it.gpf }, { r, v -> r.copy(gpf = v) }),
    GPF_LOAN(76.dp, { "GPF\nLoan" }, { "GPF LOAN" }, { it.gpfLoan }, { r, v -> r.copy(gpfLoan = v) }),
    SI(76.dp, { "SI" }, { "SI" }, { it.si }, { r, v -> r.copy(si = v) }),
    SI_LOAN(78.dp, { "SI Loan\n+ Int" }, { "SI LOAN + INT" }, { it.siLoanInt }, { r, v -> r.copy(siLoanInt = v) }),
    RGHS(70.dp, { "RGHS" }, { "RGHS" }, { it.rghs }, { r, v -> r.copy(rghs = v) }),
    LIC(74.dp, { "LIC" }, { "LIC" }, { it.lic }, { r, v -> r.copy(lic = v) }),
    GIS(80.dp, { "Group Ins.\nAcc." }, { "Group Ins. Acc." }, { it.groupInsurance }, { r, v -> r.copy(groupInsurance = v) }),
    TDS(90.dp, { "Income Tax\n/ TDS" }, { "Income Tax / TDS" }, { it.incomeTaxTds }, { r, v -> r.copy(incomeTaxTds = v) }, boldCell = true),
    HITKARI(72.dp, { "Hitkari\nNidhi" }, { "Hitkari Nidhi" }, { it.hitkariNidhi }, { r, v -> r.copy(hitkariNidhi = v) }),
    CM_CORONA(80.dp, { "CM Corona\nRelief" }, { "CM Corona Relief" }, { it.cmCoronaRelief }, { r, v -> r.copy(cmCoronaRelief = v) }),
    COOP(70.dp, { "Coop." }, { "Cooperative" }, { it.cooperative }, { r, v -> r.copy(cooperative = v) }),
    OTHER_DED(90.dp, { it.otherDeductionTitle }, { it.otherDeductionTitle }, { it.otherDeduction }, { r, v -> r.copy(otherDeduction = v) }),
    BILL_INFO(136.dp, { "Bill / TV\nNo - Date" }, { "Bill No. - Date / TV No. - Date" }, isText = true);

    companion object {
        val ALLOWANCES = listOf(BASIC_PAY, DA, HRA, SPL_PAY, CCA, WASHING, ROP, BONUS, OTHER_ALLOW)
        val DEDUCTIONS = listOf(GPF, GPF_LOAN, SI, SI_LOAN, RGHS, LIC, GIS, TDS, HITKARI, CM_CORONA, COOP, OTHER_DED)
    }
}

private data class CellEditTarget(
    val row: Ga55aRow,
    val column: Ga55aEditableColumn
)

@Composable
fun Ga55aScreen(
    rows: List<Ga55aRow>,
    headings: Ga55aHeadings,
    importNote: StructuredNoteData? = null,
    onDismissImportNote: () -> Unit = {},
    onUpdateRow: (Ga55aRow) -> Unit,
    onUpdateRowsBatch: (Map<Int, Ga55aRow>) -> Unit = { map -> map.values.forEach(onUpdateRow) },
    onUpdateBillInfos: (Map<Int, String>) -> Unit,
    onUpdateHeadings: (Ga55aHeadings) -> Unit
) {
    val fmt = IndianFormat::format
    var editingRow by remember { mutableStateOf<Ga55aRow?>(null) }
    var editingCell by remember { mutableStateOf<CellEditTarget?>(null) }
    var showCardView by rememberSaveable { mutableStateOf(false) }
    var showBulkTdsDialog by remember { mutableStateOf(false) }
    var showBulkGpfDialog by remember { mutableStateOf(false) }
    var showQuickBillDialog by remember { mutableStateOf(false) }
    var showHeadingsDialog by remember { mutableStateOf(false) }

    val firstRegularRow = remember(rows) { rows.firstOrNull { !it.isSpecialRow } ?: rows.firstOrNull() }

    val horizScroll = rememberScrollState()
    val vertScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showBulkTdsDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 12 माह TDS", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { showBulkGpfDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 12 माह GPF/2004", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showQuickBillDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Bill / TV No-Date", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { showHeadingsDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Other शीर्षक", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (importNote != null) {
            Spacer(modifier = Modifier.height(8.dp))
            CompactCrossCheckNoteBanner(
                note = importNote,
                onDismiss = onDismissImportNote
            )
        }
        val sumGross = remember(rows) { rows.sumOf { it.grossSalary } }
        val sumDed = remember(rows) { rows.sumOf { it.totalDeduction } }
        val sumNet = remember(rows) { rows.sumOf { it.netPayment } }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryChip("कुल Gross", "₹${fmt(sumGross)}", Color(0xFFECFDF5), Color(0xFF047857), Modifier.weight(1f))
            SummaryChip("कुल Deduction", "₹${fmt(sumDed)}", Color(0xFFEFF6FF), Color(0xFF1D4ED8), Modifier.weight(1f))
            SummaryChip("कुल Net", "₹${fmt(sumNet)}", Color(0xFFFFFBEB), Color(0xFFB45309), Modifier.weight(1f))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 2.dp)
        ) {
            Text(
                text = if (showCardView) {
                    "कार्ड पर पेंसिल दबाकर पूरा Row या किसी भी सेल को एडिट करें"
                } else {
                    "सेल/हेडर पर टैप कर 1 क्लिक में कई माह भरें • Month पर पूरा Row एडिट करें"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569),
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            Surface(
                color = Color(0xFFEFF6FF),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        color = if (!showCardView) Color(0xFF0F2D6B) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { showCardView = false }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.TableChart,
                                contentDescription = null,
                                tint = if (!showCardView) Color.White else Color(0xFF1E3A8A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                " तालिका",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!showCardView) Color.White else Color(0xFF1E3A8A)
                            )
                        }
                    }
                    Surface(
                        color = if (showCardView) Color(0xFF0F2D6B) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { showCardView = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.ViewAgenda,
                                contentDescription = null,
                                tint = if (showCardView) Color.White else Color(0xFF1E3A8A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                " कार्ड",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showCardView) Color.White else Color(0xFF1E3A8A)
                            )
                        }
                    }
                }
            }
        }

        if (showCardView) {
            Ga55aCardListView(
                rows = rows,
                headings = headings,
                fmt = fmt,
                onEditRow = { editingRow = it },
                modifier = Modifier.weight(1f)
            )
        } else Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            color = Color.White,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sticky Top Header Row (Fixed Top-Left Corner + Horizontally Synced Headers)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE3ECFA))
                ) {
                    Box(modifier = Modifier.background(Color(0xFFD6E4FA))) {
                        HeaderCell("Month", 114.dp)
                    }
                    Row(modifier = Modifier.horizontalScroll(horizScroll)) {
                        Ga55aEditableColumn.ALLOWANCES.forEach { col ->
                            val hdrColor = if (col == Ga55aEditableColumn.OTHER_ALLOW) Color(0xFF0066CC) else Color(0xFF002060)
                            HeaderCell(
                                text = col.headerLabel(headings),
                                width = col.width,
                                color = hdrColor,
                                onClick = firstRegularRow?.let { r -> { editingCell = CellEditTarget(r, col) } }
                            )
                        }
                        HeaderCell("Gross\nSalary", 100.dp, Color(0xFFC00000))
                        Ga55aEditableColumn.DEDUCTIONS.forEach { col ->
                            val hdrColor = if (col == Ga55aEditableColumn.OTHER_DED) Color(0xFF0066CC) else Color(0xFF002060)
                            HeaderCell(
                                text = col.headerLabel(headings),
                                width = col.width,
                                color = hdrColor,
                                onClick = firstRegularRow?.let { r -> { editingCell = CellEditTarget(r, col) } }
                            )
                        }
                        HeaderCell("Total\nDeduction", 96.dp)
                        HeaderCell("Net\nPayment", 100.dp, Color(0xFFC00000))
                        HeaderCell(
                            text = Ga55aEditableColumn.BILL_INFO.headerLabel(headings),
                            width = Ga55aEditableColumn.BILL_INFO.width,
                            onClick = firstRegularRow?.let { r -> { editingCell = CellEditTarget(r, Ga55aEditableColumn.BILL_INFO) } }
                        )
                    }
                }

                // Scrollable Body: Frozen Left Month Column + Synchronized Data Columns
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(vertScroll)
                ) {
                    // Frozen Left Column (Month / Special Row Labels + TOTAL)
                    Column {
                        rows.forEach { row ->
                            val displayLabel = resolveDisplayLabel(row, headings)
                            Box(
                                modifier = Modifier
                                    .background(if (row.isSpecialRow) Color(0xFFFFF8E6) else Color(0xFFF8FAFC))
                                    .clickable { editingRow = row }
                            ) {
                                DataCell(displayLabel, 114.dp, bold = true)
                            }
                        }
                        Box(modifier = Modifier.background(Color(0xFFE8EEF8))) {
                            DataCell("TOTAL", 114.dp, bold = true, color = Color(0xFFC00000))
                        }
                    }

                    // Horizontally Scrollable Data Columns
                    Column(modifier = Modifier.horizontalScroll(horizScroll)) {
                        rows.forEachIndexed { rIdx, row ->
                            val rowBg = when {
                                row.isSpecialRow -> Color(0xFFFFFBEB)
                                rIdx % 2 == 1 -> Color(0xFFF8FAFC)
                                else -> Color.White
                            }
                            Row(
                                modifier = Modifier.background(rowBg)
                            ) {
                                Ga55aEditableColumn.ALLOWANCES.forEach { col ->
                                    DataCell(
                                        text = fmt(col.readLong(row)),
                                        width = col.width,
                                        bold = col.boldCell,
                                        onClick = { editingCell = CellEditTarget(row, col) }
                                    )
                                }
                                DataCell(
                                    text = fmt(row.grossSalary),
                                    width = 100.dp,
                                    bold = true,
                                    color = Color(0xFFC00000),
                                    onClick = { editingRow = row }
                                )
                                Ga55aEditableColumn.DEDUCTIONS.forEach { col ->
                                    DataCell(
                                        text = fmt(col.readLong(row)),
                                        width = col.width,
                                        bold = col.boldCell,
                                        onClick = { editingCell = CellEditTarget(row, col) }
                                    )
                                }
                                DataCell(
                                    text = fmt(row.totalDeduction),
                                    width = 96.dp,
                                    bold = true,
                                    onClick = { editingRow = row }
                                )
                                DataCell(
                                    text = fmt(row.netPayment),
                                    width = 100.dp,
                                    bold = true,
                                    color = Color(0xFFC00000),
                                    onClick = { editingRow = row }
                                )
                                DataCell(
                                    text = row.billInfo,
                                    width = Ga55aEditableColumn.BILL_INFO.width,
                                    onClick = { editingCell = CellEditTarget(row, Ga55aEditableColumn.BILL_INFO) }
                                )
                            }
                        }

                        // Total Row
                        Row(modifier = Modifier.background(Color(0xFFF3F6FA))) {
                            Ga55aEditableColumn.ALLOWANCES.forEach { col ->
                                DataCell(fmt(rows.sumOf { col.readLong(it) }), col.width, bold = true)
                            }
                            DataCell(fmt(rows.sumOf { it.grossSalary }), 100.dp, bold = true, color = Color(0xFFC00000))
                            Ga55aEditableColumn.DEDUCTIONS.forEach { col ->
                                DataCell(fmt(rows.sumOf { col.readLong(it) }), col.width, bold = true)
                            }
                            DataCell(fmt(rows.sumOf { it.totalDeduction }), 96.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.netPayment }), 100.dp, bold = true, color = Color(0xFFC00000))
                            DataCell("", Ga55aEditableColumn.BILL_INFO.width)
                        }
                    }
                }
            }
        }
    }

    editingCell?.let { target ->
        EditCellDialog(
            target = target,
            rows = rows,
            headings = headings,
            onDismiss = { editingCell = null },
            onApplySingle = { updated ->
                onUpdateRow(updated)
                editingCell = null
            },
            onApplyBatch = { updatedMap ->
                onUpdateRowsBatch(updatedMap)
                editingCell = null
            },
            onSwitchToFullRow = {
                editingCell = null
                editingRow = target.row
            }
        )
    }

    editingRow?.let { row ->
        EditRowDialog(
            row = row,
            headings = headings,
            onDismiss = { editingRow = null },
            onSave = {
                onUpdateRow(it)
                editingRow = null
            }
        )
    }

    if (showBulkTdsDialog) {
        var tdsValue by remember(showBulkTdsDialog) { mutableStateOf(firstRegularRow?.incomeTaxTds ?: 0L) }
        AlertDialog(
            onDismissRequest = { showBulkTdsDialog = false },
            title = { Text("12 माह (Mar-Feb) में समान TDS भरें") },
            text = {
                NumberInputField("मासिक Income Tax / TDS (₹)", tdsValue, { tdsValue = it })
            },
            confirmButton = {
                Button(onClick = {
                    val updates = rows.filter { !it.isSpecialRow }.associate {
                        it.rowIndex to it.copy(incomeTaxTds = tdsValue)
                    }
                    onUpdateRowsBatch(updates)
                    showBulkTdsDialog = false
                }) { Text("Apply All") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkTdsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkGpfDialog) {
        var gpfValue by remember(showBulkGpfDialog) { mutableStateOf(firstRegularRow?.gpf ?: 0L) }
        AlertDialog(
            onDismissRequest = { showBulkGpfDialog = false },
            title = { Text("12 माह (Mar-Feb) में समान GPF/GPF 2004 भरें") },
            text = {
                NumberInputField("मासिक GPF / GPF 2004 (₹)", gpfValue, { gpfValue = it })
            },
            confirmButton = {
                Button(onClick = {
                    val updates = rows.filter { !it.isSpecialRow }.associate {
                        it.rowIndex to it.copy(gpf = gpfValue)
                    }
                    onUpdateRowsBatch(updates)
                    showBulkGpfDialog = false
                }) { Text("Apply All") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkGpfDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showQuickBillDialog) {
        QuickBillTvDialog(
            rows = rows,
            headings = headings,
            onDismiss = { showQuickBillDialog = false },
            onSaveAll = { updatedMap ->
                onUpdateBillInfos(updatedMap)
                showQuickBillDialog = false
            }
        )
    }

    if (showHeadingsDialog) {
        var h by remember { mutableStateOf(headings) }
        AlertDialog(
            onDismissRequest = { showHeadingsDialog = false },
            title = { Text("Unlocked शीर्षक बदलें") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TextInputField("Other Allowance Heading", h.otherAllowanceTitle, { h = h.copy(otherAllowanceTitle = it) })
                    TextInputField("Other Deduction Heading", h.otherDeductionTitle, { h = h.copy(otherDeductionTitle = it) })
                    TextInputField("Bonus Row Heading", h.bonusTitle, { h = h.copy(bonusTitle = it) })
                    TextInputField("Surrender Arrear Heading", h.surrenderArrearTitle, { h = h.copy(surrenderArrearTitle = it) })
                    TextInputField("Salary Arrear Heading", h.salaryArrearTitle, { h = h.copy(salaryArrearTitle = it) })
                    TextInputField("Other 1 Row Heading", h.other1Title, { h = h.copy(other1Title = it) })
                    TextInputField("Other 2 Row Heading", h.other2Title, { h = h.copy(other2Title = it) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateHeadings(h)
                    showHeadingsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showHeadingsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun resolveDisplayLabel(row: Ga55aRow, headings: Ga55aHeadings): String {
    return when (row.rowIndex) {
        15 -> headings.bonusTitle
        16 -> headings.surrenderArrearTitle
        17 -> headings.salaryArrearTitle
        18 -> headings.other1Title
        19 -> headings.other2Title
        else -> row.label
    }.replace("\n", " ")
}

@Composable
private fun Ga55aCardListView(
    rows: List<Ga55aRow>,
    headings: Ga55aHeadings,
    fmt: (Long) -> String,
    onEditRow: (Ga55aRow) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRows = remember(rows) {
        rows.filter { !it.isSpecialRow || it.grossSalary > 0L || it.totalDeduction > 0L }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp)
    ) {
        activeRows.forEach { row ->
            val label = resolveDisplayLabel(row, headings)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (row.isSpecialRow) Color(0xFFFFFBF0) else Color.White
                ),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditRow(row) }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.6.dp, Color(0xFFCBD5E1))
                            ) {
                                Text(
                                    text = if (row.isSpecialRow) "Special Bill" else "Regular Salary",
                                    fontSize = 10.sp,
                                    color = Color(0xFF334155),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onEditRow(row) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Row",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Basic: ₹${fmt(row.basicPay)}", fontSize = 11.5.sp, color = Color(0xFF475569))
                        Text("DA: ₹${fmt(row.da)}", fontSize = 11.5.sp, color = Color(0xFF475569))
                        Text("HRA: ₹${fmt(row.hra)}", fontSize = 11.5.sp, color = Color(0xFF475569))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Gross: ₹${fmt(row.grossSalary)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Text("Ded: ₹${fmt(row.totalDeduction)}", fontSize = 11.5.sp, color = Color(0xFF334155))
                        Text("Net: ₹${fmt(row.netPayment)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ITax/TDS: ₹${fmt(row.incomeTaxTds)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                        if (row.billInfo.isNotBlank()) {
                            Text(
                                text = "Bill: ${row.billInfo}",
                                fontSize = 10.5.sp,
                                color = Color(0xFF1D4ED8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    val extras = buildList {
                        if (row.gpf > 0L) add("GPF: ₹${fmt(row.gpf)}")
                        if (row.si > 0L) add("SI: ₹${fmt(row.si)}")
                        if (row.siLoanInt > 0L) add("SI Loan: ₹${fmt(row.siLoanInt)}")
                        if (row.rghs > 0L) add("RGHS: ₹${fmt(row.rghs)}")
                        if (row.otherDeduction > 0L) add("Other Ded: ₹${fmt(row.otherDeduction)}")
                    }
                    if (extras.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(extras.joinToString("  •  "), fontSize = 10.5.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    text: String,
    width: Dp,
    color: Color = Color(0xFF002060),
    onClick: (() -> Unit)? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(58.dp)
            .border(0.5.dp, Color.Gray)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DataCell(
    text: String,
    width: Dp,
    bold: Boolean = false,
    color: Color = Color(0xFF002060),
    onClick: (() -> Unit)? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(44.dp)
            .border(0.5.dp, Color.LightGray)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EditCellDialog(
    target: CellEditTarget,
    rows: List<Ga55aRow>,
    headings: Ga55aHeadings,
    onDismiss: () -> Unit,
    onApplySingle: (Ga55aRow) -> Unit,
    onApplyBatch: (Map<Int, Ga55aRow>) -> Unit,
    onSwitchToFullRow: () -> Unit
) {
    val col = target.column
    val row = target.row
    val rowDisplay = resolveDisplayLabel(row, headings)
    val colTitle = col.headerShort(headings)

    var numVal by remember(target) { mutableStateOf(if (col.isText) 0L else col.readLong(row)) }
    var textVal by remember(target) { mutableStateOf(if (col.isText) row.billInfo else "") }

    val applyToRow: (Ga55aRow) -> Ga55aRow = { r ->
        if (col.isText) r.copy(billInfo = textVal) else col.writeLong(r, numVal)
    }
    val regularRows = remember(rows) { rows.filter { !it.isSpecialRow } }
    val remainingRows = remember(rows, row) {
        if (row.isSpecialRow) emptyList()
        else rows.filter { !it.isSpecialRow && it.rowIndex >= row.rowIndex }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0F2D6B), Color(0xFF2563EB))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = colTitle,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "चयनित पंक्ति: $rowDisplay • एक क्लिक में कई माह भरें",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    if (col.isText) {
                        TextInputField(colTitle, textVal, { textVal = it })
                    } else {
                        NumberInputField(
                            label = "$colTitle (₹)",
                            value = numVal,
                            onValueChange = { numVal = it },
                            allowNegative = col.allowNegative
                        )
                    }

                    Button(
                        onClick = { onApplySingle(applyToRow(row)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("केवल $rowDisplay में भरें", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }

                    if (!row.isSpecialRow && remainingRows.size in 2..11) {
                        val lastLabel = remainingRows.lastOrNull()?.let { resolveDisplayLabel(it, headings) } ?: "Feb"
                        FilledTonalButton(
                            onClick = {
                                onApplyBatch(remainingRows.associate { it.rowIndex to applyToRow(it) })
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$rowDisplay से $lastLabel तक (${remainingRows.size} माह) भरें",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onApplyBatch(regularRows.associate { it.rowIndex to applyToRow(it) })
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "सभी 12 नियमित माह (Mar → Feb) में भरें",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onSwitchToFullRow) {
                            Text("पूरा $rowDisplay Row एडिट करें", fontSize = 11.5.sp)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("रद्द करें", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditRowDialog(
    row: Ga55aRow,
    headings: Ga55aHeadings,
    onDismiss: () -> Unit,
    onSave: (Ga55aRow) -> Unit
) {
    var draft by remember(row) { mutableStateOf(row) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit: ${row.label.replace("\n", " ")}") },
        text = {
            Column(modifier = Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "Gross: ₹${IndianFormat.format(draft.grossSalary)} | Ded: ₹${IndianFormat.format(draft.totalDeduction)} | Net: ₹${IndianFormat.format(draft.netPayment)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                NumberInputField("Basic Pay", draft.basicPay, { draft = draft.copy(basicPay = it) })
                NumberInputField("D.A.", draft.da, { draft = draft.copy(da = it) })
                NumberInputField("H.R.A.", draft.hra, { draft = draft.copy(hra = it) })
                NumberInputField("Spl. Pay", draft.splPay, { draft = draft.copy(splPay = it) })
                NumberInputField("CCA", draft.cca, { draft = draft.copy(cca = it) })
                NumberInputField("Washing Allow.", draft.washingAllow, { draft = draft.copy(washingAllow = it) })
                NumberInputField("ROP (-ve allowed)", draft.rop, { draft = draft.copy(rop = it) }, allowNegative = true)
                NumberInputField("BONUS", draft.bonus, { draft = draft.copy(bonus = it) })
                NumberInputField(headings.otherAllowanceTitle, draft.otherAllowance, { draft = draft.copy(otherAllowance = it) })

                NumberInputField("GPF / GPF 2004", draft.gpf, { draft = draft.copy(gpf = it) })
                NumberInputField("GPF LOAN", draft.gpfLoan, { draft = draft.copy(gpfLoan = it) })
                NumberInputField("SI", draft.si, { draft = draft.copy(si = it) })
                NumberInputField("SI LOAN + INT", draft.siLoanInt, { draft = draft.copy(siLoanInt = it) })
                NumberInputField("RGHS", draft.rghs, { draft = draft.copy(rghs = it) })
                NumberInputField("LIC", draft.lic, { draft = draft.copy(lic = it) })
                NumberInputField("Group Insurance Accidental", draft.groupInsurance, { draft = draft.copy(groupInsurance = it) })
                NumberInputField("Income Tax / TDS", draft.incomeTaxTds, { draft = draft.copy(incomeTaxTds = it) })
                NumberInputField("Hitkari Nidhi", draft.hitkariNidhi, { draft = draft.copy(hitkariNidhi = it) })
                NumberInputField("CM Corona Relief", draft.cmCoronaRelief, { draft = draft.copy(cmCoronaRelief = it) })
                NumberInputField("Cooperative", draft.cooperative, { draft = draft.copy(cooperative = it) })
                NumberInputField(headings.otherDeductionTitle, draft.otherDeduction, { draft = draft.copy(otherDeduction = it) })
                TextInputField("Bill No. - Date / TV No. - Date", draft.billInfo, { draft = draft.copy(billInfo = it) })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Save Row") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickBillTvDialog(
    rows: List<Ga55aRow>,
    headings: Ga55aHeadings,
    onDismiss: () -> Unit,
    onSaveAll: (Map<Int, String>) -> Unit
) {
    val billMap = remember(rows) {
        mutableStateMapOf<Int, String>().apply {
            rows.forEach { put(it.rowIndex, it.billInfo) }
        }
    }
    var templateText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bill / TV No. & Date (एक साथ भरें)") },
        text = {
            Column(modifier = Modifier.height(450.dp).verticalScroll(rememberScrollState())) {
                Text(
                    text = "सभी महीनों का विवरण यहीं भरें या ऊपर वाले टेम्पलेट से खाली महीनों में कॉपी करें:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = templateText,
                    onValueChange = { templateText = it },
                    label = { Text("कॉमन फॉर्मेट (उदा: Bill 124 Dt 01/04/26 / TV 450)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (templateText.isNotBlank()) {
                                rows.filter { !it.isSpecialRow }.forEach { r ->
                                    if (billMap[r.rowIndex].isNullOrBlank()) {
                                        billMap[r.rowIndex] = templateText
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("खाली 12 माह में भरें", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = {
                            rows.filter { !it.isSpecialRow }.forEach { r ->
                                billMap[r.rowIndex] = templateText
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("सभी 12 माह में भरें", fontSize = 11.sp) }
                }

                Spacer(modifier = Modifier.height(8.dp))

                rows.forEachIndexed { idx, r ->
                    val displayLabel = resolveDisplayLabel(r, headings)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        OutlinedTextField(
                            value = billMap[r.rowIndex] ?: "",
                            onValueChange = { billMap[r.rowIndex] = it },
                            label = { Text(displayLabel, fontSize = 11.sp) },
                            placeholder = { Text("Bill No - Dt / TV No - Dt", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    val prevIndex = rows[idx - 1].rowIndex
                                    billMap[r.rowIndex] = billMap[prevIndex] ?: ""
                                }
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "ऊपर जैसा भरें"
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSaveAll(billMap.toMap()) }) {
                Text("Save All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
        ) {
            Text(text = label, fontSize = 9.5.sp, color = fg.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            Text(text = value, fontSize = 11.5.sp, color = fg, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
