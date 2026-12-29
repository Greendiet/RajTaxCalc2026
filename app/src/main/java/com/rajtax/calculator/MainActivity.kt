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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.importpdf.IfmsGa55aPdfParser
import com.rajtax.calculator.importpdf.IfmsImportResult
import com.rajtax.calculator.model.MasterData
import com.rajtax.calculator.model.SelectedTaxRegime
import com.rajtax.calculator.print.PdfReportGenerator
import com.rajtax.calculator.print.ReportPrinter
import com.rajtax.calculator.ui.TaxCalculatorViewModel
import com.rajtax.calculator.ui.screens.AppUpdateDialog
import com.rajtax.calculator.ui.screens.AutoFillDiffConfirmDialog
import com.rajtax.calculator.ui.screens.AutoFillDiffNote
import com.rajtax.calculator.ui.screens.EmployeeListScreen
import com.rajtax.calculator.ui.screens.ExtraPaymentsToOtherDialog
import com.rajtax.calculator.ui.screens.Ga55aScreen
import com.rajtax.calculator.ui.screens.IfmsImportPreviewDialog
import com.rajtax.calculator.ui.screens.MasterControllerAuthDialog
import com.rajtax.calculator.ui.screens.MasterControllerDialog
import com.rajtax.calculator.ui.screens.MasterDataScreen
import com.rajtax.calculator.ui.screens.NewRegimeDeductionScreen
import com.rajtax.calculator.ui.screens.OldRegimeDeductionScreen
import com.rajtax.calculator.ui.screens.TaxPreviewScreen
import com.rajtax.calculator.ui.screens.WelcomeCreatorDialog
import com.rajtax.calculator.ui.theme.RajTaxTheme
import com.rajtax.calculator.update.AppUpdateInfo
import com.rajtax.calculator.update.GitHubUpdateChecker
import com.rajtax.calculator.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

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
                val taxComparison by vm.taxComparison.collectAsState()
                val importNote by vm.lastImportNote.collectAsState()
                val budgetConfig by vm.budgetConfig.collectAsState()

                val tabs = listOf(
                    NavTabItem("Employees", Icons.Default.People),
                    NavTabItem("Master", Icons.Default.Badge),
                    NavTabItem("GA55A", Icons.Default.TableChart),
                    NavTabItem("New Regime", Icons.Default.AccountBalanceWallet),
                    NavTabItem("Old Regime", Icons.Default.Savings),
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
                var pendingExtraBillChoice by remember { mutableStateOf<IfmsImportResult?>(null) }
                var pendingAutoFillDiff by remember { mutableStateOf<Pair<MasterData, AutoFillDiffNote>?>(null) }
                var showControllerAuthDialog by remember { mutableStateOf(false) }
                var showControllerDialog by remember { mutableStateOf(false) }
                var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
                var showUpdateDialog by rememberSaveable { mutableStateOf(false) }

                // Silent check once on app open; fails silently when offline
                LaunchedEffect(Unit) {
                    val res = withContext(Dispatchers.IO) {
                        GitHubUpdateChecker.checkLatestRelease(context)
                    }
                    if (res is UpdateCheckResult.UpdateAvailable) {
                        availableUpdate = res.info
                        showUpdateDialog = true
                    }
                }

                LaunchedEffect(pagerState.settledPage) {
                    val page = pagerState.settledPage
                    if (popInProgress) {
                        popInProgress = false
                    } else if (tabHistory.lastOrNull() != page) {
                        tabHistory.add(page)
                    }
                    tabScrollState.animateScrollTo((page * 185 - 140).coerceAtLeast(0))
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
                                    IfmsGa55aPdfParser.parseFromUri(context, pickedUri, base, budgetConfig)
                                }
                            }
                            isParsingPdf = false
                            parsed.onSuccess { res ->
                                if (res.extraOtherBills.isNotEmpty()) {
                                    pendingExtraBillChoice = res
                                } else {
                                    pendingIfmsImport = res
                                }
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
                            if (!text.isNullOrBlank()) vm.importBackupJson(text) else 0
                        }.onSuccess { count ->
                            val msg = if (count > 0) "Backup restored ($count employees)!" else "अमान्य या खाली Backup JSON फाइल!"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val exportRulesLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let {
                        runCatching {
                            context.contentResolver.openOutputStream(it)?.use { os ->
                                os.write(vm.exportBudgetConfigJson().toByteArray(Charsets.UTF_8))
                            }
                        }.onSuccess {
                            Toast.makeText(context, "नियम (Rules JSON) सेव हो गए!", Toast.LENGTH_SHORT).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val importRulesLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        runCatching {
                            val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() }
                            if (!text.isNullOrBlank()) vm.importBudgetConfigJson(text) else false
                        }.onSuccess { ok ->
                            val msg = if (ok) "नए FY नियम लागू हो गए!" else "अमान्य Rules JSON फाइल!"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                    val cmp = vm.taxComparison.value
                    if (uri != null && b != null && t != null) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri, "wt")?.use { os ->
                                PdfReportGenerator.writeCombinedPdf(
                                    bundle = b,
                                    tax = t,
                                    out = os,
                                    config = vm.budgetConfig.value,
                                    oldTax = cmp?.oldRegime,
                                    selectedRegime = cmp?.selectedRegime ?: SelectedTaxRegime.NEW
                                )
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
                                        text = "आयकर गणना प्रपत्र ${budgetConfig.fyLabel}",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    currentBundle?.let { b ->
                                        val isOld = b.deductions.selectedRegime == SelectedTaxRegime.OLD
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = 4.dp, end = 8.dp)
                                        ) {
                                            Surface(
                                                color = Color.White.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f, fill = false)
                                            ) {
                                                Text(
                                                    text = "${b.master.employeeName.ifBlank { "New Employee" }} • ${b.master.payLevel}",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                color = Color.White.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isOld) Color(0xFFFBBF24) else Color(0xFF93C5FD))
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isOld) "Old" else "New",
                                                        color = Color.White,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (availableUpdate != null) {
                                    Surface(
                                        color = Color(0xFF10B981),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { showUpdateDialog = true }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SystemUpdate,
                                                contentDescription = "Update Available",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Update",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showControllerAuthDialog = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Master Controller",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Rules",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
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
                                            border = BorderStroke(
                                                width = if (selected) 0.dp else 0.8.dp,
                                                color = if (selected) Color.Transparent else Color(0xFFE2E8F0)
                                            ),
                                            shadowElevation = if (selected) 3.dp else 0.dp,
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
                        val cmp = taxComparison
                        if (t != null && pagerState.currentPage in 1..4) {
                            val activeLiability = if (cmp?.selectedRegime == SelectedTaxRegime.OLD) {
                                cmp.oldRegime.totalTaxLiability
                            } else {
                                t.row31TotalTaxLiability
                            }
                            val activePayable = if (cmp?.selectedRegime == SelectedTaxRegime.OLD) {
                                cmp.oldRegime.payableOrRefundable
                            } else {
                                t.payableOrRefundable
                            }
                            val activeRegimeTag = if (cmp?.selectedRegime == SelectedTaxRegime.OLD) "Old" else "New"
                            Surface(
                                shadowElevation = 12.dp,
                                color = Color.White,
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch { pagerState.animateScrollToPage(5) }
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
                                        Text("Tax ($activeRegimeTag)", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            "₹${IndianFormat.format(activeLiability)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8)
                                        )
                                    }
                                    val isPayable = activePayable > 0L
                                    val isRefundable = activePayable < 0L
                                    val statusBg = if (isPayable) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
                                    val statusBorder = if (isPayable) Color(0xFFFECACA) else Color(0xFFA7F3D0)
                                    val statusColor = if (isPayable) Color(0xFFC00000) else Color(0xFF047857)
                                    val statusTitle = when {
                                        isPayable -> "Payable • PDF →"
                                        isRefundable -> "Refundable • PDF →"
                                        else -> "Tax Nil • PDF →"
                                    }
                                    val statusAmt = if (isRefundable) {
                                        "₹${IndianFormat.format(abs(activePayable))}"
                                    } else {
                                        "₹${IndianFormat.format(activePayable)}"
                                    }
                                    Surface(
                                        color = statusBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, statusBorder)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(statusTitle, fontSize = 9.5.sp, color = statusColor)
                                            Text(
                                                statusAmt,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = statusColor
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
                                config = budgetConfig,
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
                                onExportJson = { exportLauncher.launch("RajTaxCalc_Backup_${budgetConfig.fyFileSuffix}.json") },
                                onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                            )

                            1 -> if (bundle != null) {
                                MasterDataScreen(
                                    master = bundle.master,
                                    config = budgetConfig,
                                    onUpdate = { m, regen -> vm.updateMaster(m, regen) },
                                    onImportIfmsPdf = {
                                        importAsNewEmployee = false
                                        ifmsPdfLauncher.launch(arrayOf("application/pdf"))
                                    },
                                    onRequestAutoFill = { masterToApply ->
                                        val diff = vm.previewAutoFillDiff(masterToApply)
                                        if (diff != null) {
                                            pendingAutoFillDiff = masterToApply to diff
                                        } else {
                                            vm.updateMaster(masterToApply, regenerateGa55a = true)
                                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                        }
                                    }
                                )
                            } else EmptySelectionPrompt()

                            2 -> if (bundle != null) {
                                Ga55aScreen(
                                    rows = bundle.rows,
                                    headings = bundle.headings,
                                    importNote = importNote,
                                    onDismissImportNote = { vm.dismissImportSummaryNote() },
                                    onUpdateRow = { vm.updateGa55aRow(it) },
                                    onUpdateRowsBatch = { vm.updateGa55aRowsBatch(it) },
                                    onUpdateBillInfos = { vm.updateBillInfos(it) },
                                    onUpdateHeadings = { vm.updateHeadings(it) }
                                )
                            } else EmptySelectionPrompt()

                            3 -> if (bundle != null) {
                                NewRegimeDeductionScreen(
                                    inputs = bundle.deductions,
                                    comparison = taxComparison,
                                    config = budgetConfig,
                                    onUpdate = { vm.updateDeductions(it) }
                                )
                            } else EmptySelectionPrompt()

                            4 -> if (bundle != null) {
                                OldRegimeDeductionScreen(
                                    inputs = bundle.deductions,
                                    rows = bundle.rows,
                                    comparison = taxComparison,
                                    config = budgetConfig,
                                    onUpdate = { vm.updateDeductions(it) }
                                )
                            } else EmptySelectionPrompt()

                            5 -> if (bundle != null && taxResult != null) {
                                TaxPreviewScreen(
                                    bundle = bundle,
                                    tax = taxResult!!,
                                    comparison = taxComparison,
                                    config = budgetConfig,
                                    onSelectRegime = { chosen ->
                                        vm.updateDeductions(bundle.deductions.copy(selectedRegime = chosen))
                                    },
                                    onOpenCombinedPdf = {
                                        val latestB = vm.currentBundle.value ?: bundle
                                        val latestT = vm.taxResult.value ?: taxResult!!
                                        val cmp = vm.taxComparison.value
                                        ReportPrinter.openOrShareCombinedPdf(
                                            this@MainActivity,
                                            latestB,
                                            latestT,
                                            budgetConfig,
                                            share = false,
                                            oldTax = cmp?.oldRegime,
                                            selectedRegime = cmp?.selectedRegime ?: SelectedTaxRegime.NEW
                                        )
                                    },
                                    onSaveCombinedPdf = {
                                        val latestB = vm.currentBundle.value ?: bundle
                                        val cmp = vm.taxComparison.value
                                        val regimeTag = if (cmp?.selectedRegime == SelectedTaxRegime.OLD) "OldRegime" else "NewRegime"
                                        val safeName = latestB.master.employeeName
                                            .ifBlank { "Employee" }
                                            .replace(Regex("[^A-Za-z0-9_]"), "_")
                                        savePdfLauncher.launch("GA55A_Tax_${regimeTag}_${safeName}_${budgetConfig.fyFileSuffix}_${System.currentTimeMillis()}.pdf")
                                    },
                                    onShareCombinedPdf = {
                                        val latestB = vm.currentBundle.value ?: bundle
                                        val latestT = vm.taxResult.value ?: taxResult!!
                                        val cmp = vm.taxComparison.value
                                        ReportPrinter.openOrShareCombinedPdf(
                                            this@MainActivity,
                                            latestB,
                                            latestT,
                                            budgetConfig,
                                            share = true,
                                            oldTax = cmp?.oldRegime,
                                            selectedRegime = cmp?.selectedRegime ?: SelectedTaxRegime.NEW
                                        )
                                    },
                                    onPrintGa55a = {
                                        val latestB = vm.currentBundle.value ?: bundle
                                        ReportPrinter.printGa55a(this@MainActivity, latestB, budgetConfig)
                                    },
                                    onPrintTaxSheet = {
                                        val latestB = vm.currentBundle.value ?: bundle
                                        val latestT = vm.taxResult.value ?: taxResult!!
                                        val cmp = vm.taxComparison.value
                                        ReportPrinter.printTaxNewRegime(
                                            this@MainActivity,
                                            latestB,
                                            latestT,
                                            budgetConfig,
                                            oldTax = cmp?.oldRegime,
                                            selectedRegime = cmp?.selectedRegime ?: SelectedTaxRegime.NEW
                                        )
                                    }
                                )
                            } else EmptySelectionPrompt()
                        }
                    }
                }

                if (showWelcomeDialog) {
                    WelcomeCreatorDialog(
                        fyLabel = budgetConfig.fyLabel,
                        onCheckUpdate = {
                            Toast.makeText(context, "GitHub पर अपडेट जाँचा जा रहा है...", Toast.LENGTH_SHORT).show()
                            coroutineScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    GitHubUpdateChecker.checkLatestRelease(context)
                                }
                                when (res) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        availableUpdate = res.info
                                        showWelcomeDialog = false
                                        showUpdateDialog = true
                                    }
                                    is UpdateCheckResult.UpToDate -> {
                                        Toast.makeText(
                                            context,
                                            "आपका ऐप लेटेस्ट है ✅ (v${res.currentVersionName})",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    UpdateCheckResult.OfflineOrUnavailable -> {
                                        Toast.makeText(
                                            context,
                                            "इंटरनेट उपलब्ध नहीं है या GitHub से संपर्क नहीं हो सका।",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        onDismiss = { showWelcomeDialog = false }
                    )
                }

                if (showUpdateDialog && !showWelcomeDialog) {
                    availableUpdate?.let { upd ->
                        AppUpdateDialog(
                            update = upd,
                            onDismiss = { showUpdateDialog = false }
                        )
                    }
                }

                if (showControllerAuthDialog) {
                    MasterControllerAuthDialog(
                        isDefaultPassword = vm.isDefaultControllerPassword(),
                        onVerify = { pwd -> vm.verifyControllerPassword(pwd) },
                        onUnlocked = {
                            showControllerAuthDialog = false
                            showControllerDialog = true
                        },
                        onDismiss = { showControllerAuthDialog = false }
                    )
                }

                if (showControllerDialog) {
                    MasterControllerDialog(
                        initialConfig = budgetConfig,
                        onSave = { newCfg, applyAll ->
                            vm.saveBudgetConfig(newCfg, applyAll)
                            Toast.makeText(
                                context,
                                "FY ${newCfg.fyLabel} नियम सेव और लागू हो गए ✅",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onResetDefault = { vm.resetBudgetConfigToDefault() },
                        onChangePassword = { newPwd ->
                            vm.updateControllerPassword(newPwd)
                            Toast.makeText(context, "Controller पासवर्ड बदल गया ✅", Toast.LENGTH_SHORT).show()
                        },
                        onExportRulesJson = {
                            exportRulesLauncher.launch("RajTaxCalc_Rules_FY_${budgetConfig.fyFileSuffix}.json")
                        },
                        onImportRulesJson = {
                            importRulesLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onDismiss = { showControllerDialog = false }
                    )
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

                pendingExtraBillChoice?.let { extraRes ->
                    ExtraPaymentsToOtherDialog(
                        result = extraRes,
                        onChoice = { includeInOther ->
                            pendingIfmsImport = extraRes.withExtraOtherBills(includeInOther)
                            pendingExtraBillChoice = null
                        },
                        onDismiss = {
                            pendingExtraBillChoice = null
                        }
                    )
                }

                pendingIfmsImport?.let { res ->
                    IfmsImportPreviewDialog(
                        result = res,
                        budgetConfig = budgetConfig,
                        onConfirm = { finalResult ->
                            vm.applyIfmsImport(finalResult, importAsNewEmployee)
                            pendingIfmsImport = null
                            Toast.makeText(context, "GA55A डेटा Auto-Fill हो गया!", Toast.LENGTH_SHORT).show()
                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
                        },
                        onDismiss = { pendingIfmsImport = null }
                    )
                }

                pendingAutoFillDiff?.let { (masterToApply, diff) ->
                    AutoFillDiffConfirmDialog(
                        diff = diff,
                        onConfirmApply = { selectedIndices ->
                            vm.applyAutoFillFromMaster(masterToApply, diff, selectedIndices)
                            pendingAutoFillDiff = null
                            Toast.makeText(context, "चयनित Auto-Fill अपडेट लागू हो गया!", Toast.LENGTH_SHORT).show()
                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
                        },
                        onKeepExisting = {
                            pendingAutoFillDiff = null
                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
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
