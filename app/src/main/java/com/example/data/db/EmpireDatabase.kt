package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SaveGameEntity::class,
        CampusEntity::class,
        LandPlotEntity::class,
        BuildingEntity::class,
        StudentEntity::class,
        StaffEntity::class,
        AcademicEventEntity::class,
        TransactionEntity::class,
        ResearchProjectEntity::class,
        CommunicationEntity::class,
        AttendanceRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EmpireDatabase : RoomDatabase() {
    abstract fun empireDao(): EmpireDao

    companion object {
        @Volatile
        private var INSTANCE: EmpireDatabase? = null

        fun getInstance(context: Context): EmpireDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EmpireDatabase::class.java,
                    "education_empire.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
