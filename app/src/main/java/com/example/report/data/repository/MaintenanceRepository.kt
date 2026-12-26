package com.example.report.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.report.data.db.AppDatabase
import com.example.report.data.db.AttendanceEntity
import com.example.report.data.db.EmployeeEntity
import com.example.report.data.db.EquipmentEntity
import com.example.report.data.db.EvaluationEntity
import com.example.report.data.db.LubricationEntity
import com.example.report.data.db.ReportEntity
import com.example.report.data.db.ReportTechnicianEntity
import com.example.report.data.db.WorkCategoryEntity
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.LubricationRecord
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.ReportTechnician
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
            MaintenanceReport(
                id = r.id,
                reportDate = r.reportDate,
                dailySeq = r.dailySeq,
                equipmentTag = r.equipmentTag,
                equipmentName = r.equipmentName,
                workType = WorkType.fromKey(r.workType),
                workDetails = r.workDetails,
                motorSerialNumber = r.motorSerialNumber,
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
            "Present" to 0,
            "Absent" to 0,
            "Sick Leave" to 0,
            "Annual Leave" to 0,
            "Shift Change" to 0,
            "Rest" to 0,
            "Present on Rest Day" to 0,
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
            ),
        )
    }

    suspend fun confirmLubrication(tag: String) = withContext(Dispatchers.IO) {
        db.lubricationDao().confirmLubrication(tag.trim(), nowIso())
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
        tag, description, type, kw, rpm, amps, voltage, frame,
        bearingDe, bearingNde, greaseType, make, stockQty, notes,
    )

    private fun EquipmentItem.toEntity() = EquipmentEntity(
        tag.trim(), description.trim(), type.trim(), kw.trim(), rpm.trim(), amps.trim(),
        voltage.trim(), frame.trim(), bearingDe.trim(), bearingNde.trim(), greaseType.trim(),
        make.trim(), stockQty.trim(), notes.trim(),
    )

    private fun EmployeeEntity.toModel() = Employee(codeNo, sapNo, name, jobTitle, area)
    private fun Employee.toEntity() = EmployeeEntity(codeNo.trim(), sapNo.trim(), name.trim(), jobTitle.trim(), area.trim())
    private fun ReportTechnicianEntity.toModel() = ReportTechnician(
        codeNo, sapNo, name, jobTitle, performanceScore, safetyCompliance, instructionCompliance, housekeepingCompliance,
    )

    private fun LubricationEntity.toModel() = LubricationRecord(
        tag, equipmentName, bearingFront, bearingRear, intervalHours, lastGreaseAt, updatedAt,
    )
}
