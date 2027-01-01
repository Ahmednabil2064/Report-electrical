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
    val serialNumber: String = "",
    val sapCode: String = "",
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

@Serializable
data class EquipmentRef(
    val tag: String,
    val name: String = "",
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
    val additionalEquipment: List<EquipmentRef> = emptyList(),
    val notes: String = "",
    val attachments: List<String> = emptyList(),
    val spareParts: List<String> = emptyList(),
    val safetyCompliance: Int = 100,
    val instructionCompliance: Int = 100,
    val housekeepingCompliance: Int = 100,
) {
    val allEquipment: List<EquipmentRef>
        get() = buildList {
            if (equipmentTag.isNotBlank() || equipmentName.isNotBlank()) {
                add(EquipmentRef(equipmentTag, equipmentName))
            }
            addAll(additionalEquipment.filter { it.tag.isNotBlank() || it.name.isNotBlank() })
        }
}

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
    val totalQuantityGrams: Double = 0.0,
    val doseQuantityGrams: Double = 0.0,
    val totalDoses: Int = 1,
    val completedDoses: Int = 0,
    val doseIntervalHours: Double = 0.0,
    val firstDoseAt: String = "",
    val secondDoseAt: String = "",
    val nextDoseAt: String = "",
    val doseHistory: List<String> = emptyList(),
)

data class WorkCategory(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = "",
)

// ---------- Vibration (ISO 20816-3 / 10816-3) ----------
enum class VibrationZone(
    val key: String,
    val labelEn: String,
    val descriptionEn: String,
    val colorHex: Long,
) {
    NORMAL("NORMAL", "Normal (Zone A/B)", "Acceptable for continuous operation", 0xFF16A34A),
    WARNING("WARNING", "Warning (Zone C)", "Restricted operation — schedule inspection", 0xFFD97706),
    DANGER("DANGER", "Danger (Zone D)", "Damage risk — stop & investigate immediately", 0xFFDC2626);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String): VibrationZone =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

enum class IsoMachineGroup(
    val key: String,
    val titleEn: String,
    val subtitleEn: String,
    val rigidNormalMax: Double,
    val rigidWarningMax: Double,
    val flexNormalMax: Double,
    val flexWarningMax: Double,
) {
    GROUP_2(
        key = "GROUP_2",
        titleEn = "Group 2 • Medium (15–300 kW)",
        subtitleEn = "Standard electric motors & industrial machines",
        rigidNormalMax = 2.8,
        rigidWarningMax = 4.5,
        flexNormalMax = 4.5,
        flexWarningMax = 7.1,
    ),
    GROUP_1(
        key = "GROUP_1",
        titleEn = "Group 1 • Large (>300 kW)",
        subtitleEn = "Large kiln, mill & fan drives",
        rigidNormalMax = 4.5,
        rigidWarningMax = 7.1,
        flexNormalMax = 7.1,
        flexWarningMax = 11.0,
    ),
    GROUP_3(
        key = "GROUP_3",
        titleEn = "Group 3 • Pumps & Blowers",
        subtitleEn = "Rigid/multistage centrifugal machines >15 kW",
        rigidNormalMax = 2.3,
        rigidWarningMax = 4.5,
        flexNormalMax = 3.5,
        flexWarningMax = 7.1,
    );

    fun normalMax(flexible: Boolean): Double = if (flexible) flexNormalMax else rigidNormalMax
    fun warningMax(flexible: Boolean): Double = if (flexible) flexWarningMax else rigidWarningMax

    fun evaluateVelocity(mmPerSec: Double, flexible: Boolean): VibrationZone {
        val n = normalMax(flexible)
        val w = warningMax(flexible)
        return when {
            mmPerSec <= n -> VibrationZone.NORMAL
            mmPerSec <= w -> VibrationZone.WARNING
            else -> VibrationZone.DANGER
        }
    }

    companion object {
        fun fromKey(key: String): IsoMachineGroup =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GROUP_2
    }
}

object VibrationThresholds {
    // Overall vibration displacement (µm p-p) indicative IEC / ISO severity limits
    const val DISPLACEMENT_NORMAL_MAX = 40.0
    const val DISPLACEMENT_WARNING_MAX = 80.0

    // Bearing high-frequency acceleration (g RMS) indicative limits
    const val ACCEL_G_NORMAL_MAX = 0.5
    const val ACCEL_G_WARNING_MAX = 1.0

    fun evaluateDisplacement(um: Double): VibrationZone = when {
        um <= DISPLACEMENT_NORMAL_MAX -> VibrationZone.NORMAL
        um <= DISPLACEMENT_WARNING_MAX -> VibrationZone.WARNING
        else -> VibrationZone.DANGER
    }

