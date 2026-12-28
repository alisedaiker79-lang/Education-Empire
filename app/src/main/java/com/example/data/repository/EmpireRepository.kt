package com.example.data.repository

import com.example.data.db.*
import com.example.domain.model.*
import com.example.domain.simulation.SimulationEngine
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class EmpireRepository(private val dao: EmpireDao) {
    val allSaves: Flow<List<SaveGameEntity>> = dao.observeAllSaves()

    fun observeSave(saveId: String) = dao.observeSave(saveId)
    fun observeCampuses(saveId: String) = dao.observeCampuses(saveId)
    fun observePlots(saveId: String, campusId: String) = dao.observePlots(saveId, campusId)
    fun observeBuildings(saveId: String, campusId: String) = dao.observeBuildings(saveId, campusId)
    fun observeStudents(saveId: String) = dao.observeStudents(saveId)
    fun observeStaff(saveId: String) = dao.observeStaff(saveId)
    fun observeEvents(saveId: String) = dao.observeEvents(saveId)
    fun observeTransactions(saveId: String) = dao.observeTransactions(saveId)
    fun observeResearch(saveId: String) = dao.observeResearch(saveId)
    fun observeCommunications(saveId: String) = dao.observeCommunications(saveId)
    fun observeAttendance(saveId: String) = dao.observeAttendance(saveId)

    suspend fun getSave(saveId: String) = dao.getSave(saveId)
    suspend fun getCampuses(saveId: String) = dao.getCampuses(saveId)
    suspend fun getPlots(saveId: String, campusId: String) = dao.getPlots(saveId, campusId)
    suspend fun getAllBuildings(saveId: String) = dao.getAllBuildingsForSave(saveId)
    suspend fun getStudents(saveId: String) = dao.getStudents(saveId)
    suspend fun getStaff(saveId: String) = dao.getStaff(saveId)
    suspend fun getEvents(saveId: String) = dao.getEvents(saveId)
    suspend fun getResearch(saveId: String) = dao.getResearch(saveId)

    suspend fun createNewSave(
        institutionName: String,
        startYear: Int,
        mode: GameMode,
        cityPreset: GlobalCityPreset,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SaveGameEntity {
        val bundle = SimulationEngine.createInitialWorld(
            institutionName = institutionName.trim().ifBlank { "Academia Imperial" },
            startYear = startYear,
            mode = mode,
            cityPreset = cityPreset,
            nowEpochMs = nowEpochMs
        )
        dao.upsertSave(bundle.save)
        dao.insertCampuses(bundle.campuses)
        dao.insertPlots(bundle.plots)
        dao.insertBuildings(bundle.buildings)
        dao.insertStudents(bundle.students)
        dao.insertStaff(bundle.staff)
        dao.insertEvents(bundle.events)
        dao.insertTransactions(bundle.transactions)
        dao.insertResearch(bundle.research)
        dao.insertCommunication(bundle.welcomeComm)
        dao.insertAttendance(bundle.initialAttendance)
        return bundle.save
    }

    suspend fun upsertSave(save: SaveGameEntity) = dao.upsertSave(save)
    suspend fun updatePlot(plot: LandPlotEntity) = dao.updatePlot(plot)
    suspend fun upsertBuilding(building: BuildingEntity) = dao.upsertBuilding(building)
    suspend fun deleteBuilding(id: String) = dao.deleteBuildingById(id)
    suspend fun upsertStudent(student: StudentEntity) = dao.upsertStudent(student)
    suspend fun insertStudents(list: List<StudentEntity>) = dao.insertStudents(list)
    suspend fun upsertStaff(staff: StaffEntity) = dao.upsertStaff(staff)
    suspend fun deleteStaff(id: String) = dao.deleteStaffById(id)
    suspend fun upsertEvent(event: AcademicEventEntity) = dao.upsertEvent(event)
    suspend fun insertEvents(list: List<AcademicEventEntity>) = dao.insertEvents(list)
    suspend fun insertTransaction(tx: TransactionEntity) = dao.insertTransaction(tx)
    suspend fun insertTransactions(list: List<TransactionEntity>) = dao.insertTransactions(list)
    suspend fun upsertResearch(project: ResearchProjectEntity) = dao.upsertResearch(project)
    suspend fun insertCommunication(comm: CommunicationEntity) = dao.insertCommunication(comm)
    suspend fun markCommunicationRead(id: String) = dao.markCommunicationRead(id)
    suspend fun insertAttendance(record: AttendanceRecordEntity) = dao.insertAttendance(record)

    suspend fun openGlobalCampus(
        save: SaveGameEntity,
        preset: GlobalCityPreset,
        nowEpochMs: Long = System.currentTimeMillis()
    ): CampusEntity? {
        val isSandbox = save.gameMode == GameMode.SANDBOX.name
        if (!isSandbox && save.cash < preset.openCost) return null
        val campusId = "cmp_${UUID.randomUUID().toString().take(8)}"
        val campus = CampusEntity(
            id = campusId,
            saveId = save.id,
            name = "${save.institutionName} ${preset.city}",
            country = preset.country,
            city = preset.city,
            budget = if (isSandbox) 5_000_000.0 else 80_000.0,
            reputation = (save.reputation * 0.85).coerceAtLeast(15.0),
            mapXFraction = preset.mapXFraction,
            mapYFraction = preset.mapYFraction
        )
        val plots = SimulationEngine.createPlotsForCampus(save.id, campusId)
        val starter = BuildingEntity(
            id = "bld_${UUID.randomUUID().toString().take(8)}",
            saveId = save.id,
            campusId = campusId,
            facilityType = FacilityType.CLASSROOM.name,
            customName = "Pabellón Fundacional ${preset.city}",
            gridX = 9,
            gridZ = 9,
            rotationDeg = 0,
            floors = 2,
            facadeColorHex = FacilityType.CLASSROOM.facadeColorHex,
            builtAtEpochMs = nowEpochMs
        )
        val updatedSave = save.copy(
            cash = if (isSandbox) save.cash else save.cash - preset.openCost,
            reputation = (save.reputation + 4.0).coerceAtMost(100.0)
        )
        dao.insertCampuses(listOf(campus))
        dao.insertPlots(plots)
        dao.upsertBuilding(starter)
        dao.upsertSave(updatedSave)
        dao.insertTransaction(
            TransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                saveId = save.id,
                campusId = campusId,
                timestampMs = nowEpochMs,
                category = "Expansión mundial",
                description = "Apertura de sede en ${preset.city}, ${preset.country}",
                amount = -preset.openCost
            )
        )
        dao.insertCommunication(
            CommunicationEntity(
                id = "com_${UUID.randomUUID().toString().take(8)}",
                saveId = save.id,
                timestampMs = nowEpochMs,
                type = "INSTITUCIONAL",
                title = "Nueva sede internacional en ${preset.city}",
                body = "Se ha inaugurado el campus en ${preset.city} (${preset.country}). Ya puedes construir y matricular alumnado."
            )
        )
        return campus
    }

    suspend fun deleteSaveCompletely(saveId: String) {
        dao.purgeSaveCompletely(saveId)
    }
}
