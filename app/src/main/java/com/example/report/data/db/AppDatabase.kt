package com.example.report.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        VibrationRecordEntity::class,
        InsulationTestEntity::class,
        ScheduledTaskEntity::class,
        ThermalInspectionEntity::class,
        MotorMapEntity::class,
        ContactMemberEntity::class,
    ],
    version = 6,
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
    abstract fun vibrationDao(): VibrationDao
    abstract fun insulationTestDao(): InsulationTestDao
    abstract fun scheduledTaskDao(): ScheduledTaskDao
    abstract fun thermalInspectionDao(): ThermalInspectionDao
    abstract fun motorMapDao(): MotorMapDao
    abstract fun contactMemberDao(): ContactMemberDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Equipment new fields (preserving all existing records)
                db.execSQL("ALTER TABLE equipment ADD COLUMN serial_number TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE equipment ADD COLUMN sap_code TEXT NOT NULL DEFAULT ''")

                // Lubrication batch-dose scheduling fields
                db.execSQL("ALTER TABLE lubrication ADD COLUMN total_quantity_grams REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN dose_quantity_grams REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN total_doses INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN completed_doses INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN dose_interval_hours REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN first_dose_at TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN second_dose_at TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN next_dose_at TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lubrication ADD COLUMN dose_history TEXT NOT NULL DEFAULT '[]'")

                // Vibration monitoring table (ISO 20816-3)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vibration_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `equipment_tag` TEXT NOT NULL,
                        `equipment_name` TEXT NOT NULL DEFAULT '',
                        `recorded_date` TEXT NOT NULL,
                        `recorded_at` TEXT NOT NULL,
                        `machine_group` TEXT NOT NULL DEFAULT 'GROUP_2',
                        `foundation` TEXT NOT NULL DEFAULT 'RIGID',
                        `velocity_mms` REAL NOT NULL DEFAULT 0.0,
                        `velocity_nde_mms` REAL NOT NULL DEFAULT 0.0,
                        `acceleration_g` REAL NOT NULL DEFAULT 0.0,
                        `acceleration_nde_g` REAL NOT NULL DEFAULT 0.0,
                        `displacement_um` REAL NOT NULL DEFAULT 0.0,
                        `bearing_temp_c` TEXT NOT NULL DEFAULT '',
                        `overall_zone` TEXT NOT NULL DEFAULT 'NORMAL',
                        `notes` TEXT NOT NULL DEFAULT '',
                        `created_at` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vibration_records_equipment_tag` ON `vibration_records` (`equipment_tag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vibration_records_recorded_date` ON `vibration_records` (`recorded_date`)")

                // Insulation test table (Megger / DAR / Continuity)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `insulation_tests` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `equipment_tag` TEXT NOT NULL,
                        `equipment_name` TEXT NOT NULL DEFAULT '',
                        `test_date` TEXT NOT NULL,
                        `test_voltage` TEXT NOT NULL DEFAULT '1000V',
                        `temperature_c` TEXT NOT NULL DEFAULT '',
                        `tester_name` TEXT NOT NULL DEFAULT '',
                        `ue_value` TEXT NOT NULL DEFAULT '',
                        `ue_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `ue_dar` TEXT NOT NULL DEFAULT '',
                        `ve_value` TEXT NOT NULL DEFAULT '',
                        `ve_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `ve_dar` TEXT NOT NULL DEFAULT '',
                        `we_value` TEXT NOT NULL DEFAULT '',
                        `we_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `we_dar` TEXT NOT NULL DEFAULT '',
                        `uv_value` TEXT NOT NULL DEFAULT '',
                        `uv_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `uv_dar` TEXT NOT NULL DEFAULT '',
                        `vw_value` TEXT NOT NULL DEFAULT '',
                        `vw_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `vw_dar` TEXT NOT NULL DEFAULT '',
                        `wu_value` TEXT NOT NULL DEFAULT '',
                        `wu_unit` TEXT NOT NULL DEFAULT 'MΩ',
                        `wu_dar` TEXT NOT NULL DEFAULT '',
                        `cont_u1_u2` TEXT NOT NULL DEFAULT '',
                        `cont_v1_v2` TEXT NOT NULL DEFAULT '',
                        `cont_w1_w2` TEXT NOT NULL DEFAULT '',
                        `cont_status` TEXT NOT NULL DEFAULT 'PASS',
                        `notes` TEXT NOT NULL DEFAULT '',
                        `created_at` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_insulation_tests_equipment_tag` ON `insulation_tests` (`equipment_tag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_insulation_tests_test_date` ON `insulation_tests` (`test_date`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `maintenance_schedule` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `scheduled_date` TEXT NOT NULL,
                        `task_type` TEXT NOT NULL DEFAULT 'PM',
                        `equipment_tag` TEXT NOT NULL DEFAULT '',
                        `equipment_name` TEXT NOT NULL DEFAULT '',
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL DEFAULT '',
                        `is_completed` INTEGER NOT NULL DEFAULT 0,
                        `reminder_enabled` INTEGER NOT NULL DEFAULT 1,
                        `created_at` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_schedule_scheduled_date` ON `maintenance_schedule` (`scheduled_date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_schedule_equipment_tag` ON `maintenance_schedule` (`equipment_tag`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reports ADD COLUMN additional_equipment TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE reports ADD COLUMN notes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_de_v_mms REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_de_h_mms REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_de_a_mms REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_nde_v_mms REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_nde_h_mms REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN velocity_nde_a_mms REAL NOT NULL DEFAULT 0.0")

                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_de_v_g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_de_h_g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_de_a_g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_nde_v_g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_nde_h_g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE vibration_records ADD COLUMN acceleration_nde_a_g REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `thermal_inspections` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `inspection_date` TEXT NOT NULL,
                        `equipment_tag` TEXT NOT NULL DEFAULT '',
                        `equipment_name` TEXT NOT NULL,
                        `location` TEXT NOT NULL DEFAULT '',
                        `power_rating` TEXT NOT NULL DEFAULT '',
                        `target_type` TEXT NOT NULL DEFAULT 'MOTOR',
                        `max_temp_c` TEXT NOT NULL DEFAULT '',
                        `ambient_temp_c` TEXT NOT NULL DEFAULT '',
                        `status` TEXT NOT NULL DEFAULT 'NORMAL',
                        `engineer_name` TEXT NOT NULL DEFAULT '',
                        `photo_paths` TEXT NOT NULL DEFAULT '[]',
                        `notes` TEXT NOT NULL DEFAULT '',
                        `created_at` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_thermal_inspections_inspection_date` ON `thermal_inspections` (`inspection_date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_thermal_inspections_equipment_tag` ON `thermal_inspections` (`equipment_tag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_thermal_inspections_status` ON `thermal_inspections` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `motor_map` (
                        `serial_number` TEXT NOT NULL,
                        `kw` TEXT NOT NULL DEFAULT '',
                        `voltage` TEXT NOT NULL DEFAULT '',
                        `amps` TEXT NOT NULL DEFAULT '',
                        `rpm` TEXT NOT NULL DEFAULT '',
                        `frame` TEXT NOT NULL DEFAULT '',
                        `make` TEXT NOT NULL DEFAULT '',
                        `bearing_de` TEXT NOT NULL DEFAULT '',
                        `bearing_nde` TEXT NOT NULL DEFAULT '',
                        `linked_tags` TEXT NOT NULL DEFAULT '[]',
                        `notes` TEXT NOT NULL DEFAULT '',
                        `created_at` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL,
                        PRIMARY KEY(`serial_number`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_motor_map_linked_tags` ON `motor_map` (`linked_tags`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contact_members` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL DEFAULT '',
                        `role` TEXT NOT NULL DEFAULT 'TECHNICIAN',
                        `parent_id` INTEGER,
                        `department` TEXT NOT NULL DEFAULT '',
                        `photo_path` TEXT NOT NULL DEFAULT '',
                        `notes` TEXT NOT NULL DEFAULT '',
                        `created_at` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_contact_members_role` ON `contact_members` (`role`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_contact_members_parent_id` ON `contact_members` (`parent_id`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cement_maint_v1.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
