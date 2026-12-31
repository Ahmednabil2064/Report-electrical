package com.example.report.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.report.data.db.AppDatabase
import com.example.report.data.db.AttendanceEntity
import com.example.report.data.db.EmployeeEntity
import com.example.report.data.db.EquipmentEntity
import com.example.report.data.db.EvaluationEntity
import com.example.report.data.db.InsulationTestEntity
import com.example.report.data.db.LubricationEntity
import com.example.report.data.db.ReportEntity
import com.example.report.data.db.ReportTechnicianEntity
import com.example.report.data.db.ScheduledTaskEntity
import com.example.report.data.db.VibrationRecordEntity
import com.example.report.data.db.WorkCategoryEntity
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.EquipmentRef
import com.example.report.data.model.InsulationReading
import com.example.report.data.model.InsulationTestRecord
import com.example.report.data.model.IsoMachineGroup
import com.example.report.data.model.LubricationRecord
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.ReportTechnician
import com.example.report.data.model.ResistanceUnit
import com.example.report.data.model.ScheduledTask
import com.example.report.data.model.ScheduledTaskType
import com.example.report.data.model.VibrationRecord
import com.example.report.data.model.VibrationZone
import com.example.report.data.model.WorkCategory
import com.example.report.data.model.WorkType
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
            val extraEquipment = decodeEquipmentList(r.additionalEquipment)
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

    private fun decodeEquipmentList(raw: String): List<EquipmentRef> = try {
        json.decodeFromString<List<EquipmentRef>>(raw)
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
                            report.additionalEquipment.filter { it.tag.isNotBlank() }.map {
                                EquipmentRef(it.tag.trim(), it.name.trim(), it.serialNumber.trim())
                            },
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
                            report.additionalEquipment.filter { it.tag.isNotBlank() }.map {
                                EquipmentRef(it.tag.trim(), it.name.trim(), it.serialNumber.trim())
                            },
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
                accelerationG = record.maxAccelDe,
                accelerationNdeG = record.maxAccelNde,
                velDeV = record.velocityDeV,
                velDeH = record.velocityDeH,
                velDeA = record.velocityDeA,
                velNdeV = record.velocityNdeV,
                velNdeH = record.velocityNdeH,
                velNdeA = record.velocityNdeA,
                accDeV = record.accelDeV,
                accDeH = record.accelDeH,
                accDeA = record.accelDeA,
                accNdeV = record.accelNdeV,
                accNdeH = record.accelNdeH,
                accNdeA = record.accelNdeA,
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
        val vibrations = db.vibrationDao().getAll()
        val insulations = db.insulationTestDao().getAll()
        val schedules = db.scheduledTaskDao().getAll()

        val root = buildJsonObject {
            put("app", "CementMaintLog")
            put("version", 4)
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
                        put("total_quantity_grams", l.totalQuantityGrams)
                        put("dose_quantity_grams", l.doseQuantityGrams)
                        put("total_doses", l.totalDoses); put("completed_doses", l.completedDoses)
                        put("dose_interval_hours", l.doseIntervalHours)
                        put("first_dose_at", l.firstDoseAt); put("second_dose_at", l.secondDoseAt)
                        put("next_dose_at", l.nextDoseAt); put("dose_history", l.doseHistory)
                    })
                }
            })
            put("vibration_records", buildJsonArray {
                vibrations.forEach { v ->
                    add(buildJsonObject {
                        put("equipment_tag", v.equipmentTag); put("equipment_name", v.equipmentName)
                        put("recorded_date", v.recordedDate); put("recorded_at", v.recordedAt)
                        put("machine_group", v.machineGroup); put("foundation", v.foundation)
                        put("velocity_mms", v.velocityMms); put("velocity_nde_mms", v.velocityNdeMms)
                        put("acceleration_g", v.accelerationG); put("acceleration_nde_g", v.accelerationNdeG)
                        put("vel_de_v", v.velDeV); put("vel_de_h", v.velDeH); put("vel_de_a", v.velDeA)
                        put("vel_nde_v", v.velNdeV); put("vel_nde_h", v.velNdeH); put("vel_nde_a", v.velNdeA)
                        put("acc_de_v", v.accDeV); put("acc_de_h", v.accDeH); put("acc_de_a", v.accDeA)
                        put("acc_nde_v", v.accNdeV); put("acc_nde_h", v.accNdeH); put("acc_nde_a", v.accNdeA)
                        put("displacement_um", v.displacementUm); put("bearing_temp_c", v.bearingTempC)
                        put("overall_zone", v.overallZone); put("notes", v.notes); put("created_at", v.createdAt)
                    })
                }
            })
            put("insulation_tests", buildJsonArray {
                insulations.forEach { t ->
                    add(buildJsonObject {
                        put("equipment_tag", t.equipmentTag); put("equipment_name", t.equipmentName)
                        put("test_date", t.testDate); put("test_voltage", t.testVoltage)
                        put("temperature_c", t.temperatureC); put("tester_name", t.testerName)
                        put("ue_value", t.ueValue); put("ue_unit", t.ueUnit); put("ue_dar", t.ueDar)
                        put("ve_value", t.veValue); put("ve_unit", t.veUnit); put("ve_dar", t.veDar)
                        put("we_value", t.weValue); put("we_unit", t.weUnit); put("we_dar", t.weDar)
                        put("uv_value", t.uvValue); put("uv_unit", t.uvUnit); put("uv_dar", t.uvDar)
                        put("vw_value", t.vwValue); put("vw_unit", t.vwUnit); put("vw_dar", t.vwDar)
                        put("wu_value", t.wuValue); put("wu_unit", t.wuUnit); put("wu_dar", t.wuDar)
                        put("cont_u1_u2", t.contU1U2); put("cont_v1_v2", t.contV1V2); put("cont_w1_w2", t.contW1W2)
                        put("cont_status", t.contStatus); put("notes", t.notes); put("created_at", t.createdAt)
                    })
                }
            })
            put("maintenance_schedule", buildJsonArray {
                schedules.forEach { s ->
                    add(buildJsonObject {
                        put("scheduled_date", s.scheduledDate); put("task_type", s.taskType)
                        put("equipment_tag", s.equipmentTag); put("equipment_name", s.equipmentName)
                        put("title", s.title); put("notes", s.notes)
                        put("is_completed", s.isCompleted); put("reminder_enabled", s.reminderEnabled)
                        put("created_at", s.createdAt); put("updated_at", s.updatedAt)
                    })
                }
            })
        }
        val pretty = Json { prettyPrint = true }
        pretty.encodeToString(JsonObject.serializer(), root)
    }

    data class RestoreResult(
        val equipment: Int,
        val employees: Int,
        val reports: Int,
        val vibrations: Int = 0,
        val insulations: Int = 0,
        val schedules: Int = 0,
    )

    suspend fun restoreBackupJson(rawJson: String): RestoreResult = withContext(Dispatchers.IO) {
        val root = json.parseToJsonElement(rawJson).jsonObject
        var eqCount = 0
        var empCount = 0
        var repCount = 0
        var vibCount = 0
        var insCount = 0
        var schCount = 0

        fun JsonObject.str(vararg keys: String): String {
            for (k in keys) {
                val el = this[k] ?: continue
                val v = el.jsonPrimitive.content
                if (v != "null") return v
            }
            return ""
        }

        fun JsonObject.dbl(key: String): Double =
            this[key]?.jsonPrimitive?.doubleOrNull ?: 0.0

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
                        intervalHours = o.dbl("interval_hours"),
                        lastGreaseAt = o.str("last_grease_at"),
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                        totalQuantityGrams = o.dbl("total_quantity_grams"),
                        doseQuantityGrams = o.dbl("dose_quantity_grams"),
                        totalDoses = (o["total_doses"]?.jsonPrimitive?.intOrNull ?: 1).coerceAtLeast(1),
                        completedDoses = o["completed_doses"]?.jsonPrimitive?.intOrNull ?: 0,
                        doseIntervalHours = o.dbl("dose_interval_hours"),
                        firstDoseAt = o.str("first_dose_at"),
                        secondDoseAt = o.str("second_dose_at"),
                        nextDoseAt = o.str("next_dose_at"),
                        doseHistory = o.str("dose_history").ifBlank { "[]" },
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

            val vibArray = root["vibration_records"] as? JsonArray
            if (vibArray != null && vibArray.isNotEmpty()) {
                db.vibrationDao().deleteAll()
                vibArray.forEach { el ->
                    val o = el.jsonObject
                    db.vibrationDao().insert(
                        VibrationRecordEntity(
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            recordedDate = o.str("recorded_date"),
                            recordedAt = o.str("recorded_at").ifBlank { nowIso() },
                            machineGroup = o.str("machine_group").ifBlank { "GROUP_2" },
                            foundation = o.str("foundation").ifBlank { "RIGID" },
                            velocityMms = o.dbl("velocity_mms"),
                            velocityNdeMms = o.dbl("velocity_nde_mms"),
                            accelerationG = o.dbl("acceleration_g"),
                            accelerationNdeG = o.dbl("acceleration_nde_g"),
                            velDeV = o.dbl("vel_de_v"),
                            velDeH = o.dbl("vel_de_h"),
                            velDeA = o.dbl("vel_de_a"),
                            velNdeV = o.dbl("vel_nde_v"),
                            velNdeH = o.dbl("vel_nde_h"),
                            velNdeA = o.dbl("vel_nde_a"),
                            accDeV = o.dbl("acc_de_v"),
                            accDeH = o.dbl("acc_de_h"),
                            accDeA = o.dbl("acc_de_a"),
                            accNdeV = o.dbl("acc_nde_v"),
                            accNdeH = o.dbl("acc_nde_h"),
                            accNdeA = o.dbl("acc_nde_a"),
                            displacementUm = o.dbl("displacement_um"),
                            bearingTempC = o.str("bearing_temp_c"),
                            overallZone = o.str("overall_zone").ifBlank { "NORMAL" },
                            notes = o.str("notes"),
                            createdAt = o.str("created_at").ifBlank { nowIso() },
                        ),
                    )
                    vibCount++
                }
            }

            val insArray = root["insulation_tests"] as? JsonArray
            if (insArray != null && insArray.isNotEmpty()) {
                db.insulationTestDao().deleteAll()
                insArray.forEach { el ->
                    val o = el.jsonObject
                    db.insulationTestDao().insert(
                        InsulationTestEntity(
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            testDate = o.str("test_date"),
                            testVoltage = o.str("test_voltage").ifBlank { "1000V" },
                            temperatureC = o.str("temperature_c"),
                            testerName = o.str("tester_name"),
                            ueValue = o.str("ue_value"), ueUnit = o.str("ue_unit").ifBlank { "MΩ" }, ueDar = o.str("ue_dar"),
                            veValue = o.str("ve_value"), veUnit = o.str("ve_unit").ifBlank { "MΩ" }, veDar = o.str("ve_dar"),
                            weValue = o.str("we_value"), weUnit = o.str("we_unit").ifBlank { "MΩ" }, weDar = o.str("we_dar"),
                            uvValue = o.str("uv_value"), uvUnit = o.str("uv_unit").ifBlank { "MΩ" }, uvDar = o.str("uv_dar"),
                            vwValue = o.str("vw_value"), vwUnit = o.str("vw_unit").ifBlank { "MΩ" }, vwDar = o.str("vw_dar"),
                            wuValue = o.str("wu_value"), wuUnit = o.str("wu_unit").ifBlank { "MΩ" }, wuDar = o.str("wu_dar"),
                            contU1U2 = o.str("cont_u1_u2"), contV1V2 = o.str("cont_v1_v2"), contW1W2 = o.str("cont_w1_w2"),
                            contStatus = o.str("cont_status").ifBlank { "PASS" },
                            notes = o.str("notes"),
                            createdAt = o.str("created_at").ifBlank { nowIso() },
                        ),
                    )
                    insCount++
                }
            }

            val schArray = root["maintenance_schedule"] as? JsonArray
            if (schArray != null && schArray.isNotEmpty()) {
                db.scheduledTaskDao().deleteAll()
                schArray.forEach { el ->
                    val o = el.jsonObject
                    db.scheduledTaskDao().upsert(
                        ScheduledTaskEntity(
                            scheduledDate = o.str("scheduled_date"),
                            taskType = o.str("task_type").ifBlank { "PM" },
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            title = o.str("title"),
                            notes = o.str("notes"),
                            isCompleted = o["is_completed"]?.jsonPrimitive?.intOrNull ?: 0,
                            reminderEnabled = o["reminder_enabled"]?.jsonPrimitive?.intOrNull ?: 1,
                            createdAt = o.str("created_at").ifBlank { nowIso() },
                            updatedAt = o.str("updated_at").ifBlank { nowIso() },
                        ),
                    )
                    schCount++
                }
            }
        }
        RestoreResult(eqCount, empCount, repCount, vibCount, insCount, schCount)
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
        accelerationDeG = accelerationG,
        accelerationNdeG = accelerationNdeG,
        velocityDeV = velDeV,
        velocityDeH = velDeH,
        velocityDeA = velDeA,
        velocityNdeV = velNdeV,
        velocityNdeH = velNdeH,
        velocityNdeA = velNdeA,
        accelDeV = accDeV,
        accelDeH = accDeH,
        accelDeA = accDeA,
        accelNdeV = accNdeV,
        accelNdeH = accNdeH,
        accelNdeA = accNdeA,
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
}
