package com.example.report.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentDao {
    @Query("SELECT * FROM equipment ORDER BY tag ASC")
    fun observeAll(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment ORDER BY tag ASC")
    suspend fun getAll(): List<EquipmentEntity>

    @Query("SELECT COUNT(*) FROM equipment")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EquipmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EquipmentEntity>)

    @Query("DELETE FROM equipment WHERE tag = :tag")
    suspend fun deleteByTag(tag: String)
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY CAST(code_no AS INTEGER) ASC, name ASC")
    fun observeAll(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees ORDER BY CAST(code_no AS INTEGER) ASC, name ASC")
    suspend fun getAll(): List<EmployeeEntity>

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EmployeeEntity>)

    @Query("DELETE FROM employees WHERE code_no = :codeNo")
    suspend fun deleteByCode(codeNo: String)
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports WHERE report_date = :date ORDER BY daily_seq ASC, id ASC")
    suspend fun getByDate(date: String): List<ReportEntity>

    @Query("SELECT * FROM reports WHERE LOWER(equipment_tag) = LOWER(:tag) OR LOWER(additional_equipment) LIKE '%' || LOWER(:tag) || '%' ORDER BY report_date DESC, daily_seq DESC, id DESC")
    suspend fun getByEquipmentTag(tag: String): List<ReportEntity>

    @Query("SELECT * FROM reports WHERE (LOWER(equipment_tag) = LOWER(:tag) OR LOWER(additional_equipment) LIKE '%' || LOWER(:tag) || '%') AND work_type = :workType ORDER BY report_date DESC, daily_seq DESC, id DESC")
    suspend fun getByEquipmentTagAndWorkType(tag: String, workType: String): List<ReportEntity>

    @Query("""
        SELECT DISTINCT r.* FROM reports r
        INNER JOIN report_technicians rt ON rt.report_id = r.id
        WHERE (LOWER(rt.code_no) = LOWER(:codeNo) OR (rt.sap_no != '' AND LOWER(rt.sap_no) = LOWER(:sapOrCode)))
        ORDER BY r.report_date DESC, r.daily_seq DESC, r.id DESC
    """)
    suspend fun getByEmployee(codeNo: String, sapOrCode: String): List<ReportEntity>

    @Query("SELECT * FROM reports ORDER BY id ASC")
    suspend fun getAll(): List<ReportEntity>

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReportEntity?

    @Query("SELECT COALESCE(MAX(daily_seq), 0) FROM reports WHERE report_date = :date")
    suspend fun getMaxSeqForDate(date: String): Int

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun countAll(): Int

    @Query("SELECT DISTINCT equipment_tag FROM reports WHERE TRIM(equipment_tag) != '' ORDER BY equipment_tag ASC")
    suspend fun getTagsWithReports(): List<String>

    @Query("SELECT * FROM reports WHERE LOWER(motor_serial_number) = LOWER(:serial) ORDER BY report_date DESC, daily_seq DESC, id DESC")
    suspend fun getByMotorSerial(serial: String): List<ReportEntity>

    @Insert
    suspend fun insert(report: ReportEntity): Long

    @Update
    suspend fun update(report: ReportEntity)

    @Query("UPDATE reports SET daily_seq = :seq WHERE id = :id")
    suspend fun updateSeq(id: Long, seq: Int)

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reports")
    suspend fun deleteAll()
}

@Dao
interface ReportTechnicianDao {
    @Query("SELECT * FROM report_technicians WHERE report_id IN (:reportIds) ORDER BY position_order ASC, id ASC")
    suspend fun getForReports(reportIds: List<Long>): List<ReportTechnicianEntity>

    @Query("SELECT * FROM report_technicians ORDER BY id ASC")
    suspend fun getAll(): List<ReportTechnicianEntity>

    @Insert
    suspend fun insertAll(techs: List<ReportTechnicianEntity>)

    @Query("DELETE FROM report_technicians WHERE report_id = :reportId")
    suspend fun deleteForReport(reportId: Long)

    @Query("DELETE FROM report_technicians")
    suspend fun deleteAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance WHERE employee_code = :code AND (:fromDate IS NULL OR attendance_date >= :fromDate) AND (:toDate IS NULL OR attendance_date <= :toDate) ORDER BY attendance_date DESC")
    suspend fun getForEmployee(code: String, fromDate: String?, toDate: String?): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE attendance_date = :date ORDER BY employee_code ASC")
    suspend fun getForDate(date: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE attendance_date >= :fromDate AND attendance_date <= :toDate ORDER BY employee_code ASC, attendance_date ASC")
    suspend fun getInRange(fromDate: String, toDate: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance ORDER BY id ASC")
    suspend fun getAll(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<AttendanceEntity>)
}

@Dao
interface LubricationDao {
    @Query("SELECT * FROM lubrication ORDER BY tag ASC LIMIT 150")
    suspend fun getAll(): List<LubricationEntity>

    @Query("SELECT * FROM lubrication ORDER BY tag ASC")
    suspend fun getAllUnbounded(): List<LubricationEntity>

    @Query("SELECT * FROM lubrication WHERE LOWER(tag) = LOWER(:tag) LIMIT 1")
    suspend fun getByTag(tag: String): LubricationEntity?

    @Query("SELECT COUNT(*) FROM lubrication")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LubricationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<LubricationEntity>)

    @Query("UPDATE lubrication SET last_grease_at = :timestamp, updated_at = :timestamp WHERE tag = :tag")
    suspend fun confirmLubrication(tag: String, timestamp: String)
}

@Dao
interface EvaluationDao {
    @Query("SELECT * FROM evaluations WHERE LOWER(employee_code) = LOWER(:code) LIMIT 1")
    suspend fun getForEmployee(code: String): EvaluationEntity?