    fun evaluateAccelerationG(g: Double): VibrationZone = when {
        g <= ACCEL_G_NORMAL_MAX -> VibrationZone.NORMAL
        g <= ACCEL_G_WARNING_MAX -> VibrationZone.WARNING
        else -> VibrationZone.DANGER
    }

    fun worstZone(vararg zones: VibrationZone): VibrationZone = when {
        zones.any { it == VibrationZone.DANGER } -> VibrationZone.DANGER
        zones.any { it == VibrationZone.WARNING } -> VibrationZone.WARNING
        else -> VibrationZone.NORMAL
    }
}

data class VibrationRecord(
    val id: Long = 0L,
    val equipmentTag: String,
    val equipmentName: String = "",
    val recordedDate: String,
    val recordedAt: String,
    val machineGroup: IsoMachineGroup = IsoMachineGroup.GROUP_2,
    val isFlexibleFoundation: Boolean = false,
    val velocityDeMms: Double = 0.0,
    val velocityNdeMms: Double = 0.0,
    val velDeV: Double = 0.0,
    val velDeH: Double = 0.0,
    val velDeA: Double = 0.0,
    val velNdeV: Double = 0.0,
    val velNdeH: Double = 0.0,
    val velNdeA: Double = 0.0,
    val accelerationDeG: Double = 0.0,
    val accelerationNdeG: Double = 0.0,
    val accDeV: Double = 0.0,
    val accDeH: Double = 0.0,
    val accDeA: Double = 0.0,
    val accNdeV: Double = 0.0,
    val accNdeH: Double = 0.0,
    val accNdeA: Double = 0.0,
    val displacementUm: Double = 0.0,
    val bearingTempC: String = "",
    val overallZone: VibrationZone = VibrationZone.NORMAL,
    val notes: String = "",
    val createdAt: String = "",
) {
    val hasTriAxialVelocity: Boolean
        get() = velDeV > 0.0 || velDeH > 0.0 || velDeA > 0.0 || velNdeV > 0.0 || velNdeH > 0.0 || velNdeA > 0.0

    val hasTriAxialAccel: Boolean
        get() = accDeV > 0.0 || accDeH > 0.0 || accDeA > 0.0 || accNdeV > 0.0 || accNdeH > 0.0 || accNdeA > 0.0

    val maxVelocityDe: Double
        get() = maxOf(velDeV, velDeH, velDeA, velocityDeMms)

    val maxVelocityNde: Double
        get() = maxOf(velNdeV, velNdeH, velNdeA, velocityNdeMms)

    val maxVelocityOverall: Double
        get() = maxOf(maxVelocityDe, maxVelocityNde)

    val maxAccelDe: Double
        get() = maxOf(accDeV, accDeH, accDeA, accelerationDeG)

    val maxAccelNde: Double
        get() = maxOf(accNdeV, accNdeH, accNdeA, accelerationNdeG)

    val maxAccelOverall: Double
        get() = maxOf(maxAccelDe, maxAccelNde)
}

// ---------- Insulation Resistance Test (Megger / IEEE 43) ----------
enum class ResistanceUnit(val symbol: String) {
    MEGA_OHM("MΩ"),
    GIGA_OHM("GΩ");

    companion object {
        fun fromSymbol(s: String): ResistanceUnit =
            if (s.trim().startsWith("G", ignoreCase = true)) GIGA_OHM else MEGA_OHM
    }
}

data class InsulationReading(
    val value: String = "",
    val unit: ResistanceUnit = ResistanceUnit.MEGA_OHM,
    val dar: String = "",
) {
    fun darStatus(): Pair<String, Color>? {
        val d = dar.trim().toDoubleOrNull() ?: return null
        return when {
            d < 1.0 -> "Dangerous (<1.0)" to Color(0xFFDC2626)
            d < 1.25 -> "Questionable" to Color(0xFFD97706)
            d < 1.6 -> "Good" to Color(0xFF0284C7)
            else -> "Excellent" to Color(0xFF16A34A)
        }
    }
}

data class InsulationTestRecord(
    val id: Long = 0L,
    val equipmentTag: String,
    val equipmentName: String = "",
    val testDate: String,
    val testVoltage: String = "1000V",
    val temperatureC: String = "",
    val testerName: String = "",
    val ue: InsulationReading = InsulationReading(),
    val ve: InsulationReading = InsulationReading(),
    val we: InsulationReading = InsulationReading(),
    val uv: InsulationReading = InsulationReading(),
    val vw: InsulationReading = InsulationReading(),
    val wu: InsulationReading = InsulationReading(),
    val contU1U2: String = "",
    val contV1V2: String = "",
    val contW1W2: String = "",
    val contStatus: String = "PASS",
    val notes: String = "",
    val createdAt: String = "",
)

// ---------- Preventive Maintenance & Pending Works Schedule ----------
enum class ScheduledTaskType(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val colorHex: Long,
) {
    PREVENTIVE("PM", "صيانة وقائية", "Preventive Maintenance", 0xFF0284C7),
    PENDING("PENDING", "عمل معلق", "Pending Work", 0xFFD97706);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String): ScheduledTaskType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PREVENTIVE
    }
}

