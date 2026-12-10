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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.model.Ga55aHeadings
import com.rajtax.calculator.model.Ga55aRow

@Composable
fun Ga55aScreen(
    rows: List<Ga55aRow>,
    headings: Ga55aHeadings,
    importNote: StructuredNoteData? = null,
    onDismissImportNote: () -> Unit = {},
    onUpdateRow: (Ga55aRow) -> Unit,
    onUpdateBillInfos: (Map<Int, String>) -> Unit,
    onUpdateHeadings: (Ga55aHeadings) -> Unit
) {
    val fmt = IndianFormat::format
    var editingRow by remember { mutableStateOf<Ga55aRow?>(null) }
    var showBulkTdsDialog by remember { mutableStateOf(false) }
    var showBulkGpfDialog by remember { mutableStateOf(false) }
    var showQuickBillDialog by remember { mutableStateOf(false) }
    var showHeadingsDialog by remember { mutableStateOf(false) }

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
        Text(
            text = "किसी भी पंक्ति (Row) पर टैप करके एडिट करें • ऊपर-नीचे व दाएँ-बाएँ स्क्रॉल करें",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF475569),
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
        )

        Surface(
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
                        HeaderCell("Basic Pay", 92.dp)
                        HeaderCell("D.A.", 88.dp)
                        HeaderCell("H.R.A.", 80.dp)
                        HeaderCell("Spl. Pay", 72.dp)
                        HeaderCell("CCA", 68.dp)
                        HeaderCell("Washing\nAllow.", 76.dp)
                        HeaderCell("ROP", 68.dp)
                        HeaderCell("BONUS", 72.dp)
                        HeaderCell(headings.otherAllowanceTitle, 90.dp, Color(0xFF0066CC))
                        HeaderCell("Gross\nSalary", 100.dp, Color(0xFFC00000))
                        HeaderCell("GPF /\n2004", 84.dp)
                        HeaderCell("GPF\nLoan", 76.dp)
                        HeaderCell("SI", 76.dp)
                        HeaderCell("SI Loan\n+ Int", 78.dp)
                        HeaderCell("RGHS", 70.dp)
                        HeaderCell("LIC", 74.dp)
                        HeaderCell("Group Ins.\nAcc.", 80.dp)
                        HeaderCell("Income Tax\n/ TDS", 90.dp)
                        HeaderCell("Hitkari\nNidhi", 72.dp)
                        HeaderCell("CM Corona\nRelief", 80.dp)
                        HeaderCell("Coop.", 70.dp)
                        HeaderCell(headings.otherDeductionTitle, 90.dp, Color(0xFF0066CC))
                        HeaderCell("Total\nDeduction", 96.dp)
                        HeaderCell("Net\nPayment", 100.dp, Color(0xFFC00000))
                        HeaderCell("Bill / TV\nNo - Date", 136.dp)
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
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .background(if (row.isSpecialRow) Color(0xFFFFFBF0) else Color.White)
                                    .clickable { editingRow = row }
                            ) {
                                DataCell(fmt(row.basicPay), 92.dp)
                                DataCell(fmt(row.da), 88.dp)
                                DataCell(fmt(row.hra), 80.dp)
                                DataCell(fmt(row.splPay), 72.dp)
                                DataCell(fmt(row.cca), 68.dp)
                                DataCell(fmt(row.washingAllow), 76.dp)
                                DataCell(fmt(row.rop), 68.dp)
                                DataCell(fmt(row.bonus), 72.dp)
                                DataCell(fmt(row.otherAllowance), 90.dp)
                                DataCell(fmt(row.grossSalary), 100.dp, bold = true, color = Color(0xFFC00000))
                                DataCell(fmt(row.gpf), 84.dp)
                                DataCell(fmt(row.gpfLoan), 76.dp)
                                DataCell(fmt(row.si), 76.dp)
                                DataCell(fmt(row.siLoanInt), 78.dp)
                                DataCell(fmt(row.rghs), 70.dp)
                                DataCell(fmt(row.lic), 74.dp)
                                DataCell(fmt(row.groupInsurance), 80.dp)
                                DataCell(fmt(row.incomeTaxTds), 90.dp, bold = true)
                                DataCell(fmt(row.hitkariNidhi), 72.dp)
                                DataCell(fmt(row.cmCoronaRelief), 80.dp)
                                DataCell(fmt(row.cooperative), 70.dp)
                                DataCell(fmt(row.otherDeduction), 90.dp)
                                DataCell(fmt(row.totalDeduction), 96.dp, bold = true)
                                DataCell(fmt(row.netPayment), 100.dp, bold = true, color = Color(0xFFC00000))
                                DataCell(row.billInfo, 136.dp)
                            }
                        }

                        // Total Row
                        Row(modifier = Modifier.background(Color(0xFFF3F6FA))) {
                            DataCell(fmt(rows.sumOf { it.basicPay }), 92.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.da }), 88.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.hra }), 80.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.splPay }), 72.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.cca }), 68.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.washingAllow }), 76.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.rop }), 68.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.bonus }), 72.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.otherAllowance }), 90.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.grossSalary }), 100.dp, bold = true, color = Color(0xFFC00000))
                            DataCell(fmt(rows.sumOf { it.gpf }), 84.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.gpfLoan }), 76.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.si }), 76.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.siLoanInt }), 78.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.rghs }), 70.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.lic }), 74.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.groupInsurance }), 80.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.incomeTaxTds }), 90.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.hitkariNidhi }), 72.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.cmCoronaRelief }), 80.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.cooperative }), 70.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.otherDeduction }), 90.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.totalDeduction }), 96.dp, bold = true)
                            DataCell(fmt(rows.sumOf { it.netPayment }), 100.dp, bold = true, color = Color(0xFFC00000))
                            DataCell("", 136.dp)
                        }
                    }
                }
            }
        }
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
        var tdsValue by remember { mutableStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showBulkTdsDialog = false },
            title = { Text("12 माह (Mar-Feb) में समान TDS भरें") },
            text = {
                NumberInputField("मासिक Income Tax / TDS (₹)", tdsValue, { tdsValue = it })
            },
            confirmButton = {
                Button(onClick = {
                    rows.filter { !it.isSpecialRow }.forEach {
                        onUpdateRow(it.copy(incomeTaxTds = tdsValue))
                    }
                    showBulkTdsDialog = false
                }) { Text("Apply All") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkTdsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkGpfDialog) {
        var gpfValue by remember { mutableStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showBulkGpfDialog = false },
            title = { Text("12 माह (Mar-Feb) में समान GPF/GPF 2004 भरें") },
            text = {
                NumberInputField("मासिक GPF / GPF 2004 (₹)", gpfValue, { gpfValue = it })
            },
            confirmButton = {
                Button(onClick = {
                    rows.filter { !it.isSpecialRow }.forEach {
                        onUpdateRow(it.copy(gpf = gpfValue))
                    }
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
private fun HeaderCell(text: String, width: Dp, color: Color = Color(0xFF002060)) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(58.dp)
            .border(0.5.dp, Color.Gray)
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
    color: Color = Color(0xFF002060)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(44.dp)
            .border(0.5.dp, Color.LightGray)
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
