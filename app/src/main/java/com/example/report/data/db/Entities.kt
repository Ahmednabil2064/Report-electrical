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
    @ColumnInfo(name = "serial_number") val serialNumber: String = "",
    @ColumnInfo(name = "sap_code") val sapCode: String = "",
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
    @ColumnInfo(name = "additional_equipment") val additionalEquipment: String = "[]",
    val notes: String = "",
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
    @ColumnInfo(name = "total_quantity_grams") val totalQuantityGrams: Double = 0.0,
    @ColumnInfo(name = "dose_quantity_grams") val doseQuantityGrams: Double = 0.0,
    @ColumnInfo(name = "total_doses") val totalDoses: Int = 1,
    @ColumnInfo(name = "completed_doses") val completedDoses: Int = 0,
    @ColumnInfo(name = "dose_interval_hours") val doseIntervalHours: Double = 0.0,
    @ColumnInfo(name = "first_dose_at") val firstDoseAt: String = "",
    @ColumnInfo(name = "second_dose_at") val secondDoseAt: String = "",
    @ColumnInfo(name = "next_dose_at") val nextDoseAt: String = "",
    @ColumnInfo(name = "dose_history") val doseHistory: String = "[]",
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

@Entity(
    tableName = "vibration_records",
    indices = [
        Index(value = ["equipment_tag"]),
        Index(value = ["recorded_date"]),
    ],
)
data class VibrationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "equipment_tag") val equipmentTag: String,
    @ColumnInfo(name = "equipment_name") val equipmentName: String = "",
    @ColumnInfo(name = "recorded_date") val recordedDate: String,
    @ColumnInfo(name = "recorded_at") val recordedAt: String,
    @ColumnInfo(name = "machine_group") val machineGroup: String = "GROUP_2",
    val foundation: String = "RIGID",
    @ColumnInfo(name = "velocity_mms") val velocityMms: Double = 0.0,
    @ColumnInfo(name = "velocity_nde_mms") val velocityNdeMms: Double = 0.0,
    @ColumnInfo(name = "velocity_de_v_mms") val velocityDeVMms: Double = 0.0,
    @ColumnInfo(name = "velocity_de_h_mms") val velocityDeHMms: Double = 0.0,
    @ColumnInfo(name = "velocity_de_a_mms") val velocityDeAMms: Double = 0.0,
    @ColumnInfo(name = "velocity_nde_v_mms") val velocityNdeVMms: Double = 0.0,
    @ColumnInfo(name = "velocity_nde_h_mms") val velocityNdeHMms: Double = 0.0,
    @ColumnInfo(name = "velocity_nde_a_mms") val velocityNdeAMms: Double = 0.0,
    @ColumnInfo(name = "acceleration_g") val accelerationG: Double = 0.0,
    @ColumnInfo(name = "acceleration_nde_g") val accelerationNdeG: Double = 0.0,
    @ColumnInfo(name = "acceleration_de_v_g") val accelerationDeVG: Double = 0.0,
    @ColumnInfo(name = "acceleration_de_h_g") val accelerationDeHG: Double = 0.0,
    @ColumnInfo(name = "acceleration_de_a_g") val accelerationDeAG: Double = 0.0,
    @ColumnInfo(name = "acceleration_nde_v_g") val accelerationNdeVG: Double = 0.0,
    @ColumnInfo(name = "acceleration_nde_h_g") val accelerationNdeHG: Double = 0.0,
    @ColumnInfo(name = "acceleration_nde_a_g") val accelerationNdeAG: Double = 0.0,
    @ColumnInfo(name = "displacement_um") val displacementUm: Double = 0.0,
    @ColumnInfo(name = "bearing_temp_c") val bearingTempC: String = "",
    @ColumnInfo(name = "overall_zone") val overallZone: String = "NORMAL",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
)