data class ScheduledTask(
    val id: Long = 0L,
    val scheduledDate: String, // YYYY-MM-DD
    val taskType: ScheduledTaskType = ScheduledTaskType.PREVENTIVE,
    val equipmentTag: String = "",
    val equipmentName: String = "",
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = "",
)

// ---------- Thermal Imaging Inspections ----------
enum class ThermalTargetType(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val colorHex: Long,
) {
    MOTOR("MOTOR", "Motor", "محرك", 0xFF0284C7),
    FEEDER("FEEDER", "Feeder", "فيدر تغذية", 0xFF7C3AED),
    DRIVE("DRIVE", "Drive / VFD", "درايف", 0xFF0D9488),
    PANEL("PANEL", "Switchgear / Panel", "لوحة كهربائية", 0xFFD97706),
    OTHER("OTHER", "Other", "أخرى", 0xFF64748B);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String): ThermalTargetType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MOTOR
    }
}

enum class ThermalStatus(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val colorHex: Long,
) {
    NORMAL("NORMAL", "Normal", "طبيعي", 0xFF16A34A),
    WARNING("WARNING", "Warning", "تحذير حرارة", 0xFFD97706),
    CRITICAL("CRITICAL", "Critical", "حرج — ساخن جداً", 0xFFDC2626);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String): ThermalStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

data class ThermalInspection(
    val id: Long = 0L,
    val inspectionDate: String,
    val equipmentTag: String = "",
    val equipmentName: String,
    val location: String = "",
    val powerRating: String = "",
    val targetType: ThermalTargetType = ThermalTargetType.MOTOR,
    val maxTempC: String = "",
    val ambientTempC: String = "",
    val status: ThermalStatus = ThermalStatus.NORMAL,
    val engineerName: String = "",
    val photoPaths: List<String> = emptyList(),
    val notes: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
)

// ---------- Map of Motor ----------
data class MotorMapRecord(
    val serialNumber: String,
    val kw: String = "",
    val voltage: String = "",
    val amps: String = "",
    val rpm: String = "",
    val frame: String = "",
    val make: String = "",
    val bearingDe: String = "",
    val bearingNde: String = "",
    val linkedTags: List<String> = emptyList(),
    val notes: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
) {
    val quickSpecSummary: String
        get() = buildList {
            if (kw.isNotBlank()) add("$kw kW")
            if (voltage.isNotBlank()) add("${voltage}V")
            if (amps.isNotBlank()) add("${amps}A")
            if (rpm.isNotBlank()) add("$rpm RPM")
            if (frame.isNotBlank()) add("Frame $frame")
        }.joinToString(" • ")

    companion object {
        const val MAX_LINKED_TAGS = 10
    }
}

// ---------- Home Dashboard Live Alert Item ----------
enum class AlertSeverity(val colorHex: Long) {
    INFO(0xFF0284C7),
    WARNING(0xFFD97706),
    CRITICAL(0xFFDC2626);

    val color: Color get() = Color(colorHex)
}

data class HomeAlertItem(
    val id: String,
    val targetTab: Int,
    val moduleLabel: String,
    val title: String,
    val subtitle: String,
    val severity: AlertSeverity,
)

// ---------- Team Contact Hierarchy Tree (تواصل بي) ----------
enum class ContactRole(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val level: Int,
    val colorHex: Long,
) {
    MANAGER("MANAGER", "مدير", "Manager", 0, 0xFF0F2942),
    DEPARTMENT_HEAD("DEPT_HEAD", "رئيس قسم", "Department Head", 1, 0xFF0F766E),
    SUPERVISOR_1("SUPERVISOR_1", "مشرف أول", "Senior Supervisor", 2, 0xFF0369A1),
    SUPERVISOR_2("SUPERVISOR_2", "مشرف ثاني", "Supervisor II", 3, 0xFF4338CA),
    AREA_RESPONSIBLE("AREA_LEAD", "مسؤول منطقة", "Area In-Charge", 4, 0xFFB45309),
    ENGINEER("ENGINEER", "مهندس", "Engineer", 5, 0xFF7C3AED),
    TECHNICIAN("TECHNICIAN", "فني", "Technician", 6, 0xFF15803D);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String): ContactRole =
            entries.firstOrNull {
                it.key.equals(key, ignoreCase = true) ||
                    it.labelAr == key.trim() ||
                    it.labelEn.equals(key, ignoreCase = true)
            } ?: TECHNICIAN
    }
}

data class ContactMember(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val role: ContactRole = ContactRole.TECHNICIAN,
    val parentId: Long? = null,
    val department: String = "",
    val photoPath: String = "",
    val notes: String = "",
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
