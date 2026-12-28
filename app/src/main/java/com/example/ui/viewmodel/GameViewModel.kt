package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GlobalSettings
import com.example.data.SettingsStore
import com.example.data.db.*
import com.example.data.repository.EmpireRepository
import com.example.domain.model.*
import com.example.domain.simulation.GameDateTime
import com.example.domain.simulation.RealTimeClock
import com.example.domain.simulation.ScheduleSlot
import com.example.domain.simulation.SimulationEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed class AppDestination {
    data object MainMenu : AppDestination()
    data object NewGame : AppDestination()
    data object Playing : AppDestination()
}

enum class MainHudTab { CAMPUS, BUILD, ACADEMIC, MANAGEMENT, SETTINGS }

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = EmpireDatabase.getInstance(application)
    val repository = EmpireRepository(db.empireDao())
    private val settingsStore = SettingsStore(application)

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.MainMenu)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _activeSaveId = MutableStateFlow<String?>(null)
    val activeSaveId: StateFlow<String?> = _activeSaveId.asStateFlow()

    private val _activeTab = MutableStateFlow(MainHudTab.CAMPUS)
    val activeTab: StateFlow<MainHudTab> = _activeTab.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.AERIAL)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _cameraResetTrigger = MutableStateFlow(0)
    val cameraResetTrigger: StateFlow<Int> = _cameraResetTrigger.asStateFlow()

    // Build mode state
    private val _buildTool = MutableStateFlow(BuildTool.NONE)
    val buildTool: StateFlow<BuildTool> = _buildTool.asStateFlow()

    private val _selectedFacility = MutableStateFlow(FacilityType.CLASSROOM)
    val selectedFacility: StateFlow<FacilityType> = _selectedFacility.asStateFlow()

    private val _previewGridX = MutableStateFlow(10)
    val previewGridX: StateFlow<Int> = _previewGridX.asStateFlow()

    private val _previewGridZ = MutableStateFlow(10)
    val previewGridZ: StateFlow<Int> = _previewGridZ.asStateFlow()

    private val _previewRotation = MutableStateFlow(0)
    val previewRotation: StateFlow<Int> = _previewRotation.asStateFlow()

    private val _selectedBuildingId = MutableStateFlow<String?>(null)
    val selectedBuildingId: StateFlow<String?> = _selectedBuildingId.asStateFlow()

    private val _offlineReport = MutableStateFlow<OfflineReport?>(null)
    val offlineReport: StateFlow<OfflineReport?> = _offlineReport.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    private val _generatedSchedule = MutableStateFlow<List<ScheduleSlot>>(emptyList())
    val generatedSchedule: StateFlow<List<ScheduleSlot>> = _generatedSchedule.asStateFlow()

    val settings: StateFlow<GlobalSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalSettings())

    val allSaves: StateFlow<List<SaveGameEntity>> = repository.allSaves
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSave: StateFlow<SaveGameEntity?> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeSave(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val campuses: StateFlow<List<CampusEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeCampuses(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentCampusPlots: StateFlow<List<LandPlotEntity>> = activeSave
        .flatMapLatest { save ->
            if (save == null) flowOf(emptyList())
            else repository.observePlots(save.id, save.activeCampusId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentCampusBuildings: StateFlow<List<BuildingEntity>> = activeSave
        .flatMapLatest { save ->
            if (save == null) flowOf(emptyList())
            else repository.observeBuildings(save.id, save.activeCampusId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudents(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staff: StateFlow<List<StaffEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStaff(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<AcademicEventEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeEvents(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeTransactions(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val research: StateFlow<List<ResearchProjectEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeResearch(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communications: StateFlow<List<CommunicationEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeCommunications(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecordEntity>> = _activeSaveId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeAttendance(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentGameDateTime: StateFlow<GameDateTime?> = combine(activeSave, _nowEpochMs) { save, now ->
        if (save == null) null
        else RealTimeClock.computeGameDateTime(save.realCreatedAtEpochMs, save.startYear, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val previewValid: StateFlow<Boolean> = combine(
        _selectedFacility,
        _previewGridX,
        _previewGridZ,
        _previewRotation,
        currentCampusPlots,
        currentCampusBuildings
    ) { args ->
        val facility = args[0] as FacilityType
        val gx = args[1] as Int
        val gz = args[2] as Int
        val rot = args[3] as Int
        @Suppress("UNCHECKED_CAST")
        val plots = args[4] as List<LandPlotEntity>
        @Suppress("UNCHECKED_CAST")
        val blds = args[5] as List<BuildingEntity>
        SimulationEngine.canPlaceBuilding(facility, gx, gz, rot, plots, blds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        // Real-time 1:1 clock ticker (1 real second = 1 game second)
        viewModelScope.launch {
            var ticks = 0
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowEpochMs.value = now
                ticks++
                // Auto-save timestamp every 15 seconds while playing
                if (ticks % 15 == 0 && _destination.value == AppDestination.Playing) {
                    tickEconomyAndSave(now)
                }
            }
        }
    }

    fun navigateToNewGame() {
        _destination.value = AppDestination.NewGame
    }

    fun navigateToMainMenu() {
        saveSnapshotNow()
        _destination.value = AppDestination.MainMenu
    }

    fun createNewGame(name: String, startYear: Int, mode: GameMode, city: GlobalCityPreset) {
        viewModelScope.launch {
            val save = repository.createNewSave(name, startYear, mode, city)
            settingsStore.setActiveSaveId(save.id)
            _activeSaveId.value = save.id
            _activeTab.value = MainHudTab.CAMPUS
            _buildTool.value = BuildTool.NONE
            _selectedBuildingId.value = null
            _destination.value = AppDestination.Playing
            postBanner("¡${save.institutionName} abre sus puertas en ${city.city}!")
        }
    }

    fun continueSave(saveId: String) {
        viewModelScope.launch {
            val save = repository.getSave(saveId) ?: return@launch
            _activeSaveId.value = save.id
            settingsStore.setActiveSaveId(save.id)
            _destination.value = AppDestination.Playing
            _activeTab.value = MainHudTab.CAMPUS
            _buildTool.value = BuildTool.NONE

            val now = System.currentTimeMillis()
            val blds = repository.getAllBuildings(save.id)
            val stus = repository.getStudents(save.id)
            val stf = repository.getStaff(save.id)
            val evs = repository.getEvents(save.id)
            val res = repository.getResearch(save.id)

            val sim = SimulationEngine.simulateOfflineProgress(save, blds, stus, stf, evs, res, now)
            if (sim != null) {
                repository.upsertSave(sim.updatedSave)
                repository.insertStudents(sim.updatedStudents)
                repository.insertEvents(sim.updatedEvents)
                sim.updatedResearch.forEach { repository.upsertResearch(it) }
                repository.insertTransactions(sim.newTransactions)
                _offlineReport.value = sim.report
            }
        }
    }

    fun dismissOfflineReport() {
        _offlineReport.value = null
    }

    fun selectTab(tab: MainHudTab) {
        _activeTab.value = tab
        if (tab == MainHudTab.BUILD) {
            if (_buildTool.value == BuildTool.NONE) {
                _buildTool.value = BuildTool.PLACE_BUILDING
            }
            _cameraMode.value = CameraMode.BUILD
        } else if (tab == MainHudTab.CAMPUS && _buildTool.value != BuildTool.NONE) {
            _buildTool.value = BuildTool.NONE
            _cameraMode.value = CameraMode.AERIAL
        }
    }

    fun setCameraMode(mode: CameraMode) {
        _cameraMode.value = mode
        _cameraResetTrigger.value += 1
    }

    fun setBuildTool(tool: BuildTool) {
        _buildTool.value = tool
        if (tool != BuildTool.NONE) _cameraMode.value = CameraMode.BUILD
    }

    fun selectFacility(facility: FacilityType) {
        _selectedFacility.value = facility
        _buildTool.value = BuildTool.PLACE_BUILDING
    }

    fun rotatePreview() {
        _previewRotation.value = (_previewRotation.value + 90) % 360
    }

    fun onCampusCellTapped(gridX: Int, gridZ: Int) {
        val tool = _buildTool.value
        val save = activeSave.value ?: return
        when (tool) {
            BuildTool.PLACE_BUILDING -> {
                _previewGridX.value = gridX
                _previewGridZ.value = gridZ
            }
            BuildTool.BUY_LAND -> {
                buyPlotAtCell(save, gridX, gridZ)
            }
            BuildTool.DEMOLISH -> {
                val target = findBuildingAtCell(gridX, gridZ)
                if (target != null) demolishBuilding(target)
            }
            BuildTool.ADD_FLOOR -> {
                val target = findBuildingAtCell(gridX, gridZ)
                if (target != null) addFloorToBuilding(target)
            }
            BuildTool.NONE -> {
                val hit = findBuildingAtCell(gridX, gridZ)
                _selectedBuildingId.value = hit?.id
                if (hit != null) {
                    _cameraMode.value = CameraMode.BUILDING
                    _cameraResetTrigger.value += 1
                }
            }
        }
    }

    private fun findBuildingAtCell(gx: Int, gz: Int): BuildingEntity? {
        return currentCampusBuildings.value.firstOrNull { b ->
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: return@firstOrNull false
            val (w, d) = SimulationEngine.getFootprint(f, b.rotationDeg)
            gx >= b.gridX && gx < b.gridX + w && gz >= b.gridZ && gz < b.gridZ + d
        }
    }

    fun confirmBuildPlacement() {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val facility = _selectedFacility.value
            val gx = _previewGridX.value
            val gz = _previewGridZ.value
            val rot = _previewRotation.value
            val plots = currentCampusPlots.value
            val blds = currentCampusBuildings.value

            if (!SimulationEngine.canPlaceBuilding(facility, gx, gz, rot, plots, blds)) {
                postBanner("Ubicación inválida: colisión o parcela no adquirida.")
                return@launch
            }
            val isSandbox = save.gameMode == GameMode.SANDBOX.name
            if (!isSandbox && save.cash < facility.cost) {
                postBanner("Fondos insuficientes para construir ${facility.label}.")
                return@launch
            }

            val now = System.currentTimeMillis()
            val newBuilding = BuildingEntity(
                id = "bld_${UUID.randomUUID().toString().take(8)}",
                saveId = save.id,
                campusId = save.activeCampusId,
                facilityType = facility.name,
                customName = "${facility.label} ${blds.count { it.facilityType == facility.name } + 1}",
                gridX = gx,
                gridZ = gz,
                rotationDeg = rot,
                floors = facility.defaultFloors.coerceAtLeast(if (facility.maxFloors > 0) 1 else 0),
                facadeColorHex = facility.facadeColorHex,
                builtAtEpochMs = now
            )
            repository.upsertBuilding(newBuilding)
            repository.upsertSave(
                save.copy(
                    cash = if (isSandbox) save.cash else save.cash - facility.cost,
                    reputation = (save.reputation + facility.reputationBonus).coerceAtMost(100.0),
                    lastSimulatedEpochMs = now
                )
            )
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Construcción",
                    description = "Edificación de ${newBuilding.customName}",
                    amount = -facility.cost
                )
            )
            postBanner("Construido: ${newBuilding.customName}")
        }
    }

    private fun buyPlotAtCell(save: SaveGameEntity, gx: Int, gz: Int) {
        viewModelScope.launch {
            val plot = currentCampusPlots.value.firstOrNull {
                gx >= it.minX && gx < it.minX + it.sizeX && gz >= it.minZ && gz < it.minZ + it.sizeZ
            } ?: return@launch
            if (plot.owned) {
                postBanner("Esta parcela ya pertenece al campus.")
                return@launch
            }
            val isSandbox = save.gameMode == GameMode.SANDBOX.name
            if (!isSandbox && save.cash < plot.price) {
                postBanner("Necesitas ${SimulationEngine.formatCurrency(plot.price)} para ampliar el terreno.")
                return@launch
            }
            val now = System.currentTimeMillis()
            repository.updatePlot(plot.copy(owned = true))
            repository.upsertSave(
                save.copy(
                    cash = if (isSandbox) save.cash else save.cash - plot.price,
                    lastSimulatedEpochMs = now
                )
            )
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Terrenos",
                    description = "Compra de parcela de expansión (8×8)",
                    amount = -plot.price
                )
            )
            postBanner("Parcela adquirida. ¡Ya puedes construir en ella!")
        }
    }

    fun addFloorToBuilding(building: BuildingEntity) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val facility = runCatching { FacilityType.valueOf(building.facilityType) }.getOrNull() ?: return@launch
            if (building.floors >= facility.maxFloors) {
                postBanner("Este edificio ya alcanzó su altura máxima (${facility.maxFloors} plantas).")
                return@launch
            }
            val floorCost = facility.cost * 0.42
            val isSandbox = save.gameMode == GameMode.SANDBOX.name
            if (!isSandbox && save.cash < floorCost) {
                postBanner("Necesitas ${SimulationEngine.formatCurrency(floorCost)} para añadir una planta.")
                return@launch
            }
            val now = System.currentTimeMillis()
            repository.upsertBuilding(building.copy(floors = building.floors + 1))
            repository.upsertSave(
                save.copy(
                    cash = if (isSandbox) save.cash else save.cash - floorCost,
                    reputation = (save.reputation + 0.5).coerceAtMost(100.0),
                    lastSimulatedEpochMs = now
                )
            )
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Ampliación",
                    description = "Nueva planta en ${building.customName}",
                    amount = -floorCost
                )
            )
            postBanner("${building.customName} ampliado a ${building.floors + 1} plantas.")
        }
    }

    fun demolishBuilding(building: BuildingEntity) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val facility = runCatching { FacilityType.valueOf(building.facilityType) }.getOrNull() ?: return@launch
            val refund = facility.cost * 0.35
            val now = System.currentTimeMillis()
            repository.deleteBuilding(building.id)
            if (_selectedBuildingId.value == building.id) _selectedBuildingId.value = null
            repository.upsertSave(save.copy(cash = save.cash + refund, lastSimulatedEpochMs = now))
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Demolición",
                    description = "Recuperación de materiales: ${building.customName}",
                    amount = refund
                )
            )
            postBanner("Demolido ${building.customName} (+${SimulationEngine.formatCurrency(refund)}).")
        }
    }

    fun enrollStudents(count: Int, stage: EducationStage) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val tutors = staff.value.filter { StaffRole.valueOf(it.role).isTeaching }.map { it.fullName }
            val newStudents = (0 until count).map {
                SimulationEngine.generateStudent(save.id, save.activeCampusId, stage, tutors)
            }
            val now = System.currentTimeMillis()
            val enrollmentFee = newStudents.sumOf { it.tuitionMonthly * 0.5 }
            repository.insertStudents(newStudents)
            repository.upsertSave(save.copy(cash = save.cash + enrollmentFee, lastSimulatedEpochMs = now))
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Matrículas",
                    description = "Matriculación de $count alumnos en ${stage.shortLabel}",
                    amount = enrollmentFee
                )
            )
            postBanner("Matriculados $count alumnos en ${stage.shortLabel}.")
        }
    }

    fun promoteStudent(student: StudentEntity) {
        viewModelScope.launch {
            val stages = EducationStage.entries
            val curIdx = stages.indexOfFirst { it.name == student.stage }
            if (curIdx in 0 until stages.lastIndex) {
                val next = stages[curIdx + 1]
                repository.upsertStudent(
                    student.copy(stage = next.name, tuitionMonthly = next.baseTuitionPerMonth, age = student.age + 1)
                )
                postBanner("${student.fullName} promocionado a ${next.shortLabel}.")
            } else {
                graduateStudent(student)
            }
        }
    }

    fun graduateStudent(student: StudentEntity) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            repository.upsertStudent(student.copy(status = "ALUMNI"))
            repository.upsertSave(
                save.copy(
                    totalStudentsGraduated = save.totalStudentsGraduated + 1,
                    reputation = (save.reputation + 0.35).coerceAtMost(100.0)
                )
            )
            postBanner("¡${student.fullName} se ha graduado!")
        }
    }

    fun dropStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.upsertStudent(student.copy(status = "DROPPED"))
            postBanner("Baja tramitada para ${student.fullName}.")
        }
    }

    fun toggleStageEnabled(stage: EducationStage) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val current = save.enabledStagesCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (current.contains(stage.name)) {
                if (current.size > 1) current.remove(stage.name)
            } else {
                current.add(stage.name)
            }
            repository.upsertSave(save.copy(enabledStagesCsv = current.joinToString(",")))
        }
    }

    fun hireStaff(role: StaffRole) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val hiringFee = role.monthlySalary * 0.5
            val isSandbox = save.gameMode == GameMode.SANDBOX.name
            if (!isSandbox && save.cash < hiringFee) {
                postBanner("Fondos insuficientes para contratar ${role.label}.")
                return@launch
            }
            val member = SimulationEngine.generateStaffMember(save.id, save.activeCampusId, role)
            val now = System.currentTimeMillis()
            repository.upsertStaff(member)
            repository.upsertSave(save.copy(cash = if (isSandbox) save.cash else save.cash - hiringFee))
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Contratación",
                    description = "Alta de ${member.fullName} (${role.label})",
                    amount = -hiringFee
                )
            )
            postBanner("Contratado/a: ${member.fullName} (${role.label}).")
        }
    }

    fun fireStaff(member: StaffEntity) {
        viewModelScope.launch {
            repository.deleteStaff(member.id)
            postBanner("Cese tramitado para ${member.fullName}.")
        }
    }

    fun runEvaluationCycle() {
        viewModelScope.launch {
            val active = students.value.filter { it.status == "ACTIVE" }
            if (active.isEmpty()) return@launch
            val avg = active.map { it.averageGrade }.average()
            val passed = active.count { it.averageGrade >= 5.0f }
            val updated = active.map { s ->
                val boost = (Math.random().toFloat() - 0.35f) * 0.6f
                s.copy(averageGrade = (s.averageGrade + boost).coerceIn(1.5f, 10.0f))
            }
            repository.insertStudents(updated)
            val save = activeSave.value ?: return@launch
            repository.insertCommunication(
                CommunicationEntity(
                    id = "com_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    timestampMs = System.currentTimeMillis(),
                    type = "AVISO",
                    title = "Acta de evaluación cerrada",
                    body = "Media general: ${String.format("%.2f", avg)}/10 · Aprobados: $passed/${active.size}."
                )
            )
            postBanner("Evaluación completada: $passed/${active.size} aprobados (media ${String.format("%.1f", avg)}).")
        }
    }

    fun regenerateSchedule() {
        val save = activeSave.value ?: return
        val enabledStages = save.enabledStagesCsv.split(",")
            .mapNotNull { runCatching { EducationStage.valueOf(it) }.getOrNull() }
            .ifEmpty { listOf(EducationStage.PRIM_1, EducationStage.ESO_1) }
        _generatedSchedule.value = SimulationEngine.generateAutoSchedule(
            currentCampusBuildings.value,
            staff.value,
            enabledStages
        )
        postBanner("Horarios generados sin solapamientos.")
    }

    fun recordAttendanceToday() {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val active = students.value.count { it.status == "ACTIVE" }.coerceAtLeast(1)
            val absent = (active * 0.04).toInt().coerceAtLeast(0)
            val late = (active * 0.05).toInt().coerceAtLeast(0)
            val dt = currentGameDateTime.value
            val dateLabel = dt?.formattedDate ?: "Hoy"
            repository.insertAttendance(
                AttendanceRecordEntity(
                    id = "att_${System.currentTimeMillis()}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    dateLabel = dateLabel,
                    presentCount = (active - absent - late).coerceAtLeast(0),
                    absentCount = absent,
                    lateCount = late,
                    justifiedCount = (absent / 2)
                )
            )
            postBanner("Asistencia registrada para $dateLabel.")
        }
    }

    fun createAndScheduleEvent(title: String, category: EventCategory, budget: Double, location: String) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val ev = AcademicEventEntity(
                id = "ev_${UUID.randomUUID().toString().take(8)}",
                saveId = save.id,
                campusId = save.activeCampusId,
                title = title.ifBlank { "Evento ${category.label}" },
                category = category.name,
                scheduledDayOffset = 2,
                durationHours = 3,
                locationName = location.ifBlank { "Campus Central" },
                participantsCount = students.value.count { it.status == "ACTIVE" }.coerceAtLeast(15),
                budget = budget,
                responsibleStaff = "Dirección",
                status = "UPCOMING"
            )
            repository.upsertEvent(ev)
            postBanner("Evento programado: ${ev.title}")
        }
    }

    fun holdEventNow(event: AcademicEventEntity) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val isSandbox = save.gameMode == GameMode.SANDBOX.name
            if (!isSandbox && save.cash < event.budget) {
                postBanner("Presupuesto insuficiente para celebrar este evento.")
                return@launch
            }
            val now = System.currentTimeMillis()
            val repGain = 2.0 + (event.participantsCount / 100.0)
            repository.upsertEvent(event.copy(status = "COMPLETED"))
            repository.upsertSave(
                save.copy(
                    cash = if (isSandbox) save.cash else save.cash - event.budget,
                    reputation = (save.reputation + repGain).coerceAtMost(100.0),
                    totalEventsHeld = save.totalEventsHeld + 1,
                    lastSimulatedEpochMs = now
                )
            )
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Eventos",
                    description = "Celebración: ${event.title}",
                    amount = -event.budget
                )
            )
            postBanner("Evento celebrado con éxito (+${String.format("%.1f", repGain)} reputación).")
        }
    }

    fun toggleResearchFunding(project: ResearchProjectEntity, node: ResearchNode) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            if (project.completed) return@launch
            val newFunded = !project.funded
            if (newFunded && project.progressPoints <= 0.1) {
                val isSandbox = save.gameMode == GameMode.SANDBOX.name
                if (!isSandbox && save.cash < node.cost) {
                    postBanner("Fondos insuficientes para financiar ${node.title}.")
                    return@launch
                }
                repository.upsertSave(save.copy(cash = if (isSandbox) save.cash else save.cash - node.cost))
                repository.insertTransaction(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().take(8)}",
                        saveId = save.id,
                        campusId = save.activeCampusId,
                        timestampMs = System.currentTimeMillis(),
                        category = "Investigación",
                        description = "Financiación inicial: ${node.title}",
                        amount = -node.cost
                    )
                )
            }
            val boost = if (newFunded) 22.0 + SimulationEngine.calculateResearchPower(currentCampusBuildings.value, staff.value) * 2.0 else 0.0
            val nextProg = (project.progressPoints + boost).coerceAtMost(project.requiredPoints)
            val completed = nextProg >= project.requiredPoints
            repository.upsertResearch(
                project.copy(
                    funded = newFunded,
                    progressPoints = nextProg,
                    completed = completed,
                    publications = if (completed) project.publications + 1 else project.publications,
                    patents = if (completed) project.patents + 1 else project.patents
                )
            )
            if (completed) {
                repository.upsertSave(
                    save.copy(
                        cash = save.cash + node.grantReward,
                        reputation = (save.reputation + node.reputationReward).coerceAtMost(100.0)
                    )
                )
                postBanner("¡Investigación completada! ${node.title} (+${SimulationEngine.formatCurrency(node.grantReward)})")
            } else {
                postBanner(if (newFunded) "Investigación activada: ${node.title}" else "Investigación pausada.")
            }
        }
    }

    fun takeLoan(amount: Double) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val now = System.currentTimeMillis()
            repository.upsertSave(save.copy(cash = save.cash + amount, loanBalance = save.loanBalance + amount))
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Préstamo",
                    description = "Financiación bancaria concedida",
                    amount = amount
                )
            )
            postBanner("Préstamo recibido: ${SimulationEngine.formatCurrency(amount)}.")
        }
    }

    fun repayLoan(amount: Double) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val pay = amount.coerceAtMost(save.loanBalance).coerceAtMost(save.cash)
            if (pay <= 0.0) return@launch
            val now = System.currentTimeMillis()
            repository.upsertSave(save.copy(cash = save.cash - pay, loanBalance = save.loanBalance - pay))
            repository.insertTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = now,
                    category = "Préstamo",
                    description = "Amortización de deuda",
                    amount = -pay
                )
            )
            postBanner("Deuda amortizada: ${SimulationEngine.formatCurrency(pay)}.")
        }
    }

    fun openCampusInCity(preset: GlobalCityPreset) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val created = repository.openGlobalCampus(save, preset)
            if (created == null) {
                postBanner("Fondos insuficientes para abrir campus en ${preset.city}.")
            } else {
                repository.upsertSave(save.copy(activeCampusId = created.id))
                postBanner("¡Campus internacional abierto en ${preset.city}!")
            }
        }
    }

    fun switchCampus(campusId: String) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            repository.upsertSave(save.copy(activeCampusId = campusId))
            _selectedBuildingId.value = null
            _cameraResetTrigger.value += 1
        }
    }

    fun setWeather(weather: WeatherType) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            val dt = currentGameDateTime.value
            val temp = (dt?.season?.baseTempC ?: 15) + when (weather) {
                WeatherType.SNOW -> -9
                WeatherType.STORM -> -4
                WeatherType.RAIN -> -2
                WeatherType.SUNNY -> 3
                else -> 0
            }
            repository.upsertSave(save.copy(weatherType = weather.name, temperatureC = temp))
        }
    }

    fun markCommRead(id: String) {
        viewModelScope.launch { repository.markCommunicationRead(id) }
    }

    fun sendCircular(title: String, body: String) {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            repository.insertCommunication(
                CommunicationEntity(
                    id = "com_${UUID.randomUUID().toString().take(8)}",
                    saveId = save.id,
                    timestampMs = System.currentTimeMillis(),
                    type = "CIRCULAR",
                    title = title.ifBlank { "Circular institucional" },
                    body = body.ifBlank { "Comunicado enviado a toda la comunidad educativa." }
                )
            )
            postBanner("Circular enviada a la comunidad.")
        }
    }

    fun updateQuality(quality: GraphicQuality) {
        viewModelScope.launch { settingsStore.setQuality(quality) }
    }

    fun updateShadows(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShadows(enabled) }
    }

    fun updateMaxCharacters(count: Int) {
        viewModelScope.launch { settingsStore.setMaxCharacters(count) }
    }

    fun updateDayNightOverride(followRealTime: Boolean, manualHour: Float) {
        viewModelScope.launch { settingsStore.setDayNightOverride(followRealTime, manualHour) }
    }

    fun updateNotificationPref(key: String, enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotificationPref(key, enabled) }
    }

    fun saveSnapshotNow() {
        viewModelScope.launch {
            val save = activeSave.value ?: return@launch
            tickEconomyAndSave(System.currentTimeMillis())
            postBanner("Partida guardada localmente (${save.institutionName}).")
        }
    }

    private suspend fun tickEconomyAndSave(now: Long) {
        val save = activeSave.value ?: return
        val blds = currentCampusBuildings.value
        val stus = students.value
        val stf = staff.value
        val res = research.value
        val solarDone = res.any { it.nodeId == "res_solar_campus" && it.completed }
        val weather = runCatching { WeatherType.valueOf(save.weatherType) }.getOrDefault(WeatherType.SUNNY)
        val inc = SimulationEngine.calculateDailyIncome(stus, blds, save.reputation)
        val exp = SimulationEngine.calculateDailyExpenses(stf, blds, save.loanBalance, weather, solarDone)
        repository.upsertSave(
            save.copy(
                lastSimulatedEpochMs = now,
                dailyIncomeEstimate = inc,
                dailyExpenseEstimate = exp
            )
        )
    }

    /** Complete verifiable progress reset for active save game only (preserves global settings & other saves). */
    fun resetActiveProgressCompletely() {
        viewModelScope.launch {
            val saveId = _activeSaveId.value ?: return@launch
            repository.deleteSaveCompletely(saveId)
            settingsStore.setActiveSaveId(null)
            _activeSaveId.value = null
            _selectedBuildingId.value = null
            _buildTool.value = BuildTool.NONE
            _offlineReport.value = null
            _activeTab.value = MainHudTab.CAMPUS
            _destination.value = AppDestination.NewGame
            postBanner("Progreso eliminado por completo. Crea una nueva partida.")
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun postBanner(msg: String) {
        _statusBanner.value = msg
        viewModelScope.launch {
            delay(3200L)
            if (_statusBanner.value == msg) _statusBanner.value = null
        }
    }
}