@Entity(
    tableName = "insulation_tests",
    indices = [
        Index(value = ["equipment_tag"]),
        Index(value = ["test_date"]),
    ],
)
data class InsulationTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "equipment_tag") val equipmentTag: String,
    @ColumnInfo(name = "equipment_name") val equipmentName: String = "",
    @ColumnInfo(name = "test_date") val testDate: String,
    @ColumnInfo(name = "test_voltage") val testVoltage: String = "1000V",
    @ColumnInfo(name = "temperature_c") val temperatureC: String = "",
    @ColumnInfo(name = "tester_name") val testerName: String = "",
    @ColumnInfo(name = "ue_value") val ueValue: String = "",
    @ColumnInfo(name = "ue_unit") val ueUnit: String = "MΩ",
    @ColumnInfo(name = "ue_dar") val ueDar: String = "",
    @ColumnInfo(name = "ve_value") val veValue: String = "",
    @ColumnInfo(name = "ve_unit") val veUnit: String = "MΩ",
    @ColumnInfo(name = "ve_dar") val veDar: String = "",
    @ColumnInfo(name = "we_value") val weValue: String = "",
    @ColumnInfo(name = "we_unit") val weUnit: String = "MΩ",
    @ColumnInfo(name = "we_dar") val weDar: String = "",
    @ColumnInfo(name = "uv_value") val uvValue: String = "",
    @ColumnInfo(name = "uv_unit") val uvUnit: String = "MΩ",
    @ColumnInfo(name = "uv_dar") val uvDar: String = "",
    @ColumnInfo(name = "vw_value") val vwValue: String = "",
    @ColumnInfo(name = "vw_unit") val vwUnit: String = "MΩ",
    @ColumnInfo(name = "vw_dar") val vwDar: String = "",
    @ColumnInfo(name = "wu_value") val wuValue: String = "",
    @ColumnInfo(name = "wu_unit") val wuUnit: String = "MΩ",
    @ColumnInfo(name = "wu_dar") val wuDar: String = "",
    @ColumnInfo(name = "cont_u1_u2") val contU1U2: String = "",
    @ColumnInfo(name = "cont_v1_v2") val contV1V2: String = "",
    @ColumnInfo(name = "cont_w1_w2") val contW1W2: String = "",
    @ColumnInfo(name = "cont_status") val contStatus: String = "PASS",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
)

@Entity(
    tableName = "maintenance_schedule",
    indices = [
        Index(value = ["scheduled_date"]),
        Index(value = ["equipment_tag"]),
    ],
)
data class ScheduledTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "scheduled_date") val scheduledDate: String,
    @ColumnInfo(name = "task_type") val taskType: String = "PM",
    @ColumnInfo(name = "equipment_tag") val equipmentTag: String = "",
    @ColumnInfo(name = "equipment_name") val equipmentName: String = "",
    val title: String,
    val notes: String = "",
    @ColumnInfo(name = "is_completed") val isCompleted: Int = 0,
    @ColumnInfo(name = "reminder_enabled") val reminderEnabled: Int = 1,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "thermal_inspections",
    indices = [
        Index(value = ["inspection_date"]),
        Index(value = ["equipment_tag"]),
        Index(value = ["status"]),
    ],
)
data class ThermalInspectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "inspection_date") val inspectionDate: String,
    @ColumnInfo(name = "equipment_tag") val equipmentTag: String = "",
    @ColumnInfo(name = "equipment_name") val equipmentName: String,
    val location: String = "",
    @ColumnInfo(name = "power_rating") val powerRating: String = "",
    @ColumnInfo(name = "target_type") val targetType: String = "MOTOR",
    @ColumnInfo(name = "max_temp_c") val maxTempC: String = "",
    @ColumnInfo(name = "ambient_temp_c") val ambientTempC: String = "",
    val status: String = "NORMAL",
    @ColumnInfo(name = "engineer_name") val engineerName: String = "",
    @ColumnInfo(name = "photo_paths") val photoPaths: String = "[]",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "motor_map",
    indices = [
        Index(value = ["linked_tags"]),
    ],
)
data class MotorMapEntity(
    @PrimaryKey @ColumnInfo(name = "serial_number") val serialNumber: String,
    val kw: String = "",
    val voltage: String = "",
    val amps: String = "",
    val rpm: String = "",
    val frame: String = "",
    val make: String = "",
    @ColumnInfo(name = "bearing_de") val bearingDe: String = "",
    @ColumnInfo(name = "bearing_nde") val bearingNde: String = "",
    @ColumnInfo(name = "linked_tags") val linkedTags: String = "[]",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "contact_members",
    indices = [
        Index(value = ["role"]),
        Index(value = ["parent_id"]),
    ],
)
data class ContactMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val role: String = "TECHNICIAN",
    @ColumnInfo(name = "parent_id") val parentId: Long? = null,
    val department: String = "",
    @ColumnInfo(name = "photo_path") val photoPath: String = "",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

