package com.rajtax.calculator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine

@Composable
fun EmployeeListScreen(
    profiles: List<EmployeeProfileBundle>,
    selectedId: Long?,
    onSelect: (EmployeeProfileBundle) -> Unit,
    onCreateNew: () -> Unit,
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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("नया कार्मिक (New)") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Text(" Backup JSON", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                    Text(" Restore JSON", modifier = Modifier.padding(start = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("नाम या PAN से खोजें (Search)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { bundle ->
                    val tax = remember(bundle) {
                        TaxCalculationEngine.calculateTaxNewRegime(bundle.rows, bundle.deductions)
                    }
                    val isSelected = bundle.id == selectedId
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(bundle) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bundle.master.employeeName.ifBlank { "Unnamed Employee" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${bundle.master.employeePost} (${bundle.master.payLevel}) • PAN: ${bundle.master.pan}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Gross: ₹${IndianFormat.format(tax.row2GrossSalary)} | Tax Liability: ₹${IndianFormat.format(tax.row31TotalTaxLiability)} | Net Payable: ₹${IndianFormat.format(tax.payableOrRefundable)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDuplicate(bundle) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate")
                            }
                            IconButton(onClick = { pendingDelete = bundle }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete")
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
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}
