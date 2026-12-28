package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "save_games")
data class SaveGameEntity(
    @PrimaryKey val id: String,
    val institutionName: String,
    val startYear: Int,
    val gameMode: String,
    val realCreatedAtEpochMs: Long,
    val lastSimulatedEpochMs: Long,
    val cash: Double,
    val loanBalance: Double,
    val reputation: Double,
    val researchPoints: Double,
    val activeCampusId: String,
    val weatherType: String,
    val temperatureC: Int,
    val totalStudentsGraduated: Int,
    val totalEventsHeld: Int,
    val schemaVersion: Int = 1,
    val enabledStagesCsv: String = "",
    val dailyIncomeEstimate: Double = 0.0,
    val dailyExpenseEstimate: Double = 0.0
)

@Entity(
    tableName = "campuses",
    indices = [Index("saveId")]
)
data class CampusEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val name: String,
    val country: String,
    val city: String,
    val budget: Double,
    val reputation: Double,
    val gridWidth: Int = 24,
    val gridDepth: Int = 24,
    val mapXFraction: Float = 0.48f,
    val mapYFraction: Float = 0.36f
)

@Entity(
    tableName = "land_plots",
    indices = [Index("saveId"), Index("campusId")]
)
data class LandPlotEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val minX: Int,
    val minZ: Int,
    val sizeX: Int,
    val sizeZ: Int,
    val owned: Boolean,
    val price: Double
)

@Entity(
    tableName = "buildings",
    indices = [Index("saveId"), Index("campusId")]
)
data class BuildingEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val facilityType: String,
    val customName: String,
    val gridX: Int,
    val gridZ: Int,
    val rotationDeg: Int,
    val floors: Int,
    val condition: Float = 100f,
    val facadeColorHex: Long = 0L,
    val isBuilt: Boolean = true,
    val builtAtEpochMs: Long
)

@Entity(
    tableName = "students",
    indices = [Index("saveId"), Index("campusId")]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val fullName: String,
    val age: Int,
    val originCountry: String,
    val stage: String,
    val groupCode: String,
    val tutorName: String,
    val tuitionMonthly: Double,
    val averageGrade: Float,
    val attendanceRate: Float,
    val satisfaction: Float,
    val scholarshipPercent: Int,
    val status: String, // ACTIVE, ALUMNI, DROPPED
    val incidents: Int = 0
)

@Entity(
    tableName = "staff",
    indices = [Index("saveId"), Index("campusId")]
)
data class StaffEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val fullName: String,
    val role: String,
    val specialty: String,
    val qualification: String,
    val experienceYears: Int,
    val monthlySalary: Double,
    val productivity: Float,
    val satisfaction: Float,
    val status: String // ACTIVE, VACATION, LEAVE
)

@Entity(
    tableName = "academic_events",
    indices = [Index("saveId"), Index("campusId")]
)
data class AcademicEventEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val title: String,
    val category: String,
    val scheduledDayOffset: Int,
    val durationHours: Int,
    val locationName: String,
    val participantsCount: Int,
    val budget: Double,
    val responsibleStaff: String,
    val status: String // UPCOMING, COMPLETED
)

@Entity(
    tableName = "transactions",
    indices = [Index("saveId")]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val timestampMs: Long,
    val category: String,
    val description: String,
    val amount: Double // positive = income, negative = expense
)

@Entity(
    tableName = "research_projects",
    indices = [Index("saveId")]
)
data class ResearchProjectEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val nodeId: String,
    val title: String,
    val progressPoints: Double,
    val requiredPoints: Double,
    val funded: Boolean,
    val completed: Boolean,
    val publications: Int = 0,
    val patents: Int = 0
)

@Entity(
    tableName = "communications",
    indices = [Index("saveId")]
)
data class CommunicationEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val timestampMs: Long,
    val type: String, // AVISO, CIRCULAR, TUTORIA, FAMILIA, INSTITUCIONAL
    val title: String,
    val body: String,
    val isRead: Boolean = false
)

@Entity(
    tableName = "attendance_records",
    indices = [Index("saveId"), Index("campusId")]
)
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val saveId: String,
    val campusId: String,
    val dateLabel: String,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val justifiedCount: Int
)
