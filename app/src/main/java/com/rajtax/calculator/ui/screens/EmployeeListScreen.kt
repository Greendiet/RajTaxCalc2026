package com.rajtax.calculator.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.SelectedTaxRegime
import kotlin.math.abs

@Composable
fun EmployeeListScreen(
    profiles: List<EmployeeProfileBundle>,
    selectedId: Long?,
    config: BudgetConfig = BudgetConfig.default(),
    onSelect: (EmployeeProfileBundle) -> Unit,
    onCreateNew: () -> Unit,
    onImportIfmsPdf: () -> Unit,
    onDuplicate: (EmployeeProfileBundle) -> Unit,
    onDelete: (EmployeeProfileBundle) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<EmployeeProfileBundle?>(null) }

    val filtered = remember(profiles, search) {
        if (search.isBlank()) profiles
        else profiles.filter {
            it.master.employeeName.contains(search, ignoreCase = true) ||
                it.master.pan.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("नया कार्मिक (New)", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            GradientActionButton(
                text = "IFMS 3.0 GA55A PDF से Auto-Fill करें",
                subtitle = "PDF अपलोड करें • 10 सेकंड में पूरी शीट व टैक्स तैयार",
                icon = Icons.Default.UploadFile,
                onClick = onImportIfmsPdf,
                gradientColors = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981))
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Text(" Backup JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = onImportJson,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Text(" Restore JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${profiles.size}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF0F2D6B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("नाम या PAN से खोजें (Search)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = CircleShape,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.People,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (search.isNotBlank()) "कोई मेल खाने वाला कार्मिक नहीं मिला" else "अभी कोई कार्मिक जोड़ा नहीं गया है",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = if (search.isNotBlank()) "सर्च शब्द बदलकर दोबारा देखें" else "ऊपर से GA55A PDF अपलोड करें या नीचे 'नया कार्मिक' दबाएँ",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            } else LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filtered, key = { it.id }) { bundle ->
                    val cmp = remember(bundle, config) {
                        TaxCalculationEngine.calculateComparison(bundle.rows, bundle.deductions, config)
                    }
                    val isOld = cmp.selectedRegime == SelectedTaxRegime.OLD
                    val activeGross = if (isOld) cmp.oldRegime.grossSalary else cmp.newRegime.row2GrossSalary
                    val activeLiability = if (isOld) cmp.oldLiability else cmp.newLiability
                    val activePayable = if (isOld) cmp.oldRegime.payableOrRefundable else cmp.newRegime.payableOrRefundable
                    val isSelected = bundle.id == selectedId
                    val name = bundle.master.employeeName.ifBlank { "Unnamed Employee" }
                    val initials = name.split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "EM" }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFFF0F5FF) else Color.White
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(bundle) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = if (isSelected) {
                                                    listOf(Color(0xFF0B1E4B), Color(0xFF2563EB))
                                                } else {
                                                    listOf(Color(0xFF475569), Color(0xFF64748B))
                                                }
                                            )
                                        )
                                ) {
                                    Text(
                                        text = initials,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = Color(0xFF2563EB),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Surface(
                                            color = if (isOld) Color(0xFFFEF3C7) else Color(0xFFEFF6FF),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (isOld) Color(0xFFF59E0B) else Color(0xFF93C5FD)
                                            )
                                        ) {
                                            Text(
                                                text = if (isOld) "Old" else "New",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isOld) Color(0xFF92400E) else Color(0xFF1E40AF),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${bundle.master.employeePost.ifBlank { "Employee" }} (${bundle.master.payLevel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF475569),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (bundle.master.pan.isNotBlank()) {
                                        Text(
                                            text = "PAN: ${bundle.master.pan}",
                                            fontSize = 10.5.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(onClick = { onDuplicate(bundle) }) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate",
                                        tint = Color(0xFF475569)
                                    )
                                }
                                IconButton(onClick = { pendingDelete = bundle }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = Color(0xFFDC2626)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val isPayable = activePayable > 0L
                            val isRefundable = activePayable < 0L
                            val statusLabel = when {
                                isPayable -> "Payable"
                                isRefundable -> "Refund"
                                else -> "Nil"
                            }
                            val statusValue = "₹${IndianFormat.format(abs(activePayable))}"
                            val statusBg = if (isPayable) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
                            val statusFg = if (isPayable) Color(0xFFB91C1C) else Color(0xFF047857)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MetricChip(
                                    label = "Gross",
                                    value = "₹${IndianFormat.format(activeGross)}",
                                    bg = Color(0xFFF1F5F9),
                                    fg = Color(0xFF0F2D6B),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricChip(
                                    label = "Tax (${if (isOld) "Old" else "New"})",
                                    value = "₹${IndianFormat.format(activeLiability)}",
                                    bg = Color(0xFFEFF6FF),
                                    fg = Color(0xFF1D4ED8),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricChip(
                                    label = statusLabel,
                                    value = statusValue,
                                    bg = statusBg,
                                    fg = statusFg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Employee?") },
            text = { Text("क्या आप '${target.master.employeeName}' का डेटा हटाना चाहते हैं?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFC00000)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Text(text = label, fontSize = 10.sp, color = fg.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
            Text(text = value, fontSize = 11.5.sp, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}
