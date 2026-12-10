package com.rajtax.calculator

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.print.PdfReportGenerator
import com.rajtax.calculator.print.ReportPrinter
import com.rajtax.calculator.ui.TaxCalculatorViewModel
import com.rajtax.calculator.ui.screens.EmployeeListScreen
import com.rajtax.calculator.ui.screens.Ga55aScreen
import com.rajtax.calculator.ui.screens.IncomeDeductionScreen
import com.rajtax.calculator.ui.screens.MasterDataScreen
import com.rajtax.calculator.ui.screens.TaxPreviewScreen
import com.rajtax.calculator.ui.screens.WelcomeCreatorDialog
import com.rajtax.calculator.ui.theme.RajTaxTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RajTaxTheme {
                val vm: TaxCalculatorViewModel = viewModel()
                val context = LocalContext.current
                val profiles by vm.profiles.collectAsState()
                val currentBundle by vm.currentBundle.collectAsState()
                val taxResult by vm.taxResult.collectAsState()
                val tabs = listOf("Employees", "Master", "GA55A", "Deductions", "Tax & Print")
                val pagerState = rememberPagerState(pageCount = { tabs.size })
                val coroutineScope = rememberCoroutineScope()
                val tabHistory = remember { mutableStateListOf(0) }
                var popInProgress by remember { mutableStateOf(false) }
                var showWelcomeDialog by rememberSaveable { mutableStateOf(true) }

                LaunchedEffect(pagerState.settledPage) {
                    val page = pagerState.settledPage
                    if (popInProgress) {
                        popInProgress = false
                    } else if (tabHistory.lastOrNull() != page) {
                        tabHistory.add(page)
                    }
                }

                BackHandler(enabled = pagerState.currentPage != 0 || tabHistory.size > 1) {
                    val prevPage = if (tabHistory.size > 1) {
                        tabHistory.removeAt(tabHistory.lastIndex)
                        tabHistory.last()
                    } else {
                        0
                    }
                    popInProgress = true
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(prevPage)
                    }
                }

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
                    val b = vm.currentBundle.value
                    val t = vm.taxResult.value
                    if (uri != null && b != null && t != null) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri, "wt")?.use { os ->
                                PdfReportGenerator.writeCombinedPdf(b, t, os)
                            }
                        }.onSuccess {
                            Toast.makeText(context, "PDF saved successfully!", Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "PDF save failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        "आयकर गणना प्रपत्र 2026-27",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    currentBundle?.let {
                                        Text(
                                            it.master.employeeName.ifBlank { "New Employee" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(onClick = { showWelcomeDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "About Creator",
                                        tint = Color.White
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                titleContentColor = Color.White
                            )
                        )
                    },
                    bottomBar = {
                        val t = taxResult
                        if (t != null && pagerState.currentPage in 1..3) {
                            Surface(
                                shadowElevation = 8.dp,
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Gross: ₹${IndianFormat.format(t.row2GrossSalary)}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0F2D6B)
                                    )
                                    Text(
                                        text = "Tax: ₹${IndianFormat.format(t.row31TotalTaxLiability)}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1D4ED8)
                                    )
                                    Text(
                                        text = "Payable: ₹${IndianFormat.format(t.payableOrRefundable)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFC00000)
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                        ScrollableTabRow(
                            selectedTabIndex = pagerState.currentPage,
                            edgePadding = 8.dp,
                            containerColor = Color.White
                        ) {
                            tabs.forEachIndexed { idx, title ->
                                Tab(
                                    selected = pagerState.currentPage == idx,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(idx)
                                        }
                                    },
                                    text = {
                                        Text(
                                            title,
                                            fontWeight = if (pagerState.currentPage == idx) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) { page ->
                            val bundle = currentBundle
                            when (page) {
                                0 -> EmployeeListScreen(
                                    profiles = profiles,
                                    selectedId = bundle?.id,
                                    onSelect = {
                                        vm.selectBundle(it)
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                    },
                                    onCreateNew = {
                                        vm.createNewEmployee()
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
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
                                        onAutoFillAndGoToGa55a = {
                                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                        }
                                    )
                                } else EmptySelectionPrompt()

                                2 -> if (bundle != null) {
                                    Ga55aScreen(
                                        rows = bundle.rows,
                                        headings = bundle.headings,
                                        onUpdateRow = { vm.updateGa55aRow(it) },
                                        onUpdateBillInfos = { vm.updateBillInfos(it) },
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
                                            val latestB = vm.currentBundle.value ?: bundle
                                            val latestT = vm.taxResult.value ?: taxResult!!
                                            ReportPrinter.openOrShareCombinedPdf(
                                                this@MainActivity, latestB, latestT, share = false
                                            )
                                        },
                                        onSaveCombinedPdf = {
                                            val latestB = vm.currentBundle.value ?: bundle
                                            val safeName = latestB.master.employeeName
                                                .ifBlank { "Employee" }
                                                .replace(Regex("[^A-Za-z0-9_]"), "_")
                                            savePdfLauncher.launch("GA55A_Tax_${safeName}_${System.currentTimeMillis()}.pdf")
                                        },
                                        onShareCombinedPdf = {
                                            val latestB = vm.currentBundle.value ?: bundle
                                            val latestT = vm.taxResult.value ?: taxResult!!
                                            ReportPrinter.openOrShareCombinedPdf(
                                                this@MainActivity, latestB, latestT, share = true
                                            )
                                        },
                                        onPrintGa55a = {
                                            val latestB = vm.currentBundle.value ?: bundle
                                            ReportPrinter.printGa55a(this@MainActivity, latestB)
                                        },
                                        onPrintTaxSheet = {
                                            val latestB = vm.currentBundle.value ?: bundle
                                            val latestT = vm.taxResult.value ?: taxResult!!
                                            ReportPrinter.printTaxNewRegime(this@MainActivity, latestB, latestT)
                                        }
                                    )
                                } else EmptySelectionPrompt()
                            }
                        }
                    }
                }

                if (showWelcomeDialog) {
                    WelcomeCreatorDialog(onDismiss = { showWelcomeDialog = false })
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
