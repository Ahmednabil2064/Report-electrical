package com.example.report.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.report.data.db.AppDatabase
import com.example.report.data.db.AttendanceEntity
import com.example.report.data.db.ContactMemberEntity
import com.example.report.data.db.EmployeeEntity
import com.example.report.data.db.EquipmentEntity
import com.example.report.data.db.EvaluationEntity
import com.example.report.data.db.InsulationTestEntity
import com.example.report.data.db.LubricationEntity
import com.example.report.data.db.MotorMapEntity
import com.example.report.data.db.ReportEntity
import com.example.report.data.db.ReportTechnicianEntity
import com.example.report.data.db.ScheduledTaskEntity
import com.example.report.data.db.ThermalInspectionEntity
import com.example.report.data.db.VibrationRecordEntity
import com.example.report.data.db.WorkCategoryEntity
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.ContactMember
import com.example.report.data.model.ContactRole
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.EquipmentRef
import com.example.report.data.model.InsulationReading
import com.example.report.data.model.InsulationTestRecord
import com.example.report.data.model.IsoMachineGroup
import com.example.report.data.model.LubricationRecord
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.MotorMapRecord
import com.example.report.data.model.ReportTechnician
import com.example.report.data.model.ResistanceUnit
import com.example.report.data.model.ScheduledTask
import com.example.report.data.model.ScheduledTaskType
import com.example.report.data.model.ThermalInspection
import com.example.report.data.model.ThermalStatus
import com.example.report.data.model.ThermalTargetType
import com.example.report.data.model.VibrationRecord
import com.example.report.data.model.VibrationZone
import com.example.report.data.model.WorkCategory
import com.example.report.data.model.WorkType
import com.example.report.data.service.FullRestoreSummary
import com.example.report.data.service.FullZipBackupManager
import com.example.report.data.service.SupabaseAutoSyncCoordinator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MaintenanceRepository(
    private val context: Context,
    private val db: AppDatabase,
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        const val MAX_TECHS_PER_REPORT = 6
        const val MAX_SPARE_PARTS = 10
        const val MAX_LUBRICATION_MOTORS = 150

        fun nowIso(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            return fmt.format(Date())
        }

        fun nowShort(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            return fmt.format(Date())
        }

        fun todayKey(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date())
        }
    }

    val equipmentFlow: Flow<List<EquipmentItem>> = db.equipmentDao().observeAll().map { list ->
        list.map { it.toModel() }
    }

    val employeesFlow: Flow<List<Employee>> = db.employeeDao().observeAll().map { list ->
        list.map { it.toModel() }
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        SupabaseAutoSyncCoordinator.runWithoutAutoSync {
            if (db.equipmentDao().count() == 0) {
                val raw = context.assets.open("data/equipment.json").bufferedReader().use { it.readText() }
                val items = json.decodeFromString<List<EquipmentItem>>(raw)
                    .filter { it.tag.isNotBlank() }
                    .map { it.toEntity() }
                db.equipmentDao().upsertAll(items)
            }
            if (db.employeeDao().count() == 0) {
                val raw = context.assets.open("data/employees.json").bufferedReader().use { it.readText() }
                val items = json.decodeFromString<List<Employee>>(raw)
                    .filter { it.codeNo.isNotBlank() }
                    .map { it.toEntity() }
                db.employeeDao().upsertAll(items)
            }
            val existingCats = db.workCategoryDao().getAll()
            if (existingCats.isEmpty()) {
                val now = nowIso()
                WorkType.entries.forEach { wt ->
                    db.workCategoryDao().insertIgnore(
                        WorkCategoryEntity(
                            name = wt.labelEn,
                            description = wt.labelAr,
                            isActive = 1,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }
    }

    // ---------- Equipment ----------
    suspend fun getAllEquipment(): List<EquipmentItem> = withContext(Dispatchers.IO) {
        db.equipmentDao().getAll().map { it.toModel() }
    }

    suspend fun upsertEquipment(item: EquipmentItem) = withContext(Dispatchers.IO) {
        db.equipmentDao().upsert(item.toEntity())
    }

    suspend fun upsertEquipmentBatch(items: List<EquipmentItem>): Int = withContext(Dispatchers.IO) {
        val valid = items.filter { it.tag.isNotBlank() }.map { it.toEntity() }
        db.equipmentDao().upsertAll(valid)
        valid.size
    }

    suspend fun deleteEquipment(tag: String) = withContext(Dispatchers.IO) {
        db.equipmentDao().deleteByTag(tag)
    }

    // ---------- Employees ----------
    suspend fun getAllEmployees(): List<Employee> = withContext(Dispatchers.IO) {
        db.employeeDao().getAll().map { it.toModel() }
    }

    suspend fun upsertEmployee(emp: Employee) = withContext(Dispatchers.IO) {
        db.employeeDao().upsert(emp.toEntity())
    }

    suspend fun upsertEmployeeBatch(items: List<Employee>): Int = withContext(Dispatchers.IO) {
        val valid = items.filter { it.codeNo.isNotBlank() && it.name.isNotBlank() }.map { it.toEntity() }
        db.employeeDao().upsertAll(valid)
        valid.size
    }

    suspend fun deleteEmployee(codeNo: String) = withContext(Dispatchers.IO) {
        db.employeeDao().deleteByCode(codeNo)
    }

    // ---------- Reports ----------
    private suspend fun hydrateReports(rows: List<ReportEntity>): List<MaintenanceReport> {
        if (rows.isEmpty()) return emptyList()
        val ids = rows.map { it.id }
        val techs = db.reportTechnicianDao().getForReports(ids)
        val techsByReport = techs.groupBy { it.reportId }
        return rows.map { r ->
            val attachments = decodeStringList(r.attachments)
            val spareParts = decodeStringList(r.spareParts)
            val extraEquipment = decodeEquipmentRefs(r.additionalEquipment)
            MaintenanceReport(
                id = r.id,
                reportDate = r.reportDate,
                dailySeq = r.dailySeq,
                equipmentTag = r.equipmentTag,
                equipmentName = r.equipmentName,
                workType = WorkType.fromKey(r.workType),
                workDetails = r.workDetails,
                motorSerialNumber = r.motorSerialNumber,
                additionalEquipment = extraEquipment,
                notes = r.notes,
                attachments = attachments,
                spareParts = spareParts,
                safetyCompliance = r.safetyCompliance,
                instructionCompliance = r.instructionCompliance,
                housekeepingCompliance = r.housekeepingCompliance,
                technicians = techsByReport[r.id].orEmpty().map { it.toModel() },
                createdAt = r.createdAt,
                updatedAt = r.updatedAt,
            )
        }
    }

    private fun decodeStringList(raw: String): List<String> = try {
        json.decodeFromString<List<String>>(raw)
    } catch (_: Exception) {
        emptyList()
    }

    private fun decodeEquipmentRefs(raw: String): List<EquipmentRef> = try {
        json.decodeFromString<List<EquipmentRef>>(raw).filter { it.tag.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }

    suspend fun getReportsByDate(date: String): List<MaintenanceReport> = withContext(Dispatchers.IO) {
        hydrateReports(db.reportDao().getByDate(date))
    }

    suspend fun getReportsByEquipmentTag(tag: String, workType: WorkType? = null): List<MaintenanceReport> =
        withContext(Dispatchers.IO) {
            val rows = if (workType == null) {
                db.reportDao().getByEquipmentTag(tag.trim())
            } else {
                db.reportDao().getByEquipmentTagAndWorkType(tag.trim(), workType.key)
            }
            hydrateReports(rows)
        }

    suspend fun getReportsByEmployee(
        codeNo: String,
        sapNo: String = "",
        fromDate: String? = null,
        toDate: String? = null,
    ): List<MaintenanceReport> = withContext(Dispatchers.IO) {
        val sapOrCode = sapNo.trim().ifEmpty { codeNo.trim() }
        val rows = db.reportDao().getByEmployee(codeNo.trim(), sapOrCode)
            .filter { r ->
                (fromDate == null || r.reportDate >= fromDate) &&
                    (toDate == null || r.reportDate <= toDate)
            }
        hydrateReports(rows)
    }

    suspend fun getTotalReportsCount(): Int = withContext(Dispatchers.IO) {
        db.reportDao().countAll()
    }

    suspend fun getEquipmentTagsWithReports(): Set<String> = withContext(Dispatchers.IO) {
        db.reportDao().getTagsWithReports().map { it.lowercase(Locale.ROOT) }.toSet()
    }

    suspend fun saveReport(report: MaintenanceReport): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.withTransaction {
            val reportId = if (report.id == 0L) {
                val maxSeq = db.reportDao().getMaxSeqForDate(report.reportDate)
                db.reportDao().insert(
                    ReportEntity(
                        reportDate = report.reportDate,
                        dailySeq = maxSeq + 1,
                        equipmentTag = report.equipmentTag.trim(),
                        equipmentName = report.equipmentName.trim(),
                        workType = report.workType.key,
                        workDetails = report.workDetails.trim(),
                        motorSerialNumber = report.motorSerialNumber.trim(),
                        additionalEquipment = json.encodeToString(
                            report.additionalEquipment
                                .map { EquipmentRef(it.tag.trim(), it.name.trim()) }
                                .filter { it.tag.isNotEmpty() },
                        ),
                        notes = report.notes.trim(),
                        attachments = json.encodeToString(report.attachments),
                        spareParts = json.encodeToString(report.spareParts.take(MAX_SPARE_PARTS)),
                        safetyCompliance = report.safetyCompliance.coerceIn(0, 100),
                        instructionCompliance = report.instructionCompliance.coerceIn(0, 100),
                        housekeepingCompliance = report.housekeepingCompliance.coerceIn(0, 100),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            } else {
                val prev = db.reportDao().getById(report.id)
                val seq = if (prev != null && prev.reportDate != report.reportDate) {
                    db.reportDao().getMaxSeqForDate(report.reportDate) + 1
                } else {
                    report.dailySeq
                }
                db.reportDao().update(
                    ReportEntity(
                        id = report.id,
                        reportDate = report.reportDate,
                        dailySeq = seq,
                        equipmentTag = report.equipmentTag.trim(),
                        equipmentName = report.equipmentName.trim(),
                        workType = report.workType.key,
                        workDetails = report.workDetails.trim(),
                        motorSerialNumber = report.motorSerialNumber.trim(),
                        additionalEquipment = json.encodeToString(
                            report.additionalEquipment
                                .map { EquipmentRef(it.tag.trim(), it.name.trim()) }
                                .filter { it.tag.isNotEmpty() },
                        ),
                        notes = report.notes.trim(),
                        attachments = json.encodeToString(report.attachments),
                        spareParts = json.encodeToString(report.spareParts.take(MAX_SPARE_PARTS)),
                        safetyCompliance = report.safetyCompliance.coerceIn(0, 100),
                        instructionCompliance = report.instructionCompliance.coerceIn(0, 100),
                        housekeepingCompliance = report.housekeepingCompliance.coerceIn(0, 100),
                        createdAt = prev?.createdAt ?: now,
                        updatedAt = now,
                    ),
                )
                db.reportTechnicianDao().deleteForReport(report.id)
                report.id
            }

            val techEntities = report.technicians.take(MAX_TECHS_PER_REPORT).mapIndexed { index, t ->
                ReportTechnicianEntity(
                    reportId = reportId,
                    codeNo = t.codeNo.trim(),
                    sapNo = t.sapNo.trim(),
                    name = t.name.trim(),
                    jobTitle = t.jobTitle.trim(),
                    performanceScore = t.performanceScore.coerceIn(0, 100),
                    safetyCompliance = t.safetyCompliance.coerceIn(0, 100),
                    instructionCompliance = t.instructionCompliance.coerceIn(0, 100),
                    housekeepingCompliance = t.housekeepingCompliance.coerceIn(0, 100),
                    positionOrder = index,
                )
            }
            if (techEntities.isNotEmpty()) {
                db.reportTechnicianDao().insertAll(techEntities)
            }
            reportId
        }
    }

    suspend fun deleteReport(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val target = db.reportDao().getById(id) ?: return@withTransaction
            db.reportDao().deleteById(id)
            val remaining = db.reportDao().getByDate(target.reportDate)
            remaining.forEachIndexed { idx, entity ->
                db.reportDao().updateSeq(entity.id, idx + 1)
            }
        }
    }

    // ---------- Evaluations ----------
    suspend fun getEvaluation(employeeCode: String): EmployeeEvaluation? = withContext(Dispatchers.IO) {
        db.evaluationDao().getForEmployee(employeeCode.trim())?.let {
            EmployeeEvaluation(it.employeeCode, it.score, it.notes, it.updatedAt)
        }
    }

    suspend fun saveEvaluation(eval: EmployeeEvaluation) = withContext(Dispatchers.IO) {
        db.evaluationDao().upsert(
            EvaluationEntity(
                employeeCode = eval.employeeCode.trim(),
                score = eval.score,
                notes = eval.notes,
                updatedAt = eval.updatedAt,
            ),
        )
    }

    // ---------- Attendance ----------
    suspend fun saveAttendance(
        employeeCode: String,
        date: String,
        status: String,
        shiftFrom: String = "",
        shiftTo: String = "",
        notes: String = "",
    ) = withContext(Dispatchers.IO) {
        db.attendanceDao().upsert(
            AttendanceEntity(
                employeeCode = employeeCode.trim(),
                attendanceDate = date,
                status = status,
                shiftFrom = shiftFrom,
                shiftTo = shiftTo,
                notes = notes,
                updatedAt = nowIso(),
            ),
        )
    }

    suspend fun saveAttendanceBatch(records: List<AttendanceRecord>): Int = withContext(Dispatchers.IO) {
        if (records.isEmpty()) return@withContext 0
        val now = nowIso()
        val entities = records
            .filter { it.employeeCode.isNotBlank() && it.attendanceDate.isNotBlank() }
            .map {
                AttendanceEntity(
                    employeeCode = it.employeeCode.trim(),
                    attendanceDate = it.attendanceDate.trim(),
                    status = it.status.trim(),
                    shiftFrom = it.shiftFrom.trim(),
                    shiftTo = it.shiftTo.trim(),
                    notes = it.notes.trim(),
                    updatedAt = now,
                )
            }
        db.withTransaction {
            db.attendanceDao().upsertAll(entities)
        }
        entities.size
    }

    suspend fun getAttendanceForDate(date: String): List<AttendanceRecord> = withContext(Dispatchers.IO) {
        db.attendanceDao().getForDate(date.trim()).map {
            AttendanceRecord(
                id = it.id,
                employeeCode = it.employeeCode,
                attendanceDate = it.attendanceDate,
                status = it.status,
                shiftFrom = it.shiftFrom,
                shiftTo = it.shiftTo,
                notes = it.notes,
                updatedAt = it.updatedAt,
            )
        }
    }

    suspend fun getAttendanceInRange(fromDate: String, toDate: String): List<AttendanceRecord> =
        withContext(Dispatchers.IO) {
            db.attendanceDao().getInRange(fromDate.trim(), toDate.trim()).map {
                AttendanceRecord(
                    id = it.id,
                    employeeCode = it.employeeCode,
                    attendanceDate = it.attendanceDate,
                    status = it.status,
                    shiftFrom = it.shiftFrom,
                    shiftTo = it.shiftTo,
                    notes = it.notes,
                    updatedAt = it.updatedAt,
                )
            }
        }

    suspend fun getAttendance(
        employeeCode: String,
        fromDate: String? = null,
        toDate: String? = null,
    ): List<AttendanceRecord> = withContext(Dispatchers.IO) {
        db.attendanceDao().getForEmployee(employeeCode.trim(), fromDate, toDate).map {
            AttendanceRecord(
                id = it.id,
                employeeCode = it.employeeCode,
                attendanceDate = it.attendanceDate,
                status = it.status,
                shiftFrom = it.shiftFrom,
                shiftTo = it.shiftTo,
                notes = it.notes,
                updatedAt = it.updatedAt,
            )
        }
    }

    suspend fun getAttendanceSummary(
        employeeCode: String,
        fromDate: String? = null,
        toDate: String? = null,
    ): Map<String, Int> {
        val rows = getAttendance(employeeCode, fromDate, toDate)
        val counts = mutableMapOf(
            "Shift A" to 0,
            "Shift B" to 0,
            "Shift C" to 0,
            "Rest" to 0,
            "Leave" to 0,
            "Sick Leave" to 0,
            "Absent" to 0,
            "Not Reported" to 0,
        )
        rows.forEach { r ->
            counts[r.status] = (counts[r.status] ?: 0) + 1
        }
        return counts
    }

    // ---------- Lubrication ----------
    suspend fun getLubricationRecords(): List<LubricationRecord> = withContext(Dispatchers.IO) {
        db.lubricationDao().getAll().map { it.toModel() }
    }

    suspend fun getLubricationByTag(tag: String): LubricationRecord? = withContext(Dispatchers.IO) {
        db.lubricationDao().getByTag(tag.trim())?.toModel()
    }

    suspend fun saveLubrication(record: LubricationRecord) = withContext(Dispatchers.IO) {
        val existing = db.lubricationDao().getByTag(record.tag.trim())
        if (existing == null && db.lubricationDao().count() >= MAX_LUBRICATION_MOTORS) {
            throw IllegalStateException("Maximum of $MAX_LUBRICATION_MOTORS lubrication motors reached.")
        }
        db.lubricationDao().upsert(
            LubricationEntity(
                tag = record.tag.trim(),
                equipmentName = record.equipmentName.trim(),
                bearingFront = record.bearingFront.trim(),
                bearingRear = record.bearingRear.trim(),
                intervalHours = record.intervalHours,
                lastGreaseAt = record.lastGreaseAt,
                updatedAt = nowIso(),
                totalQuantityGrams = record.totalQuantityGrams,
                doseQuantityGrams = record.doseQuantityGrams,
                totalDoses = record.totalDoses.coerceAtLeast(1),
                completedDoses = record.completedDoses.coerceIn(0, record.totalDoses.coerceAtLeast(1)),
                doseIntervalHours = record.doseIntervalHours.coerceAtLeast(0.0),
                firstDoseAt = record.firstDoseAt,
                secondDoseAt = record.secondDoseAt,
                nextDoseAt = record.nextDoseAt,
                doseHistory = json.encodeToString(record.doseHistory),
            ),
        )
    }

    suspend fun confirmLubrication(tag: String) = withContext(Dispatchers.IO) {
        val now = nowIso()
        val existing = db.lubricationDao().getByTag(tag.trim()) ?: run {
            db.lubricationDao().confirmLubrication(tag.trim(), now)
            return@withContext
        }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        val nowMillis = try { isoFmt.parse(now)?.time ?: System.currentTimeMillis() } catch (_: Exception) { System.currentTimeMillis() }

        val history = decodeStringList(existing.doseHistory).toMutableList()
        val totalDoses = existing.totalDoses.coerceAtLeast(1)

        // Start a fresh cycle if the previous batch cycle was already completed
        val startingFresh = existing.completedDoses >= totalDoses
        val prevCompleted = if (startingFresh) 0 else existing.completedDoses
        val newCompleted = prevCompleted + 1

        val firstDoseAt = if (startingFresh || existing.firstDoseAt.isBlank()) now else existing.firstDoseAt
        var secondDoseAt = if (startingFresh) "" else existing.secondDoseAt
        var doseIntervalHours = existing.doseIntervalHours

        if (newCompleted == 2) {
            secondDoseAt = now
            // Auto-calculate interval between dose 1 and dose 2 if user didn't lock a manual one > 0
            if (doseIntervalHours <= 0.0) {
                val firstMs = try { isoFmt.parse(firstDoseAt)?.time } catch (_: Exception) { null }
                if (firstMs != null && nowMillis > firstMs) {
                    doseIntervalHours = ((nowMillis - firstMs) / 3600_000.0).coerceAtLeast(0.01)
                }
            }
        }

        val nextDoseAt = if (newCompleted < totalDoses) {
            val gapHours = when {
                doseIntervalHours > 0.0 -> doseIntervalHours
                existing.intervalHours > 0.0 -> existing.intervalHours
                else -> 0.0
            }
            if (gapHours > 0.0) {
                isoFmt.format(Date(nowMillis + (gapHours * 3600_000.0).toLong()))
            } else {
                ""
            }
        } else {
            // All batch doses done; schedule next full cycle using main intervalHours
            if (existing.intervalHours > 0.0) {
                isoFmt.format(Date(nowMillis + (existing.intervalHours * 3600_000.0).toLong()))
            } else {
                ""
            }
        }

        if (startingFresh) history.clear()
        history.add(now)

        db.lubricationDao().upsert(
            existing.copy(
                lastGreaseAt = now,
                updatedAt = now,
                completedDoses = newCompleted,
                doseIntervalHours = doseIntervalHours,
                firstDoseAt = firstDoseAt,
                secondDoseAt = secondDoseAt,
                nextDoseAt = nextDoseAt,
                doseHistory = json.encodeToString(history.takeLast(50)),
            ),
        )
    }

    suspend fun resetLubricationCycle(tag: String) = withContext(Dispatchers.IO) {
        val existing = db.lubricationDao().getByTag(tag.trim()) ?: return@withContext
        db.lubricationDao().upsert(
            existing.copy(
                completedDoses = 0,
                firstDoseAt = "",
                secondDoseAt = "",
                nextDoseAt = "",
                doseHistory = "[]",
                updatedAt = nowIso(),
            ),
        )
    }

    // ---------- Vibration Monitoring (ISO 20816-3) ----------
    suspend fun getAllVibrationRecords(): List<VibrationRecord> = withContext(Dispatchers.IO) {
        db.vibrationDao().getAll().map { it.toModel() }
    }

    suspend fun getVibrationByTag(tag: String): List<VibrationRecord> = withContext(Dispatchers.IO) {
        db.vibrationDao().getByTag(tag.trim()).map { it.toModel() }
    }

    suspend fun saveVibrationRecord(record: VibrationRecord): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.vibrationDao().insert(
            VibrationRecordEntity(
                id = record.id,
                equipmentTag = record.equipmentTag.trim(),
                equipmentName = record.equipmentName.trim(),
                recordedDate = record.recordedDate,
                recordedAt = record.recordedAt.ifBlank { now },
                machineGroup = record.machineGroup.key,
                foundation = if (record.isFlexibleFoundation) "FLEXIBLE" else "RIGID",
                velocityMms = record.maxVelocityDe,
                velocityNdeMms = record.maxVelocityNde,
                velocityDeVMms = record.velDeV,
                velocityDeHMms = record.velDeH,
                velocityDeAMms = record.velDeA,
                velocityNdeVMms = record.velNdeV,
                velocityNdeHMms = record.velNdeH,
                velocityNdeAMms = record.velNdeA,
                accelerationG = record.maxAccelDe,
                accelerationNdeG = record.maxAccelNde,
                accelerationDeVG = record.accDeV,
                accelerationDeHG = record.accDeH,
                accelerationDeAG = record.accDeA,
                accelerationNdeVG = record.accNdeV,
                accelerationNdeHG = record.accNdeH,
                accelerationNdeAG = record.accNdeA,
                displacementUm = record.displacementUm,
                bearingTempC = record.bearingTempC.trim(),
                overallZone = record.overallZone.key,
                notes = record.notes.trim(),
                createdAt = record.createdAt.ifBlank { now },
            ),
        )
    }

    suspend fun deleteVibrationRecord(id: Long) = withContext(Dispatchers.IO) {
        db.vibrationDao().deleteById(id)
    }

    // ---------- Insulation Resistance Tests (Megger / IEEE 43) ----------
    suspend fun getAllInsulationTests(): List<InsulationTestRecord> = withContext(Dispatchers.IO) {
        db.insulationTestDao().getAll().map { it.toModel() }
    }

    suspend fun getInsulationTestsByTag(tag: String): List<InsulationTestRecord> = withContext(Dispatchers.IO) {
        db.insulationTestDao().getByTag(tag.trim()).map { it.toModel() }
    }

    suspend fun saveInsulationTest(record: InsulationTestRecord): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.insulationTestDao().insert(
            InsulationTestEntity(
                id = record.id,
                equipmentTag = record.equipmentTag.trim(),
                equipmentName = record.equipmentName.trim(),
                testDate = record.testDate,
                testVoltage = record.testVoltage.trim(),
                temperatureC = record.temperatureC.trim(),
                testerName = record.testerName.trim(),
                ueValue = record.ue.value.trim(),
                ueUnit = record.ue.unit.symbol,
                ueDar = record.ue.dar.trim(),
                veValue = record.ve.value.trim(),
                veUnit = record.ve.unit.symbol,
                veDar = record.ve.dar.trim(),
                weValue = record.we.value.trim(),
                weUnit = record.we.unit.symbol,
                weDar = record.we.dar.trim(),
                uvValue = record.uv.value.trim(),
                uvUnit = record.uv.unit.symbol,
                uvDar = record.uv.dar.trim(),
                vwValue = record.vw.value.trim(),
                vwUnit = record.vw.unit.symbol,
                vwDar = record.vw.dar.trim(),
                wuValue = record.wu.value.trim(),
                wuUnit = record.wu.unit.symbol,
                wuDar = record.wu.dar.trim(),
                contU1U2 = record.contU1U2.trim(),
                contV1V2 = record.contV1V2.trim(),
                contW1W2 = record.contW1W2.trim(),
                contStatus = record.contStatus,
                notes = record.notes.trim(),
                createdAt = record.createdAt.ifBlank { now },
            ),
        )
    }

    suspend fun deleteInsulationTest(id: Long) = withContext(Dispatchers.IO) {
        db.insulationTestDao().deleteById(id)
    }

    // ---------- Preventive Maintenance & Pending Works Schedule ----------
    suspend fun getAllScheduledTasks(): List<ScheduledTask> = withContext(Dispatchers.IO) {
        db.scheduledTaskDao().getAll().map { it.toModel() }
    }

    suspend fun getScheduledTasksByDate(date: String): List<ScheduledTask> = withContext(Dispatchers.IO) {
        db.scheduledTaskDao().getByDate(date).map { it.toModel() }
    }

    suspend fun getPendingTasksWithReminders(): List<ScheduledTask> = withContext(Dispatchers.IO) {
        db.scheduledTaskDao().getPendingWithReminders().map { it.toModel() }
    }

    suspend fun saveScheduledTask(task: ScheduledTask): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.scheduledTaskDao().upsert(
            ScheduledTaskEntity(
                id = task.id,
                scheduledDate = task.scheduledDate.trim(),
                taskType = task.taskType.key,
                equipmentTag = task.equipmentTag.trim(),
                equipmentName = task.equipmentName.trim(),
                title = task.title.trim(),
                notes = task.notes.trim(),
                isCompleted = if (task.isCompleted) 1 else 0,
                reminderEnabled = if (task.reminderEnabled) 1 else 0,
                createdAt = task.createdAt.ifBlank { now },
                updatedAt = now,
            ),
        )
    }

    suspend fun setScheduledTaskCompleted(id: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        db.scheduledTaskDao().setCompleted(id, if (completed) 1 else 0, nowIso())
    }

    suspend fun deleteScheduledTask(id: Long) = withContext(Dispatchers.IO) {
        db.scheduledTaskDao().deleteById(id)
    }

    // ---------- Thermal Imaging Inspections ----------
    suspend fun getAllThermalInspections(): List<ThermalInspection> = withContext(Dispatchers.IO) {
        db.thermalInspectionDao().getAll().map { it.toModel() }
    }

    suspend fun getThermalAlertItems(): List<ThermalInspection> = withContext(Dispatchers.IO) {
        db.thermalInspectionDao().getAlertItems().map { it.toModel() }
    }

    suspend fun saveThermalInspection(item: ThermalInspection): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.thermalInspectionDao().upsert(
            ThermalInspectionEntity(
                id = item.id,
                inspectionDate = item.inspectionDate.trim(),
                equipmentTag = item.equipmentTag.trim(),
                equipmentName = item.equipmentName.trim(),
                location = item.location.trim(),
                powerRating = item.powerRating.trim(),
                targetType = item.targetType.key,
                maxTempC = item.maxTempC.trim(),
                ambientTempC = item.ambientTempC.trim(),
                status = item.status.key,
                engineerName = item.engineerName.trim(),
                photoPaths = json.encodeToString(item.photoPaths.filter { it.isNotBlank() }),
                notes = item.notes.trim(),
                createdAt = item.createdAt.ifBlank { now },
                updatedAt = now,
            ),
        )
    }

    suspend fun deleteThermalInspection(id: Long) = withContext(Dispatchers.IO) {
        db.thermalInspectionDao().deleteById(id)
    }

    // ---------- Map of Motor ----------
    suspend fun getAllMotorMaps(): List<MotorMapRecord> = withContext(Dispatchers.IO) {
        db.motorMapDao().getAll().map { it.toModel() }
    }

    suspend fun getMotorMapBySerial(serial: String): MotorMapRecord? = withContext(Dispatchers.IO) {
        db.motorMapDao().getBySerial(serial.trim())?.toModel()
    }

    suspend fun findMotorsByTag(tag: String): List<MotorMapRecord> = withContext(Dispatchers.IO) {
        val cleaned = tag.trim()
        if (cleaned.isEmpty()) return@withContext emptyList()
        db.motorMapDao().findByTag(cleaned).map { it.toModel() }
            .filter { m -> m.linkedTags.any { it.contains(cleaned, ignoreCase = true) } }
    }

    suspend fun saveMotorMap(motor: MotorMapRecord) = withContext(Dispatchers.IO) {
        val now = nowIso()
        val cleanedTags = motor.linkedTags
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(MotorMapRecord.MAX_LINKED_TAGS)
        db.motorMapDao().upsert(
            MotorMapEntity(
                serialNumber = motor.serialNumber.trim(),
                kw = motor.kw.trim(),
                voltage = motor.voltage.trim(),
                amps = motor.amps.trim(),
                rpm = motor.rpm.trim(),
                frame = motor.frame.trim(),
                make = motor.make.trim(),
                bearingDe = motor.bearingDe.trim(),
                bearingNde = motor.bearingNde.trim(),
                linkedTags = json.encodeToString(cleanedTags),
                notes = motor.notes.trim(),
                createdAt = motor.createdAt.ifBlank { now },
                updatedAt = now,
            ),
        )
    }

    suspend fun deleteMotorMap(serialNumber: String) = withContext(Dispatchers.IO) {
        db.motorMapDao().deleteBySerial(serialNumber.trim())
    }

    suspend fun getReportsForMotor(serialNumber: String, linkedTags: List<String>): List<MaintenanceReport> =
        withContext(Dispatchers.IO) {
            val map = linkedMapOf<Long, ReportEntity>()
            if (serialNumber.isNotBlank()) {
                db.reportDao().getByMotorSerial(serialNumber.trim()).forEach { map[it.id] = it }
            }
            linkedTags.filter { it.isNotBlank() }.forEach { tag ->
                db.reportDao().getByEquipmentTag(tag.trim()).forEach { map[it.id] = it }
            }
            val sorted = map.values.sortedWith(
                compareByDescending<ReportEntity> { it.reportDate }
                    .thenByDescending { it.dailySeq }
                    .thenByDescending { it.id },
            )
            hydrateReports(sorted)
        }

    // ---------- Work Categories ----------
    suspend fun getWorkCategories(): List<WorkCategory> = withContext(Dispatchers.IO) {
        db.workCategoryDao().getAll().map {
            WorkCategory(
                id = it.id,
                name = it.name,
                description = it.description,
                isActive = it.isActive == 1,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        }
    }

    suspend fun saveWorkCategory(id: Long?, name: String, description: String, active: Boolean) =
        withContext(Dispatchers.IO) {
            val cleaned = name.trim()
            require(cleaned.isNotEmpty()) { "Category name is required" }
            val now = nowIso()
            if (id == null || id == 0L) {
                db.workCategoryDao().insertIgnore(
                    WorkCategoryEntity(
                        name = cleaned,
                        description = description.trim(),
                        isActive = if (active) 1 else 0,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            } else {
                db.workCategoryDao().update(
                    WorkCategoryEntity(
                        id = id,
                        name = cleaned,
                        description = description.trim(),
                        isActive = if (active) 1 else 0,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
        }

    suspend fun deactivateWorkCategory(id: Long) = withContext(Dispatchers.IO) {
        db.workCategoryDao().deactivate(id, nowIso())
    }

    // ---------- Backup & Restore ----------
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val equipment = db.equipmentDao().getAll()
        val employees = db.employeeDao().getAll()
        val reports = db.reportDao().getAll()
        val techs = db.reportTechnicianDao().getAll()
        val evals = db.evaluationDao().getAll()
        val attendance = db.attendanceDao().getAll()
        val categories = db.workCategoryDao().getAll()
        val lubrication = db.lubricationDao().getAll()

        val root = buildJsonObject {
            put("app", "CementMaintLog")
            put("version", 1)
            put("exported_at", nowIso())
            put("equipment", buildJsonArray {
                equipment.forEach { e ->
                    add(buildJsonObject {
                        put("tag", e.tag); put("description", e.description); put("type", e.type)
                        put("kw", e.kw); put("rpm", e.rpm); put("amps", e.amps)
                        put("voltage", e.voltage); put("frame", e.frame)
                        put("bearing_de", e.bearingDe); put("bearing_nde", e.bearingNde)
                        put("grease_type", e.greaseType); put("make", e.make)
                        put("stock_qty", e.stockQty); put("notes", e.notes)
                        put("serial_number", e.serialNumber); put("sap_code", e.sapCode)
                    })
                }
            })
            put("employees", buildJsonArray {
                employees.forEach { e ->
                    add(buildJsonObject {
                        put("code_no", e.codeNo); put("sap_no", e.sapNo); put("name", e.name)
                        put("job_title", e.jobTitle); put("area", e.area)
                    })
                }
            })
            put("reports", buildJsonArray {
                reports.forEach { r ->
                    add(buildJsonObject {
                        put("id", r.id); put("report_date", r.reportDate); put("daily_seq", r.dailySeq)
                        put("equipment_tag", r.equipmentTag); put("equipment_name", r.equipmentName)
                        put("work_type", r.workType); put("work_details", r.workDetails)
                        put("motor_serial_number", r.motorSerialNumber)
                        put("additional_equipment", r.additionalEquipment)
                        put("notes", r.notes)
                        put("attachments", r.attachments); put("spare_parts", r.spareParts)
                        put("safety_compliance", r.safetyCompliance)
                        put("instruction_compliance", r.instructionCompliance)
                        put("housekeeping_compliance", r.housekeepingCompliance)
                        put("created_at", r.createdAt); put("updated_at", r.updatedAt)
                    })
                }
            })
            put("report_technicians", buildJsonArray {
                techs.forEach { t ->
                    add(buildJsonObject {
                        put("report_id", t.reportId); put("code_no", t.codeNo); put("sap_no", t.sapNo)
                        put("name", t.name); put("job_title", t.jobTitle)
                        put("performance_score", t.performanceScore)
                        put("safety_compliance", t.safetyCompliance)
                        put("instruction_compliance", t.instructionCompliance)
                        put("housekeeping_compliance", t.housekeepingCompliance)
                        put("position_order", t.positionOrder)
                    })
                }
            })
            put("evaluations", buildJsonArray {
                evals.forEach { e ->
                    add(buildJsonObject {
                        put("employee_code", e.employeeCode); put("score", e.score)
                        put("notes", e.notes); put("updated_at", e.updatedAt)
                    })
                }
            })
            put("attendance", buildJsonArray {
                attendance.forEach { a ->
                    add(buildJsonObject {
                        put("employee_code", a.employeeCode); put("attendance_date", a.attendanceDate)
                        put("status", a.status); put("shift_from", a.shiftFrom)
                        put("shift_to", a.shiftTo); put("notes", a.notes); put("updated_at", a.updatedAt)
                    })
                }
            })
            put("work_categories", buildJsonArray {
                categories.forEach { c ->
                    add(buildJsonObject {
                        put("name", c.name); put("description", c.description)
                        put("is_active", c.isActive); put("created_at", c.createdAt); put("updated_at", c.updatedAt)
                    })
                }
            })
            put("lubrication", buildJsonArray {
                lubrication.forEach { l ->
                    add(buildJsonObject {
                        put("tag", l.tag); put("equipment_name", l.equipmentName)
                        put("bearing_front", l.bearingFront); put("bearing_rear", l.bearingRear)
                        put("interval_hours", l.intervalHours); put("last_grease_at", l.lastGreaseAt)
                        put("updated_at", l.updatedAt)
                    })
                }
            })
        }
        val pretty = Json { prettyPrint = true }
        pretty.encodeToString(JsonObject.serializer(), root)
    }

    data class RestoreResult(val equipment: Int, val employees: Int, val reports: Int)

    suspend fun restoreBackupJson(rawJson: String): RestoreResult = withContext(Dispatchers.IO) {
        val root = json.parseToJsonElement(rawJson).jsonObject
        var eqCount = 0
        var empCount = 0
        var repCount = 0

        fun JsonObject.str(vararg keys: String): String {
            for (k in keys) {
                val el = this[k] ?: continue
                val v = el.jsonPrimitive.content
                if (v != "null") return v
            }
            return ""
        }

        db.withTransaction {
            val eqArray = root["equipment"] as? JsonArray
            eqArray?.forEach { el ->
                val o = el.jsonObject
                db.equipmentDao().upsert(
                    EquipmentEntity(
                        tag = o.str("tag"),
                        description = o.str("description"),
                        type = o.str("type"),
                        kw = o.str("kw"),
                        rpm = o.str("rpm"),
                        amps = o.str("amps"),
                        voltage = o.str("voltage"),
                        frame = o.str("frame"),
                        bearingDe = o.str("bearing_de", "bearingDe"),
                        bearingNde = o.str("bearing_nde", "bearingNde"),
                        greaseType = o.str("grease_type", "greaseType"),
                        make = o.str("make"),
                        stockQty = o.str("stock_qty", "stockQty"),
                        notes = o.str("notes"),
                        serialNumber = o.str("serial_number", "serialNumber"),
                        sapCode = o.str("sap_code", "sapCode"),
                    ),
                )
                eqCount++
            }

            val empArray = root["employees"] as? JsonArray
            empArray?.forEach { el ->
                val o = el.jsonObject
                db.employeeDao().upsert(
                    EmployeeEntity(
                        codeNo = o.str("code_no", "codeNo"),
                        sapNo = o.str("sap_no", "sapNo"),
                        name = o.str("name"),
                        jobTitle = o.str("job_title", "jobTitle"),
                        area = o.str("area"),
                    ),
                )
                empCount++
            }

            val repArray = root["reports"] as? JsonArray
            val techArray = root["report_technicians"] as? JsonArray
            val techsByOldId = mutableMapOf<Long, MutableList<JsonObject>>()
            techArray?.forEach { el ->
                val o = el.jsonObject
                val rid = o["report_id"]?.jsonPrimitive?.longOrNull ?: -1L
                techsByOldId.getOrPut(rid) { mutableListOf() }.add(o)
            }

            if (repArray != null && repArray.isNotEmpty()) {
                db.reportTechnicianDao().deleteAll()
                db.reportDao().deleteAll()
                repArray.forEach { el ->
                    val o = el.jsonObject
                    val oldId = o["id"]?.jsonPrimitive?.longOrNull ?: -1L
                    val newId = db.reportDao().insert(
                        ReportEntity(
                            reportDate = o.str("report_date"),
                            dailySeq = o["daily_seq"]?.jsonPrimitive?.intOrNull ?: 1,
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            workType = o.str("work_type"),
                            workDetails = o.str("work_details"),
                            motorSerialNumber = o.str("motor_serial_number"),
                            additionalEquipment = o.str("additional_equipment").ifBlank { "[]" },
                            notes = o.str("notes"),
                            attachments = o.str("attachments").ifBlank { "[]" },
                            spareParts = o.str("spare_parts").ifBlank { "[]" },
                            safetyCompliance = o["safety_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            instructionCompliance = o["instruction_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            housekeepingCompliance = o["housekeeping_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            createdAt = o.str("created_at").ifBlank { nowIso() },
                            updatedAt = o.str("updated_at").ifBlank { nowIso() },
                        ),
                    )
                    val techEntities = techsByOldId[oldId].orEmpty().mapIndexed { idx, to ->
                        ReportTechnicianEntity(
                            reportId = newId,
                            codeNo = to.str("code_no", "codeNo"),
                            sapNo = to.str("sap_no", "sapNo"),
                            name = to.str("name"),
                            jobTitle = to.str("job_title", "jobTitle"),
                            performanceScore = to["performance_score"]?.jsonPrimitive?.intOrNull ?: 100,
                            safetyCompliance = to["safety_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            instructionCompliance = to["instruction_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            housekeepingCompliance = to["housekeeping_compliance"]?.jsonPrimitive?.intOrNull ?: 100,
                            positionOrder = to["position_order"]?.jsonPrimitive?.intOrNull ?: idx,
                        )
                    }
                    if (techEntities.isNotEmpty()) db.reportTechnicianDao().insertAll(techEntities)
                    repCount++
                }
            }

            (root["work_categories"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                db.workCategoryDao().insertIgnore(
                    WorkCategoryEntity(
                        name = o.str("name"),
                        description = o.str("description"),
                        isActive = o["is_active"]?.jsonPrimitive?.intOrNull ?: 1,
                        createdAt = o.str("created_at").ifBlank { nowIso() },
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    ),
                )
            }

            (root["attendance"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                db.attendanceDao().upsert(
                    AttendanceEntity(
                        employeeCode = o.str("employee_code"),
                        attendanceDate = o.str("attendance_date"),
                        status = o.str("status"),
                        shiftFrom = o.str("shift_from"),
                        shiftTo = o.str("shift_to"),
                        notes = o.str("notes"),
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    ),
                )
            }

            (root["lubrication"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                db.lubricationDao().upsert(
                    LubricationEntity(
                        tag = o.str("tag"),
                        equipmentName = o.str("equipment_name"),
                        bearingFront = o.str("bearing_front"),
                        bearingRear = o.str("bearing_rear"),
                        intervalHours = o["interval_hours"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        lastGreaseAt = o.str("last_grease_at"),
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    ),
                )
            }

            (root["evaluations"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                db.evaluationDao().upsert(
                    EvaluationEntity(
                        employeeCode = o.str("employee_code"),
                        score = o["score"]?.jsonPrimitive?.intOrNull ?: 0,
                        notes = o.str("notes"),
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    ),
                )
            }
        }
        RestoreResult(eqCount, empCount, repCount)
    }

    // ---------- Mappers ----------
    private fun EquipmentEntity.toModel() = EquipmentItem(
        tag = tag,
        description = description,
        type = type,
        kw = kw,
        rpm = rpm,
        amps = amps,
        voltage = voltage,
        frame = frame,
        bearingDe = bearingDe,
        bearingNde = bearingNde,
        greaseType = greaseType,
        make = make,
        stockQty = stockQty,
        notes = notes,
        serialNumber = serialNumber,
        sapCode = sapCode,
    )

    private fun EquipmentItem.toEntity() = EquipmentEntity(
        tag = tag.trim(),
        description = description.trim(),
        type = type.trim(),
        kw = kw.trim(),
        rpm = rpm.trim(),
        amps = amps.trim(),
        voltage = voltage.trim(),
        frame = frame.trim(),
        bearingDe = bearingDe.trim(),
        bearingNde = bearingNde.trim(),
        greaseType = greaseType.trim(),
        make = make.trim(),
        stockQty = stockQty.trim(),
        notes = notes.trim(),
        serialNumber = serialNumber.trim(),
        sapCode = sapCode.trim(),
    )

    private fun EmployeeEntity.toModel() = Employee(codeNo, sapNo, name, jobTitle, area)
    private fun Employee.toEntity() = EmployeeEntity(codeNo.trim(), sapNo.trim(), name.trim(), jobTitle.trim(), area.trim())
    private fun ReportTechnicianEntity.toModel() = ReportTechnician(
        codeNo, sapNo, name, jobTitle, performanceScore, safetyCompliance, instructionCompliance, housekeepingCompliance,
    )

    private fun LubricationEntity.toModel() = LubricationRecord(
        tag = tag,
        equipmentName = equipmentName,
        bearingFront = bearingFront,
        bearingRear = bearingRear,
        intervalHours = intervalHours,
        lastGreaseAt = lastGreaseAt,
        updatedAt = updatedAt,
        totalQuantityGrams = totalQuantityGrams,
        doseQuantityGrams = doseQuantityGrams,
        totalDoses = totalDoses.coerceAtLeast(1),
        completedDoses = completedDoses,
        doseIntervalHours = doseIntervalHours,
        firstDoseAt = firstDoseAt,
        secondDoseAt = secondDoseAt,
        nextDoseAt = nextDoseAt,
        doseHistory = decodeStringList(doseHistory),
    )

    private fun VibrationRecordEntity.toModel() = VibrationRecord(
        id = id,
        equipmentTag = equipmentTag,
        equipmentName = equipmentName,
        recordedDate = recordedDate,
        recordedAt = recordedAt,
        machineGroup = IsoMachineGroup.fromKey(machineGroup),
        isFlexibleFoundation = foundation.equals("FLEXIBLE", ignoreCase = true),
        velocityDeMms = velocityMms,
        velocityNdeMms = velocityNdeMms,
        velDeV = velocityDeVMms,
        velDeH = velocityDeHMms,
        velDeA = velocityDeAMms,
        velNdeV = velocityNdeVMms,
        velNdeH = velocityNdeHMms,
        velNdeA = velocityNdeAMms,
        accelerationDeG = accelerationG,
        accelerationNdeG = accelerationNdeG,
        accDeV = accelerationDeVG,
        accDeH = accelerationDeHG,
        accDeA = accelerationDeAG,
        accNdeV = accelerationNdeVG,
        accNdeH = accelerationNdeHG,
        accNdeA = accelerationNdeAG,
        displacementUm = displacementUm,
        bearingTempC = bearingTempC,
        overallZone = VibrationZone.fromKey(overallZone),
        notes = notes,
        createdAt = createdAt,
    )

    private fun InsulationTestEntity.toModel() = InsulationTestRecord(
        id = id,
        equipmentTag = equipmentTag,
        equipmentName = equipmentName,
        testDate = testDate,
        testVoltage = testVoltage,
        temperatureC = temperatureC,
        testerName = testerName,
        ue = InsulationReading(ueValue, ResistanceUnit.fromSymbol(ueUnit), ueDar),
        ve = InsulationReading(veValue, ResistanceUnit.fromSymbol(veUnit), veDar),
        we = InsulationReading(weValue, ResistanceUnit.fromSymbol(weUnit), weDar),
        uv = InsulationReading(uvValue, ResistanceUnit.fromSymbol(uvUnit), uvDar),
        vw = InsulationReading(vwValue, ResistanceUnit.fromSymbol(vwUnit), vwDar),
        wu = InsulationReading(wuValue, ResistanceUnit.fromSymbol(wuUnit), wuDar),
        contU1U2 = contU1U2,
        contV1V2 = contV1V2,
        contW1W2 = contW1W2,
        contStatus = contStatus,
        notes = notes,
        createdAt = createdAt,
    )

    private fun ScheduledTaskEntity.toModel() = ScheduledTask(
        id = id,
        scheduledDate = scheduledDate,
        taskType = ScheduledTaskType.fromKey(taskType),
        equipmentTag = equipmentTag,
        equipmentName = equipmentName,
        title = title,
        notes = notes,
        isCompleted = isCompleted == 1,
        reminderEnabled = reminderEnabled == 1,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun ThermalInspectionEntity.toModel() = ThermalInspection(
        id = id,
        inspectionDate = inspectionDate,
        equipmentTag = equipmentTag,
        equipmentName = equipmentName,
        location = location,
        powerRating = powerRating,
        targetType = ThermalTargetType.fromKey(targetType),
        maxTempC = maxTempC,
        ambientTempC = ambientTempC,
        status = ThermalStatus.fromKey(status),
        engineerName = engineerName,
        photoPaths = decodeStringList(photoPaths),
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun MotorMapEntity.toModel() = MotorMapRecord(
        serialNumber = serialNumber,
        kw = kw,
        voltage = voltage,
        amps = amps,
        rpm = rpm,
        frame = frame,
        make = make,
        bearingDe = bearingDe,
        bearingNde = bearingNde,
        linkedTags = decodeStringList(linkedTags),
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    // ---------- Full Offline ZIP Backup & Restore ----------
    suspend fun createFullBackupZipFile(): File =
        FullZipBackupManager.createBackupZipFile(context, db)

    suspend fun saveFullBackupZipToUri(uri: Uri) =
        FullZipBackupManager.writeBackupZipToUri(context, db, uri)

    suspend fun restoreFullBackupFromUri(uri: Uri): FullRestoreSummary =
        FullZipBackupManager.restoreFromUri(context, db, this, uri)

    // ---------- Team Contact Tree (تواصل بي) ----------
    suspend fun getAllContacts(): List<ContactMember> = withContext(Dispatchers.IO) {
        db.contactMemberDao().getAll()
            .map { it.toModel() }
            .sortedWith(compareBy<ContactMember> { it.role.level }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    suspend fun saveContact(member: ContactMember): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        val safeParentId = member.parentId?.takeIf { it != member.id }
        db.contactMemberDao().upsert(
            ContactMemberEntity(
                id = member.id,
                name = member.name.trim(),
                phone = member.phone.trim(),
                role = member.role.key,
                parentId = safeParentId,
                department = member.department.trim(),
                photoPath = member.photoPath.trim(),
                notes = member.notes.trim(),
                createdAt = member.createdAt.ifBlank { now },
                updatedAt = now,
            ),
        )
    }

    suspend fun deleteContact(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.contactMemberDao().clearChildrenParent(id)
            db.contactMemberDao().deleteById(id)
        }
    }

    private fun ContactMemberEntity.toModel() = ContactMember(
        id = id,
        name = name,
        phone = phone,
        role = ContactRole.fromKey(role),
        parentId = parentId,
        department = department,
        photoPath = photoPath,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
