package com.rajtax.calculator

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rajtax.calculator.print.PdfReportGenerator
import com.rajtax.calculator.print.ReportPrinter
import com.rajtax.calculator.ui.TaxCalculatorViewModel
import com.rajtax.calculator.ui.screens.EmployeeListScreen
import com.rajtax.calculator.ui.screens.Ga55aScreen
import com.rajtax.calculator.ui.screens.IncomeDeductionScreen
import com.rajtax.calculator.ui.screens.MasterDataScreen
import com.rajtax.calculator.ui.screens.TaxPreviewScreen

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val vm: TaxCalculatorViewModel = viewModel()
                val context = LocalContext.current
                val profiles by vm.profiles.collectAsState()
                val currentBundle by vm.currentBundle.collectAsState()
                val taxResult by vm.taxResult.collectAsState()
                var selectedTab by remember { mutableIntStateOf(0) }

                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let {
                        runCatching {
                            context.contentResolver.openOutputStream(it)?.use { os ->
                                os.write(vm.exportAllBackupJson().toByteArray(Charsets.UTF_8))
                            }
                        }.onSuccess {
                            Toast.makeText(context, "Backup saved!", Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val importLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        runCatching {
                            val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() }
                            if (!text.isNullOrBlank()) vm.importBackupJson(text)
                        }.onSuccess {
                            Toast.makeText(context, "Backup restored!", Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val savePdfLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/pdf")
                ) { uri ->
                    val b = currentBundle
                    val t = taxResult
                    if (uri != null && b != null && t != null) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { os ->
                                PdfReportGenerator.writeCombinedPdf(b, t, os)
                            }
                        }.onSuccess {
                            Toast.makeText(context, "PDF saved successfully!", Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "PDF save failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val tabs = listOf("Employees", "Master", "GA55A", "Deductions", "Tax & Print")

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text("आयकर गणना प्रपत्र 2026-27", style = MaterialTheme.typography.titleMedium)
                                    currentBundle?.let {
                                        Text(
                                            it.master.employeeName.ifBlank { "New Employee" },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                ) { padding ->
                    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                            tabs.forEachIndexed { idx, title ->
                                Tab(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    text = { Text(title) }
                                )
                            }
                        }

                        val bundle = currentBundle
                        when (selectedTab) {
                            0 -> EmployeeListScreen(
                                profiles = profiles,
                                selectedId = bundle?.id,
                                onSelect = {
                                    vm.selectBundle(it)
                                    selectedTab = 1
                                },
                                onCreateNew = {
                                    vm.createNewEmployee()
                                    selectedTab = 1
                                },
                                onDuplicate = { vm.duplicateEmployee(it) },
                                onDelete = { vm.deleteEmployee(it) },
                                onExportJson = { exportLauncher.launch("RajTaxCalc_Backup_2026_27.json") },
                                onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                            )

                            1 -> if (bundle != null) {
                                MasterDataScreen(
                                    master = bundle.master,
                                    onUpdate = { m, regen -> vm.updateMaster(m, regen) },
                                    onAutoFillAndGoToGa55a = { selectedTab = 2 }
                                )
                            } else EmptySelectionPrompt()

                            2 -> if (bundle != null) {
                                Ga55aScreen(
                                    rows = bundle.rows,
                                    headings = bundle.headings,
                                    onUpdateRow = { vm.updateGa55aRow(it) },
                                    onUpdateHeadings = { vm.updateHeadings(it) }
                                )
                            } else EmptySelectionPrompt()

                            3 -> if (bundle != null) {
                                IncomeDeductionScreen(
                                    inputs = bundle.deductions,
                                    onUpdate = { vm.updateDeductions(it) }
                                )
                            } else EmptySelectionPrompt()

                            4 -> if (bundle != null && taxResult != null) {
                                TaxPreviewScreen(
                                    bundle = bundle,
                                    tax = taxResult!!,
                                    onOpenCombinedPdf = {
                                        ReportPrinter.openOrShareCombinedPdf(
                                            this@MainActivity, bundle, taxResult!!, share = false
                                        )
                                    },
                                    onSaveCombinedPdf = {
                                        val safeName = bundle.master.employeeName
                                            .ifBlank { "Employee" }
                                            .replace(Regex("[^A-Za-z0-9_]"), "_")
                                        savePdfLauncher.launch("GA55A_Tax_${safeName}_2026_27.pdf")
                                    },
                                    onShareCombinedPdf = {
                                        ReportPrinter.openOrShareCombinedPdf(
                                            this@MainActivity, bundle, taxResult!!, share = true
                                        )
                                    },
                                    onPrintGa55a = {
                                        ReportPrinter.printGa55a(this@MainActivity, bundle)
                                    },
                                    onPrintTaxSheet = {
                                        ReportPrinter.printTaxNewRegime(this@MainActivity, bundle, taxResult!!)
                                    }
                                )
                            } else EmptySelectionPrompt()
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun EmptySelectionPrompt() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("कृपया पहले 'Employees' टैब से कोई कर्मचारी चुनें या नया जोड़ें।")
    }
}
