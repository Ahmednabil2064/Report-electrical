package com.example.report.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EquipmentEntity::class,
        EmployeeEntity::class,
        ReportEntity::class,
        ReportTechnicianEntity::class,
        AttendanceEntity::class,
        LubricationEntity::class,
        EvaluationEntity::class,
        WorkCategoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun equipmentDao(): EquipmentDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun reportDao(): ReportDao
    abstract fun reportTechnicianDao(): ReportTechnicianDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun lubricationDao(): LubricationDao
    abstract fun evaluationDao(): EvaluationDao
    abstract fun workCategoryDao(): WorkCategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cement_maint_v1.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
