package com.example.report.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.serialization.Serializable

enum class WorkType(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val shortEn: String,
    val colorHex: Long,
    val icon: ImageVector,
) {
    REWINDING_WORKSHOP(
        key = "rewinding_workshop",
        labelEn = "Rewinding Workshop Work",
        labelAr = "عمل في ورشة اللف",
        shortEn = "Rewinding",
        colorHex = 0xFF7C3AED,
        icon = Icons.Outlined.ElectricalServices,
    ),
    BEARING_REPLACEMENT(
        key = "bearing_replacement",
        labelEn = "Bearing Replacement",
        labelAr = "عمل تغير بيرنج",
        shortEn = "Bearing",
        colorHex = 0xFFEA580C,
        icon = Icons.Outlined.SettingsSuggest,
    ),
    PREVENTIVE_MAINTENANCE(
        key = "preventive_maintenance",
        labelEn = "Preventive Maintenance",
        labelAr = "عمل صيانه وقائية",
        shortEn = "PM Work",
        colorHex = 0xFF0284C7,
        icon = Icons.Outlined.VerifiedUser,
    ),
    PM_CLEANING(
        key = "pm_cleaning",
        labelEn = "PM Cleaning",
        labelAr = "عمل نظافة صيانه وقائية",
        shortEn = "PM Cleaning",
        colorHex = 0xFF0D9488,
        icon = Icons.Outlined.CleaningServices,
    ),
    SPECIALIZED_WORK(
        key = "specialized_work",
        labelEn = "Specialized / Quality Work",
        labelAr = "عمل نوعي",
        shortEn = "Specialized",
        colorHex = 0xFFBE185D,
        icon = Icons.Outlined.WorkspacePremium,
    ),
    INSTALLATION_WORK(
        key = "installation_work",
        labelEn = "Installation Work",
        labelAr = "اعمال تركيبات",
        shortEn = "Installation",
        colorHex = 0xFF4F46E5,
        icon = Icons.Outlined.BuildCircle,
    ),
    LIGHTING_WORK(
        key = "lighting_work",
        labelEn = "Lighting Work",
        labelAr = "اعمال اناره",
        shortEn = "Lighting",
        colorHex = 0xFFD97706,
        icon = Icons.Outlined.Lightbulb,
    ),
    MOTOR_WORKS(
        key = "motor_works",
        labelEn = "Motor Works",
        labelAr = "اعمال محركات",
        shortEn = "Motors",
        colorHex = 0xFF1E3A5F,
        icon = Icons.Outlined.PrecisionManufacturing,
    ),
    SHIFT_COVERAGE(
        key = "shift_coverage",
        labelEn = "Shift Work Coverage",
        labelAr = "تغطية العمل في الورديات",
        shortEn = "Shift Coverage",
        colorHex = 0xFF0891B2,
        icon = Icons.Outlined.Groups2,
    ),
    INSPECTION_WORK(
        key = "inspection_work",
        labelEn = "Inspection Work",
        labelAr = "اعمال فحص",
        shortEn = "Inspection",
        colorHex = 0xFF15803D,
        icon = Icons.Outlined.FactCheck,
    );

    val color: Color get() = Color(colorHex)

    val displayLabel: String get() = "$labelEn ($labelAr)"

    companion object {
        fun fromKey(key: String): WorkType {
            val cleaned = key.trim()
            return entries.firstOrNull {
                it.key == cleaned ||
                    it.labelEn.equals(cleaned, ignoreCase = true) ||
                    it.labelAr == cleaned
            } ?: PREVENTIVE_MAINTENANCE
        }
    }
}

@Serializable
data class EquipmentItem(
    val tag: String,
    val description: String = "",
    val type: String = "",
    val kw: String = "",
    val rpm: String = "",
    val amps: String = "",
    val voltage: String = "",
    val frame: String = "",
    val bearingDe: String = "",
    val bearingNde: String = "",
    val greaseType: String = "",
    val make: String = "",
    val stockQty: String = "",
    val notes: String = "",
) {
    val quickSpecSummary: String
        get() = buildList {
            if (kw.isNotBlank()) add("$kw kW")
            if (voltage.isNotBlank()) add("${voltage}V")
            if (rpm.isNotBlank()) add("$rpm RPM")
            if (bearingDe.isNotBlank()) add("DE: $bearingDe")
        }.joinToString(" • ")
}

@Serializable
data class Employee(
    val codeNo: String,
    val sapNo: String = "",
    val name: String,
    val jobTitle: String = "",
    val area: String = "",
)

@Serializable
data class ReportTechnician(
    val codeNo: String,
    val sapNo: String = "",
    val name: String,
    val jobTitle: String = "",
    val performanceScore: Int = 100,
    val safetyCompliance: Int = 100,
    val instructionCompliance: Int = 100,
    val housekeepingCompliance: Int = 100,
)

data class MaintenanceReport(
    val id: Long = 0L,
    val reportDate: String,
    val dailySeq: Int,
    val equipmentTag: String,
    val equipmentName: String,
    val workType: WorkType,
    val workDetails: String,
    val technicians: List<ReportTechnician>,
    val createdAt: String = "",
    val updatedAt: String = "",
    val motorSerialNumber: String = "",
    val attachments: List<String> = emptyList(),
    val spareParts: List<String> = emptyList(),
    val safetyCompliance: Int = 100,
    val instructionCompliance: Int = 100,
    val housekeepingCompliance: Int = 100,
)

data class EmployeeEvaluation(
    val employeeCode: String,
    val score: Int,
    val notes: String,
    val updatedAt: String,
)

data class AttendanceRecord(
    val id: Long = 0L,
    val employeeCode: String,
    val attendanceDate: String,
    val status: String,
    val shiftFrom: String = "",
    val shiftTo: String = "",
    val notes: String = "",
    val updatedAt: String = "",
)

data class LubricationRecord(
    val tag: String,
    val equipmentName: String = "",
    val bearingFront: String = "",
    val bearingRear: String = "",
    val intervalHours: Double = 0.0,
    val lastGreaseAt: String = "",
    val updatedAt: String = "",
)

data class WorkCategory(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = "",
)

private val ARABIC_REGEX =
    Regex("[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]")

fun containsArabic(text: String): Boolean = ARABIC_REGEX.containsMatchIn(text)

fun detectLayoutDirection(text: String): LayoutDirection {
    for (ch in text) {
        val code = ch.code
        if (code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x08A0..0x08FF ||
            code in 0xFB50..0xFDFF ||
            code in 0xFE70..0xFEFF
        ) {
            return LayoutDirection.Rtl
        }
        if (code in 0x0041..0x005A || code in 0x0061..0x007A) {
            return LayoutDirection.Ltr
        }
    }
    return LayoutDirection.Ltr
}
