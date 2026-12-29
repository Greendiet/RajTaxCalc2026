package com.rajtax.calculator.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rajtax.calculator.data.AppDatabase
import com.rajtax.calculator.data.BudgetConfigRepository
import com.rajtax.calculator.data.EmployeeProfileBundle
import com.rajtax.calculator.data.EmployeeProfileEntity
import com.rajtax.calculator.data.ProfileJsonSerializer
import com.rajtax.calculator.engine.IndianFormat
import com.rajtax.calculator.engine.TaxCalculationEngine
import com.rajtax.calculator.importpdf.IfmsImportResult
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.Ga55aHeadings
import com.rajtax.calculator.model.Ga55aRow
import com.rajtax.calculator.model.IncomeDeductionInputs
import com.rajtax.calculator.model.MasterData
import com.rajtax.calculator.model.TaxComparisonSummary
import com.rajtax.calculator.model.TaxComputationResult
import com.rajtax.calculator.ui.screens.AutoFillDiffNote
import com.rajtax.calculator.ui.screens.StructuredNoteData
import com.rajtax.calculator.ui.screens.buildAutoFillDiff
import com.rajtax.calculator.ui.screens.toStructuredNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray

class TaxCalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).profileDao()
    private val configRepo = BudgetConfigRepository(application)

    private val _budgetConfig = MutableStateFlow(configRepo.loadConfig())
    val budgetConfig: StateFlow<BudgetConfig> = _budgetConfig.asStateFlow()

    val profiles: StateFlow<List<EmployeeProfileBundle>> = dao.observeAll()
        .map { list ->
            list.mapNotNull { entity ->
                runCatching {
                    ProfileJsonSerializer.fromJson(entity.payloadJson, entity.id, entity.updatedAt)
                }.getOrNull()
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _currentBundle = MutableStateFlow<EmployeeProfileBundle?>(null)
    val currentBundle: StateFlow<EmployeeProfileBundle?> = _currentBundle.asStateFlow()

    private val _taxResult = MutableStateFlow<TaxComputationResult?>(null)
    val taxResult: StateFlow<TaxComputationResult?> = _taxResult.asStateFlow()

    private val _taxComparison = MutableStateFlow<TaxComparisonSummary?>(null)
    val taxComparison: StateFlow<TaxComparisonSummary?> = _taxComparison.asStateFlow()

    private val _lastImportNote = MutableStateFlow<StructuredNoteData?>(null)
    val lastImportNote: StateFlow<StructuredNoteData?> = _lastImportNote.asStateFlow()

    private var currentFromIfmsPdf: Boolean = false

    fun dismissImportSummaryNote() {
        _lastImportNote.value = null
    }

    init {
        viewModelScope.launch {
            val existing = dao.getAllOnce()
            if (existing.isEmpty()) {
                val sample = createSampleBundle()
                val newId = saveBundleToDb(sample)
                selectBundle(sample.copy(id = newId))
            } else {
                val oldSample = existing.firstOrNull {
                    it.employeeName == "Chandra Prakash Kurmi (Sample)"
                }
                val oldRanuSample = existing.firstOrNull { entity ->
                    if (entity.employeeName != "Ranu Vaishnav") return@firstOrNull false
                    val b = runCatching {
                        ProfileJsonSerializer.fromJson(entity.payloadJson, entity.id, entity.updatedAt)
                    }.getOrNull() ?: return@firstOrNull false
                    b.master.payLevel == "L-14" && (b.rows.firstOrNull()?.incomeTaxTds == 15000L)
                }
                val targetToUpgrade = oldSample ?: oldRanuSample
                if (targetToUpgrade != null) {
                    val updatedSample = createSampleBundle().copy(id = targetToUpgrade.id)
                    saveBundleToDb(updatedSample)
                    selectBundle(updatedSample)
                }
            }
        }
    }

    fun selectBundle(bundle: EmployeeProfileBundle) {
        val cfg = _budgetConfig.value
        val rows = bundle.rows.ifEmpty {
            TaxCalculationEngine.generateGa55aRows(bundle.master, config = cfg)
        }
        val normalized = bundle.copy(rows = rows)
        currentFromIfmsPdf = bundle.master.importedFromPdf
        _currentBundle.value = normalized
        recomputeTaxes(normalized, cfg)
    }

    fun createNewEmployee() {
        val cfg = _budgetConfig.value
        val freshMaster = MasterData(
            officeName = _currentBundle.value?.master?.officeName ?: "",
            officeTan = _currentBundle.value?.master?.officeTan ?: "",
            ddoName = _currentBundle.value?.master?.ddoName ?: "",
            hraRate = cfg.defaultHraRate,
            daRateMarApr = cfg.daMarApr,
            daRateMayOct = cfg.daMayOct,
            daRateNovFeb = cfg.daNovFeb
        )
        val rows = TaxCalculationEngine.generateGa55aRows(freshMaster, config = cfg)
        val fresh = EmployeeProfileBundle(
            master = freshMaster,
            rows = rows,
            deductions = IncomeDeductionInputs(standardDeduction = cfg.stdDeductionDefault)
        )
        viewModelScope.launch {
            val id = saveBundleToDb(fresh)
            selectBundle(fresh.copy(id = id))
        }
    }

    fun duplicateEmployee(bundle: EmployeeProfileBundle) {
        val baseName = bundle.master.employeeName.ifBlank { "Employee" }
        val copy = bundle.copy(
            id = 0L,
            master = bundle.master.copy(employeeName = "$baseName (Copy)"),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val id = saveBundleToDb(copy)
            selectBundle(copy.copy(id = id))
        }
    }

    fun deleteEmployee(bundle: EmployeeProfileBundle) {
        viewModelScope.launch {
            dao.delete(
                EmployeeProfileEntity(
                    id = bundle.id,
                    employeeName = bundle.master.employeeName,
                    employeePost = bundle.master.employeePost,
                    pan = bundle.master.pan,
                    payloadJson = ProfileJsonSerializer.toJson(bundle),
                    updatedAt = bundle.updatedAt
                )
            )
            if (_currentBundle.value?.id == bundle.id) {
                _currentBundle.value = null
                _taxResult.value = null
                _taxComparison.value = null
                _lastImportNote.value = null
            }
        }
    }

    fun updateMaster(newMaster: MasterData, regenerateGa55a: Boolean = false) {
        val current = _currentBundle.value ?: return
        val updatedRows = if (regenerateGa55a) {
            TaxCalculationEngine.generateGa55aRows(newMaster, current.rows, _budgetConfig.value)
        } else {
            current.rows
        }
        persistAndEmit(current.copy(master = newMaster, rows = updatedRows))
    }

    fun updateGa55aRow(updatedRow: Ga55aRow) {
        val current = _currentBundle.value ?: return
        val newRows = current.rows.map {
            if (it.rowIndex == updatedRow.rowIndex) updatedRow else it
        }
        persistAndEmit(current.copy(rows = newRows))
    }

    fun updateGa55aRowsBatch(updatedByIndex: Map<Int, Ga55aRow>) {
        if (updatedByIndex.isEmpty()) return
        val current = _currentBundle.value ?: return
        val newRows = current.rows.map { updatedByIndex[it.rowIndex] ?: it }
        persistAndEmit(current.copy(rows = newRows))
    }

    fun updateBillInfos(billMap: Map<Int, String>) {
        val current = _currentBundle.value ?: return
        val newRows = current.rows.map { row ->
            val updatedBill = billMap[row.rowIndex]
            if (updatedBill != null) row.copy(billInfo = updatedBill) else row
        }
        persistAndEmit(current.copy(rows = newRows))
    }

    fun updateHeadings(newHeadings: Ga55aHeadings) {
        val current = _currentBundle.value ?: return
        persistAndEmit(current.copy(headings = newHeadings))
    }

    fun updateDeductions(newDeductions: IncomeDeductionInputs) {
        val current = _currentBundle.value ?: return
        persistAndEmit(current.copy(deductions = newDeductions))
    }

    fun previewAutoFillDiff(newMaster: MasterData): AutoFillDiffNote? {
        val current = _currentBundle.value ?: return null
        val oldGross = current.rows.sumOf { it.grossSalary }
        if (oldGross <= 0L) return null
        val newRows = TaxCalculationEngine.generateGa55aRows(newMaster, current.rows, _budgetConfig.value)
        val fromPdf = newMaster.importedFromPdf || currentFromIfmsPdf
        val diff = buildAutoFillDiff(current.rows, newRows, fromPdf)
        return if (diff.hasChanges) diff else null
    }

    fun applyAutoFillFromMaster(
        newMaster: MasterData,
        diff: AutoFillDiffNote,
        selectedRowIndices: Set<Int>
    ) {
        val current = _currentBundle.value ?: return
        val generated = TaxCalculationEngine.generateGa55aRows(newMaster, current.rows, _budgetConfig.value)
        val changedIndices = diff.rowDiffs.map { it.rowIndex }.toSet()
        val mergedRows = TaxCalculationEngine.mergeSelectiveAutoFillRows(
            existingRows = current.rows,
            generatedRows = generated,
            changedRowIndices = changedIndices,
            selectedRowIndices = selectedRowIndices
        )
        persistAndEmit(current.copy(master = newMaster, rows = mergedRows))

        val appliedDiffs = diff.rowDiffs.filter { it.rowIndex in selectedRowIndices }
        val skippedDiffs = diff.rowDiffs.filter { it.rowIndex !in selectedRowIndices }
        val effGross = diff.oldGross + appliedDiffs.sumOf { it.newRow.grossSalary - it.oldRow.grossSalary }
        val effDed = diff.oldDed + appliedDiffs.sumOf { it.newRow.totalDeduction - it.oldRow.totalDeduction }
        val effNet = diff.oldNet + appliedDiffs.sumOf { it.newRow.netPayment - it.oldRow.netPayment }

        val fmt = IndianFormat::format
        val infoList = mutableListOf<String>()
        if (skippedDiffs.isNotEmpty()) {
            infoList.add("बिना बदलाव (Unticked): ${skippedDiffs.joinToString(", ") { it.rowLabel }} का पुराना डेटा ही रखा गया।")
        }
        if (diff.sourceFromIfmsPdf) {
            infoList.add("PDF वाली GPF / GPF 2004 राशि Auto-Fill में भी यथावत सुरक्षित रखी गई है।")
            infoList.add("पहले IFMS PDF से भरा गया चयनित डेटा नए Auto-Fill से अपडेट किया गया है — कृपया मिलान कर लें।")
        }

        _lastImportNote.value = StructuredNoteData(
            title = "GA55A Auto-Fill बदलाव नोट",
            isWarning = appliedDiffs.isNotEmpty(),
            headline = if (skippedDiffs.isEmpty()) {
                "Master से Auto-Fill करने पर ${appliedDiffs.size} पंक्तियों में बदलाव हुआ"
            } else {
                "${appliedDiffs.size} पंक्तियाँ अपडेट हुईं (${skippedDiffs.size} पुरानी ही रखी गईं)"
            },
            grossText = "₹${fmt(effGross)}",
            dedText = "₹${fmt(effDed)}",
            netText = "₹${fmt(effNet)}",
            warnings = appliedDiffs.map { "${it.rowLabel}: ${it.changes.joinToString(", ")}" },
            infoNotes = infoList
        )
        currentFromIfmsPdf = newMaster.importedFromPdf
    }

    fun applyIfmsImport(result: IfmsImportResult, asNewEmployee: Boolean) {
        currentFromIfmsPdf = true
        _lastImportNote.value = result.toStructuredNote()
        if (asNewEmployee || _currentBundle.value == null) {
            val fresh = result.bundle.copy(id = 0L, updatedAt = System.currentTimeMillis())
            viewModelScope.launch {
                val id = saveBundleToDb(fresh)
                selectBundle(fresh.copy(id = id))
            }
        } else {
            val existing = _currentBundle.value!!
            val merged = result.bundle.copy(
                id = existing.id,
                master = result.bundle.master.copy(
                    officeName = result.bundle.master.officeName.ifBlank { existing.master.officeName },
                    officeTan = result.bundle.master.officeTan.ifBlank { existing.master.officeTan },
                    ddoName = result.bundle.master.ddoName.ifBlank { existing.master.ddoName },
                    pan = result.bundle.master.pan.ifBlank { existing.master.pan },
                    bankAccount = result.bundle.master.bankAccount.ifBlank { existing.master.bankAccount },
                    siNumber = result.bundle.master.siNumber.ifBlank { existing.master.siNumber },
                    mobileNo = result.bundle.master.mobileNo.ifBlank { existing.master.mobileNo }
                ),
                updatedAt = System.currentTimeMillis()
            )
            persistAndEmit(merged)
        }
    }

    fun exportAllBackupJson(): String {
        val arr = JSONArray()
        profiles.value.forEach { bundle ->
            arr.put(org.json.JSONObject(ProfileJsonSerializer.toJson(bundle)))
        }
        return arr.toString(2)
    }

    fun importBackupJson(jsonText: String): Int {
        val bundles = runCatching {
            val trimmed = jsonText.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).map { i ->
                    ProfileJsonSerializer.fromJson(arr.getJSONObject(i).toString(), id = 0L)
                }
            } else {
                listOf(ProfileJsonSerializer.fromJson(trimmed, id = 0L))
            }
        }.getOrDefault(emptyList())
        if (bundles.isNotEmpty()) {
            viewModelScope.launch {
                var firstSaved: EmployeeProfileBundle? = null
                bundles.forEach { bundle ->
                    val newId = saveBundleToDb(bundle)
                    if (firstSaved == null) firstSaved = bundle.copy(id = newId)
                }
                if (_currentBundle.value == null && firstSaved != null) {
                    selectBundle(firstSaved!!)
                }
            }
        }
        return bundles.size
    }

    fun verifyControllerPassword(candidate: String): Boolean = configRepo.verifyPassword(candidate)

    fun updateControllerPassword(newPassword: String) {
        configRepo.updatePassword(newPassword)
    }

    fun isDefaultControllerPassword(): Boolean = configRepo.isDefaultPasswordActive()

    fun saveBudgetConfig(
        newConfig: BudgetConfig,
        applyToExistingProfiles: Boolean = false
    ) {
        configRepo.saveConfig(newConfig)
        _budgetConfig.value = newConfig
        if (applyToExistingProfiles) {
            viewModelScope.launch {
                val allEntities = dao.getAllOnce()
                allEntities.forEach { entity ->
                    val b = runCatching {
                        ProfileJsonSerializer.fromJson(entity.payloadJson, entity.id, entity.updatedAt)
                    }.getOrNull() ?: return@forEach
                    val updatedMaster = b.master.copy(
                        hraRate = newConfig.defaultHraRate,
                        daRateMarApr = newConfig.daMarApr,
                        daRateMayOct = newConfig.daMayOct,
                        daRateNovFeb = newConfig.daNovFeb
                    )
                    val relabeled = TaxCalculationEngine.relabelRowsForFy(b.rows, newConfig)
                    val updatedRows = TaxCalculationEngine.generateGa55aRows(updatedMaster, relabeled, newConfig)
                    val updatedBundle = b.copy(
                        master = updatedMaster,
                        rows = updatedRows,
                        updatedAt = System.currentTimeMillis()
                    )
                    saveBundleToDb(updatedBundle)
                }
                _currentBundle.value?.let { cur ->
                    val updatedMaster = cur.master.copy(
                        hraRate = newConfig.defaultHraRate,
                        daRateMarApr = newConfig.daMarApr,
                        daRateMayOct = newConfig.daMayOct,
                        daRateNovFeb = newConfig.daNovFeb
                    )
                    val relabeled = TaxCalculationEngine.relabelRowsForFy(cur.rows, newConfig)
                    val updatedRows = TaxCalculationEngine.generateGa55aRows(updatedMaster, relabeled, newConfig)
                    val updatedCur = cur.copy(
                        master = updatedMaster,
                        rows = updatedRows,
                        updatedAt = System.currentTimeMillis()
                    )
                    _currentBundle.value = updatedCur
                    recomputeTaxes(updatedCur, newConfig)
                }
            }
        } else {
            _currentBundle.value?.let { cur ->
                recomputeTaxes(cur, newConfig)
            }
        }
    }

    fun resetBudgetConfigToDefault(): BudgetConfig {
        val defaults = configRepo.resetConfig()
        _budgetConfig.value = defaults
        _currentBundle.value?.let { cur ->
            recomputeTaxes(cur, defaults)
        }
        return defaults
    }

    fun exportBudgetConfigJson(): String = BudgetConfigRepository.toJson(_budgetConfig.value)

    fun importBudgetConfigJson(jsonText: String): Boolean {
        return runCatching {
            val parsed = BudgetConfigRepository.fromJson(jsonText)
            saveBudgetConfig(parsed, applyToExistingProfiles = false)
            true
        }.getOrDefault(false)
    }

    private fun recomputeTaxes(bundle: EmployeeProfileBundle, cfg: BudgetConfig) {
        val comparison = TaxCalculationEngine.calculateComparison(bundle.rows, bundle.deductions, cfg)
        _taxResult.value = comparison.newRegime
        _taxComparison.value = comparison
    }

    private fun persistAndEmit(updated: EmployeeProfileBundle) {
        val stamped = updated.copy(updatedAt = System.currentTimeMillis())
        _currentBundle.value = stamped
        recomputeTaxes(stamped, _budgetConfig.value)
        viewModelScope.launch {
            val id = saveBundleToDb(stamped)
            if (stamped.id == 0L) {
                _currentBundle.value = stamped.copy(id = id)
            }
        }
    }

    private suspend fun saveBundleToDb(bundle: EmployeeProfileBundle): Long {
        val json = ProfileJsonSerializer.toJson(bundle)
        return dao.upsert(
            EmployeeProfileEntity(
                id = bundle.id,
                employeeName = bundle.master.employeeName.ifBlank { "Unnamed Employee" },
                employeePost = bundle.master.employeePost,
                pan = bundle.master.pan,
                payloadJson = json,
                updatedAt = bundle.updatedAt
            )
        )
    }

    private fun createSampleBundle(): EmployeeProfileBundle {
        val master = MasterData(
            officeName = "Principal, Govt. Sr. Secondary School Sidriyas (Bhilwara)",
            officeTan = "AAAAXXXXXA",
            ddoName = ":------------------",
            employeeName = "Ranu Vaishnav",
            employeePost = "Teacher",
            payLevel = "L-10",
            serviceCadre = "State Service",
            pan = "AAAAAXXXXA",
            bankAccount = "9XXXXXXXXXXXXX9",
            siNumber = "74XXX7",
            gpfNumber = "8XXXXX8",
            siMonthlyDeduction = 5000L,
            mobileNo = "9XXXXXXXX1",
            marchBasicPay = 35800L,
            hraRate = "10%",
            surrenderTaken = true,
            surrenderBillMonth = 10,
            licMonthly = 3804L,
            groupInsuranceAccidental = 1400L,
            bonusReceived = false,
            hitkariNidhi = true,
            incrementMonth = "July",
            ccaAmount = "NA"
        )
        val rows = TaxCalculationEngine.generateGa55aRows(master).map { row ->
            if (!row.isSpecialRow) row.copy(incomeTaxTds = 500L) else row
        }
        return EmployeeProfileBundle(
            master = master,
            rows = rows,
            deductions = IncomeDeductionInputs(standardDeduction = 75000L)
        )
    }
}
