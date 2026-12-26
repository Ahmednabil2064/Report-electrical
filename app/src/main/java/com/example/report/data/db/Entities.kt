package com.example.report.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey val tag: String,
    val description: String = "",
    val type: String = "",
    val kw: String = "",
    val rpm: String = "",
    val amps: String = "",
    val voltage: String = "",
    val frame: String = "",
    @ColumnInfo(name = "bearing_de") val bearingDe: String = "",
    @ColumnInfo(name = "bearing_nde") val bearingNde: String = "",
    @ColumnInfo(name = "grease_type") val greaseType: String = "",
    val make: String = "",
    @ColumnInfo(name = "stock_qty") val stockQty: String = "",
    val notes: String = "",
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey @ColumnInfo(name = "code_no") val codeNo: String,
    @ColumnInfo(name = "sap_no") val sapNo: String = "",
    val name: String = "",
    @ColumnInfo(name = "job_title") val jobTitle: String = "",
    val area: String = "",
)

@Entity(
    tableName = "reports",
    indices = [
        Index(value = ["report_date"]),
        Index(value = ["equipment_tag"]),
    ],
)
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "report_date") val reportDate: String,
    @ColumnInfo(name = "daily_seq") val dailySeq: Int,
    @ColumnInfo(name = "equipment_tag") val equipmentTag: String,
    @ColumnInfo(name = "equipment_name") val equipmentName: String,
    @ColumnInfo(name = "work_type") val workType: String,
    @ColumnInfo(name = "work_details") val workDetails: String,
    @ColumnInfo(name = "motor_serial_number") val motorSerialNumber: String = "",
    val attachments: String = "[]",
    @ColumnInfo(name = "spare_parts") val spareParts: String = "[]",
    @ColumnInfo(name = "safety_compliance") val safetyCompliance: Int = 100,
    @ColumnInfo(name = "instruction_compliance") val instructionCompliance: Int = 100,
    @ColumnInfo(name = "housekeeping_compliance") val housekeepingCompliance: Int = 100,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "report_technicians",
    foreignKeys = [
        ForeignKey(
            entity = ReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["report_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["report_id"]),
        Index(value = ["code_no"]),
        Index(value = ["sap_no"]),
    ],
)
data class ReportTechnicianEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "report_id") val reportId: Long,
    @ColumnInfo(name = "code_no") val codeNo: String,
    @ColumnInfo(name = "sap_no") val sapNo: String = "",
    val name: String,
    @ColumnInfo(name = "job_title") val jobTitle: String = "",
    @ColumnInfo(name = "performance_score") val performanceScore: Int = 100,
    @ColumnInfo(name = "safety_compliance") val safetyCompliance: Int = 100,
    @ColumnInfo(name = "instruction_compliance") val instructionCompliance: Int = 100,
    @ColumnInfo(name = "housekeeping_compliance") val housekeepingCompliance: Int = 100,
    @ColumnInfo(name = "position_order") val positionOrder: Int = 0,
)

@Entity(
    tableName = "attendance",
    indices = [
        Index(value = ["employee_code", "attendance_date"], unique = true),
    ],
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "employee_code") val employeeCode: String,
    @ColumnInfo(name = "attendance_date") val attendanceDate: String,
    val status: String,
    @ColumnInfo(name = "shift_from") val shiftFrom: String = "",
    @ColumnInfo(name = "shift_to") val shiftTo: String = "",
    val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(tableName = "lubrication")
data class LubricationEntity(
    @PrimaryKey val tag: String,
    @ColumnInfo(name = "equipment_name") val equipmentName: String = "",
    @ColumnInfo(name = "bearing_front") val bearingFront: String = "",
    @ColumnInfo(name = "bearing_rear") val bearingRear: String = "",
    @ColumnInfo(name = "interval_hours") val intervalHours: Double = 0.0,
    @ColumnInfo(name = "last_grease_at") val lastGreaseAt: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(tableName = "evaluations")
data class EvaluationEntity(
    @PrimaryKey @ColumnInfo(name = "employee_code") val employeeCode: String,
    val score: Int = 0,
    val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "work_categories",
    indices = [Index(value = ["name"], unique = true)],
)
data class WorkCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "is_active") val isActive: Int = 1,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)