    @Query("SELECT * FROM evaluations")
    suspend fun getAll(): List<EvaluationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(eval: EvaluationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(evals: List<EvaluationEntity>)
}

@Dao
interface WorkCategoryDao {
    @Query("SELECT * FROM work_categories ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<WorkCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: WorkCategoryEntity): Long

    @Update
    suspend fun update(item: WorkCategoryEntity)

    @Query("UPDATE work_categories SET is_active = 0, updated_at = :updatedAt WHERE id = :id")
    suspend fun deactivate(id: Long, updatedAt: String)
}

@Dao
interface VibrationDao {
    @Query("SELECT * FROM vibration_records ORDER BY recorded_at DESC, id DESC LIMIT 200")
    suspend fun getAll(): List<VibrationRecordEntity>

    @Query("SELECT * FROM vibration_records ORDER BY id ASC")
    suspend fun getAllUnbounded(): List<VibrationRecordEntity>

    @Query("SELECT * FROM vibration_records WHERE LOWER(equipment_tag) = LOWER(:tag) ORDER BY recorded_at DESC, id DESC")
    suspend fun getByTag(tag: String): List<VibrationRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: VibrationRecordEntity): Long

    @Query("DELETE FROM vibration_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface InsulationTestDao {
    @Query("SELECT * FROM insulation_tests ORDER BY test_date DESC, id DESC LIMIT 200")
    suspend fun getAll(): List<InsulationTestEntity>

    @Query("SELECT * FROM insulation_tests ORDER BY id ASC")
    suspend fun getAllUnbounded(): List<InsulationTestEntity>

    @Query("SELECT * FROM insulation_tests WHERE LOWER(equipment_tag) = LOWER(:tag) ORDER BY test_date DESC, id DESC")
    suspend fun getByTag(tag: String): List<InsulationTestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: InsulationTestEntity): Long

    @Query("DELETE FROM insulation_tests WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScheduledTaskDao {
    @Query("SELECT * FROM maintenance_schedule ORDER BY scheduled_date ASC, is_completed ASC, id DESC")
    suspend fun getAll(): List<ScheduledTaskEntity>

    @Query("SELECT * FROM maintenance_schedule WHERE scheduled_date = :date ORDER BY is_completed ASC, id DESC")
    suspend fun getByDate(date: String): List<ScheduledTaskEntity>

    @Query("SELECT * FROM maintenance_schedule WHERE is_completed = 0 AND reminder_enabled = 1 ORDER BY scheduled_date ASC")
    suspend fun getPendingWithReminders(): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ScheduledTaskEntity): Long

    @Query("UPDATE maintenance_schedule SET is_completed = :completed, updated_at = :updatedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Int, updatedAt: String)

    @Query("DELETE FROM maintenance_schedule WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ThermalInspectionDao {
    @Query("SELECT * FROM thermal_inspections ORDER BY inspection_date DESC, id DESC LIMIT 200")
    suspend fun getAll(): List<ThermalInspectionEntity>

    @Query("SELECT * FROM thermal_inspections ORDER BY id ASC")
    suspend fun getAllUnbounded(): List<ThermalInspectionEntity>

    @Query("SELECT * FROM thermal_inspections WHERE status IN ('WARNING', 'CRITICAL') ORDER BY inspection_date DESC, id DESC")
    suspend fun getAlertItems(): List<ThermalInspectionEntity>

    @Query("SELECT COUNT(*) FROM thermal_inspections")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ThermalInspectionEntity): Long

    @Query("DELETE FROM thermal_inspections WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MotorMapDao {
    @Query("SELECT * FROM motor_map ORDER BY updated_at DESC, serial_number ASC")
    suspend fun getAll(): List<MotorMapEntity>

    @Query("SELECT * FROM motor_map WHERE LOWER(serial_number) = LOWER(:serial) LIMIT 1")
    suspend fun getBySerial(serial: String): MotorMapEntity?

    @Query("SELECT * FROM motor_map WHERE LOWER(linked_tags) LIKE '%' || LOWER(:tag) || '%' ORDER BY serial_number ASC")
    suspend fun findByTag(tag: String): List<MotorMapEntity>

    @Query("SELECT COUNT(*) FROM motor_map")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MotorMapEntity)

    @Query("DELETE FROM motor_map WHERE serial_number = :serial")
    suspend fun deleteBySerial(serial: String)
}

@Dao
interface ContactMemberDao {
    @Query("SELECT * FROM contact_members ORDER BY name COLLATE NOCASE ASC, id ASC")
    suspend fun getAll(): List<ContactMemberEntity>

    @Query("SELECT * FROM contact_members WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ContactMemberEntity?

    @Query("SELECT COUNT(*) FROM contact_members")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContactMemberEntity): Long

    @Query("DELETE FROM contact_members WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE contact_members SET parent_id = NULL WHERE parent_id = :parentId")
    suspend fun clearChildrenParent(parentId: Long)

    @Query("DELETE FROM contact_members")
    suspend fun deleteAll()
}

