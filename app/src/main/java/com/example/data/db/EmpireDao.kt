package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpireDao {
    // Save games
    @Query("SELECT * FROM save_games ORDER BY lastSimulatedEpochMs DESC")
    fun observeAllSaves(): Flow<List<SaveGameEntity>>

    @Query("SELECT * FROM save_games WHERE id = :saveId LIMIT 1")
    fun observeSave(saveId: String): Flow<SaveGameEntity?>

    @Query("SELECT * FROM save_games WHERE id = :saveId LIMIT 1")
    suspend fun getSave(saveId: String): SaveGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: SaveGameEntity)

    // Campuses
    @Query("SELECT * FROM campuses WHERE saveId = :saveId")
    fun observeCampuses(saveId: String): Flow<List<CampusEntity>>

    @Query("SELECT * FROM campuses WHERE saveId = :saveId")
    suspend fun getCampuses(saveId: String): List<CampusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampuses(list: List<CampusEntity>)

    // Land plots
    @Query("SELECT * FROM land_plots WHERE saveId = :saveId AND campusId = :campusId")
    fun observePlots(saveId: String, campusId: String): Flow<List<LandPlotEntity>>

    @Query("SELECT * FROM land_plots WHERE saveId = :saveId AND campusId = :campusId")
    suspend fun getPlots(saveId: String, campusId: String): List<LandPlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlots(list: List<LandPlotEntity>)

    @Update
    suspend fun updatePlot(plot: LandPlotEntity)

    // Buildings
    @Query("SELECT * FROM buildings WHERE saveId = :saveId AND campusId = :campusId")
    fun observeBuildings(saveId: String, campusId: String): Flow<List<BuildingEntity>>

    @Query("SELECT * FROM buildings WHERE saveId = :saveId")
    suspend fun getAllBuildingsForSave(saveId: String): List<BuildingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuilding(building: BuildingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildings(list: List<BuildingEntity>)

    @Query("DELETE FROM buildings WHERE id = :id")
    suspend fun deleteBuildingById(id: String)

    // Students
    @Query("SELECT * FROM students WHERE saveId = :saveId")
    fun observeStudents(saveId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE saveId = :saveId")
    suspend fun getStudents(saveId: String): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(list: List<StudentEntity>)

    // Staff
    @Query("SELECT * FROM staff WHERE saveId = :saveId")
    fun observeStaff(saveId: String): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff WHERE saveId = :saveId")
    suspend fun getStaff(saveId: String): List<StaffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(list: List<StaffEntity>)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaffById(id: String)

    // Events
    @Query("SELECT * FROM academic_events WHERE saveId = :saveId ORDER BY scheduledDayOffset ASC")
    fun observeEvents(saveId: String): Flow<List<AcademicEventEntity>>

    @Query("SELECT * FROM academic_events WHERE saveId = :saveId")
    suspend fun getEvents(saveId: String): List<AcademicEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: AcademicEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(list: List<AcademicEventEntity>)

    // Transactions
    @Query("SELECT * FROM transactions WHERE saveId = :saveId ORDER BY timestampMs DESC LIMIT 120")
    fun observeTransactions(saveId: String): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(list: List<TransactionEntity>)

    // Research
    @Query("SELECT * FROM research_projects WHERE saveId = :saveId")
    fun observeResearch(saveId: String): Flow<List<ResearchProjectEntity>>

    @Query("SELECT * FROM research_projects WHERE saveId = :saveId")
    suspend fun getResearch(saveId: String): List<ResearchProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearch(project: ResearchProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResearch(list: List<ResearchProjectEntity>)

    // Communications
    @Query("SELECT * FROM communications WHERE saveId = :saveId ORDER BY timestampMs DESC LIMIT 80")
    fun observeCommunications(saveId: String): Flow<List<CommunicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunication(comm: CommunicationEntity)

    @Query("UPDATE communications SET isRead = 1 WHERE id = :id")
    suspend fun markCommunicationRead(id: String)

    // Attendance
    @Query("SELECT * FROM attendance_records WHERE saveId = :saveId ORDER BY id DESC LIMIT 30")
    fun observeAttendance(saveId: String): Flow<List<AttendanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceRecordEntity)

    // Complete verifiable reset for a single save game (preserves other independent saves!)
    @Query("DELETE FROM attendance_records WHERE saveId = :saveId")
    suspend fun deleteAttendanceForSave(saveId: String)

    @Query("DELETE FROM communications WHERE saveId = :saveId")
    suspend fun deleteCommunicationsForSave(saveId: String)

    @Query("DELETE FROM research_projects WHERE saveId = :saveId")
    suspend fun deleteResearchForSave(saveId: String)

    @Query("DELETE FROM transactions WHERE saveId = :saveId")
    suspend fun deleteTransactionsForSave(saveId: String)

    @Query("DELETE FROM academic_events WHERE saveId = :saveId")
    suspend fun deleteEventsForSave(saveId: String)

    @Query("DELETE FROM staff WHERE saveId = :saveId")
    suspend fun deleteStaffForSave(saveId: String)

    @Query("DELETE FROM students WHERE saveId = :saveId")
    suspend fun deleteStudentsForSave(saveId: String)

    @Query("DELETE FROM buildings WHERE saveId = :saveId")
    suspend fun deleteBuildingsForSave(saveId: String)

    @Query("DELETE FROM land_plots WHERE saveId = :saveId")
    suspend fun deletePlotsForSave(saveId: String)

    @Query("DELETE FROM campuses WHERE saveId = :saveId")
    suspend fun deleteCampusesForSave(saveId: String)

    @Query("DELETE FROM save_games WHERE id = :saveId")
    suspend fun deleteSaveGame(saveId: String)

    @Transaction
    suspend fun purgeSaveCompletely(saveId: String) {
        deleteAttendanceForSave(saveId)
        deleteCommunicationsForSave(saveId)
        deleteResearchForSave(saveId)
        deleteTransactionsForSave(saveId)
        deleteEventsForSave(saveId)
        deleteStaffForSave(saveId)
        deleteStudentsForSave(saveId)
        deleteBuildingsForSave(saveId)
        deletePlotsForSave(saveId)
        deleteCampusesForSave(saveId)
        deleteSaveGame(saveId)
    }
}
