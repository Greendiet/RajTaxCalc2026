package com.rajtax.calculator

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.importpdf.IfmsGa55aPdfParser
import com.rajtax.calculator.importpdf.IfmsImportResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavTabItem(val title: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RajTaxTheme {
                val vm: TaxCalculatorViewModel = viewModel()
                val context = LocalContext.current
                val profiles by vm.profiles.collectAsState()
                val currentBundle by vm.currentBundle.collectAsState()
                val taxResult by vm.taxResult.collectAsState()
                val importSummaryNote by vm.lastImportSummaryNote.collectAsState()

                val tabs = listOf(
                    NavTabItem("Employees", Icons.Default.People),
                    NavTabItem("Master", Icons.Default.Badge),
                    NavTabItem("GA55A", Icons.Default.TableChart),
                    NavTabItem("Deductions", Icons.Default.AccountBalanceWallet),
                    NavTabItem("Tax & Print", Icons.Default.PictureAsPdf)
                )

                val pagerState = rememberPagerState(pageCount = { tabs.size })
                val tabScrollState = rememberScrollState()
                val coroutineScope = rememberCoroutineScope()
                val tabHistory = remember { mutableStateListOf(0) }
                var popInProgress by remember { mutableStateOf(false) }
                var showWelcomeDialog by rememberSaveable { mutableStateOf(true) }

                var isParsingPdf by remember { mutableStateOf(false) }
                var importAsNewEmployee by remember { mutableStateOf(true) }
                var pendingIfmsImport by remember { mutableStateOf<IfmsImportResult?>(null) }

                LaunchedEffect(pagerState.settledPage) {
                    val page = pagerState.settledPage
                    if (popInProgress) {
                        popInProgress = false
                    } else if (tabHistory.lastOrNull() != page) {
                        tabHistory.add(page)
                    }
                    tabScrollState.animateScrollTo((page * 170).coerceAtLeast(0))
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

                val ifmsPdfLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { pickedUri ->
                        isParsingPdf = true
                        val base = if (importAsNewEmployee) null else vm.currentBundle.value
                        coroutineScope.launch {
                            val parsed = runCatching {
                                withContext(Dispatchers.IO) {
                                    IfmsGa55aPdfParser.parseFromUri(context, pickedUri, base)
                                }
                            }
                            isParsingPdf = false
                            parsed.onSuccess { res ->
                                pendingIfmsImport = res
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "PDF पढ़ने में त्रुटि हुई।",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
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
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF0B1E4B), Color(0xFF1E3A8A), Color(0xFF2563EB))
                                    )
                                )
                                .statusBarsPadding()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "आयकर गणना प्रपत्र 2026-27",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    currentBundle?.let { b ->
                                        Surface(
                                            color = Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = "${b.master.employeeName.ifBlank { "New Employee" }} • ${b.master.payLevel}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    IconButton(
                                        onClick = { showWelcomeDialog = true },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "About Creator",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(tabScrollState)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    tabs.forEachIndexed { idx, item ->
                                        val selected = pagerState.currentPage == idx
                                        val bg by animateColorAsState(
                                            targetValue = if (selected) Color(0xFF0F2D6B) else Color(0xFFF1F5FB),
                                            label = "tabBg"
                                        )
                                        val fg by animateColorAsState(
                                            targetValue = if (selected) Color.White else Color(0xFF475569),
                                            label = "tabFg"
                                        )
                                        Surface(
                                            color = bg,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    coroutineScope.launch {
                                                        pagerState.animateScrollToPage(idx)
                                                    }
                                                }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = fg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.title,
                                                    color = fg,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        val t = taxResult
                        if (t != null && pagerState.currentPage in 1..3) {
                            Surface(
                                shadowElevation = 10.dp,
                                color = Color.White,
                                border = BorderStroke(0.5.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch { pagerState.animateScrollToPage(4) }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Gross", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            "₹${IndianFormat.format(t.row2GrossSalary)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F2D6B)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Tax Liability", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            "₹${IndianFormat.format(t.row31TotalTaxLiability)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8)
                                        )
                                    }
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFECACA))
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Payable • PDF →", fontSize = 9.5.sp, color = Color(0xFFC00000))
                                            Text(
                                                "₹${IndianFormat.format(t.payableOrRefundable)}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFC00000)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { padding ->
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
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
                                onImportIfmsPdf = {
                                    importAsNewEmployee = true
                                    ifmsPdfLauncher.launch(arrayOf("application/pdf"))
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
                                    onImportIfmsPdf = {
                                        importAsNewEmployee = false
                                        ifmsPdfLauncher.launch(arrayOf("application/pdf"))
                                    },
                                    onAutoFillAndGoToGa55a = {
                                        coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                    }
                                )
                            } else EmptySelectionPrompt()

                            2 -> if (bundle != null) {
                                Ga55aScreen(
                                    rows = bundle.rows,
                                    headings = bundle.headings,
                                    importSummaryNote = importSummaryNote,
                                    onDismissImportNote = { vm.dismissImportSummaryNote() },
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

                if (showWelcomeDialog) {
                    WelcomeCreatorDialog(onDismiss = { showWelcomeDialog = false })
                }

                if (isParsingPdf) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text("IFMS 3.0 PDF पढ़ा जा रहा है...") },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text("कृपया प्रतीक्षा करें, डेटा ऑटो-फिल हो रहा है।")
                            }
                        },
                        confirmButton = {}
                    )
                }

                pendingIfmsImport?.let { res ->
                    val m = res.bundle.master
                    val summaryText = res.buildSummaryBannerText()
                    AlertDialog(
                        onDismissRequest = { pendingIfmsImport = null },
                        title = {
                            Text(if (res.hasAnyWarning) "IFMS डेटा मिला (जाँच आवश्यक ⚠️)" else "IFMS GA55A डेटा मिला ✅")
                        },
                        text = {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                Text("कार्मिक: ${m.employeeName.ifBlank { "-" }} (${m.payLevel})", fontWeight = FontWeight.Bold)
                                Text("कार्यालय: ${m.officeName.ifBlank { "-" }}", fontSize = 12.5.sp)
                                Text("पद: ${m.employeePost.ifBlank { "-" }} | GPF: ${m.gpfNumber.ifBlank { "-" }}", fontSize = 12.5.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("पढ़ी गई एंट्री: ${res.parsedEntryCount} बिल", fontWeight = FontWeight.SemiBold)
                                Text("कुल Gross: ₹${IndianFormat.format(res.matchedTotalGross)}", color = Color(0xFF047857), fontWeight = FontWeight.Bold)
                                Text("कुल Deductions: ₹${IndianFormat.format(res.matchedTotalDeduction)}", color = Color(0xFF1D4ED8), fontWeight = FontWeight.Bold)
                                Text("कुल Net Payment: ₹${IndianFormat.format(res.matchedTotalNet)}", color = Color(0xFFC00000), fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = if (res.hasAnyWarning) Color(0xFFFFF7ED) else Color(0xFFF0FDF4),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (res.hasAnyWarning) Color(0xFFFDBA74) else Color(0xFF86EFAC))
                                ) {
                                    Text(
                                        text = summaryText,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = Color(0xFF1E293B),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                vm.applyIfmsImport(res, importAsNewEmployee)
                                pendingIfmsImport = null
                                Toast.makeText(context, "GA55A डेटा Auto-Fill हो गया!", Toast.LENGTH_SHORT).show()
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            }) {
                                Text("शीट में Auto-Fill करें")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingIfmsImport = null }) {
                                Text("Cancel")
                            }
                        }
                    )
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
