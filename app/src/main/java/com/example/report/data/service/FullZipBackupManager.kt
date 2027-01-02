package com.example.report.data.service

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.room.withTransaction
import com.example.report.BuildConfig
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
import com.example.report.data.repository.MaintenanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class FullRestoreSummary(
    val equipment: Int = 0,
    val employees: Int = 0,
    val reports: Int = 0,
    val attendance: Int = 0,
    val lubrication: Int = 0,
    val vibrations: Int = 0,
    val insulations: Int = 0,
    val schedules: Int = 0,
    val thermals: Int = 0,
    val motorMaps: Int = 0,
    val contacts: Int = 0,
    val mediaFiles: Int = 0,
    val flowPins: Int = 0,
    val backupVersion: Int = 1,
) {
    fun toArabicSummary(): String = buildString {
        append("تمت الاستعادة بنجاح: ")
        append("$reports تقرير • ")
        append("$equipment معدة • ")
        append("$employees موظف • ")
        append("$lubrication تشحيم • ")
        append("$vibrations اهتزاز • ")
        append("$insulations عزل • ")
        append("$schedules جدول • ")
        append("$thermals حراري • ")
        append("$motorMaps محرك")
        if (contacts > 0) append(" • $contacts جهة اتصال")
        if (mediaFiles > 0) append(" • $mediaFiles صورة")
        if (flowPins > 0) append(" • $flowPins مؤشر Flow")
    }
}

/**
 * Complete offline ZIP backup & restore engine for ALL app data:
 * - All 13 Room SQLite tables (preserving every column across updates)
 * - All report attachments & thermal inspection photos (relocated cleanly on restore)
 * - All Flow custom .M0 pins (SharedPreferences)
 * - Forward/backward compatible with legacy JSON backups (v1) and future schema additions
 *
 * Uses zero Google services, zero internet, and zero broad storage permissions.
 */
object FullZipBackupManager {
    private const val DATA_ENTRY_NAME = "backup_data.json"
    private const val MEDIA_PREFIX = "media/"
    private const val FLOW_PINS_PREFS = "flow_custom_pins"
    private const val BACKUP_FORMAT = "REPORT_FULL_ZIP"
    private const val BACKUP_VERSION = 3
    private const val DB_SCHEMA_VERSION = 6

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

    private fun fileStamp(): String = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())

    /** Builds a compressed ZIP file inside cacheDir/backups/ ready for Android Share Sheet. */
    suspend fun createBackupZipFile(
        context: Context,
        db: AppDatabase,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        // Clean old temporary backup zips to keep cache lean
        dir.listFiles()?.forEach { old -> if (old.extension == "zip") runCatching { old.delete() } }
        val outFile = File(dir, "REPORT_FullBackup_${fileStamp()}.zip")
        FileOutputStream(outFile).use { fos ->
            writeBackupZip(context, db, fos)
        }
        outFile
    }

    /** Writes a full compressed ZIP archive to any SAF OutputStream (Downloads / SD / USB). */
    suspend fun writeBackupZipToUri(
        context: Context,
        db: AppDatabase,
        uri: Uri,
    ) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            writeBackupZip(context, db, os)
        } ?: error("Unable to open destination file")
    }

    private suspend fun writeBackupZip(
        context: Context,
        db: AppDatabase,
        outputStream: OutputStream,
    ) {
        val equipment = db.equipmentDao().getAll()
        val employees = db.employeeDao().getAll()
        val reports = db.reportDao().getAll()
        val techs = db.reportTechnicianDao().getAll()
        val evals = db.evaluationDao().getAll()
        val attendance = db.attendanceDao().getAll()
        val categories = db.workCategoryDao().getAll()
        val lubrication = db.lubricationDao().getAllUnbounded()
        val vibrations = db.vibrationDao().getAllUnbounded()
        val insulations = db.insulationTestDao().getAllUnbounded()
        val schedules = db.scheduledTaskDao().getAll()
        val thermals = db.thermalInspectionDao().getAllUnbounded()
        val motorMaps = db.motorMapDao().getAll()
        val contacts = db.contactMemberDao().getAll()

        val flowPrefs = context.getSharedPreferences(FLOW_PINS_PREFS, Context.MODE_PRIVATE)
        val flowPinsMap = flowPrefs.all.mapNotNull { (k, v) ->
            val s = v as? String ?: return@mapNotNull null
            k to s
        }.toMap()

        // Collect all local media files referenced in reports & thermal inspections
        val mediaFiles = linkedMapOf<String, File>() // archiveName -> source File
        fun registerMedia(rawPath: String, bucket: String): String {
            val trimmed = rawPath.trim()
            if (trimmed.isEmpty()) return ""
            val file = resolveReadableFile(trimmed) ?: return trimmed
            val safeBase = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            var candidate = "$MEDIA_PREFIX${bucket}_$safeBase"
            var suffix = 1
            while (mediaFiles.containsKey(candidate) && mediaFiles[candidate]?.absolutePath != file.absolutePath) {
                candidate = "$MEDIA_PREFIX${bucket}_${suffix}_$safeBase"
                suffix++
            }
            mediaFiles[candidate] = file
            return candidate
        }

        fun rewritePathListJson(rawListJson: String, bucket: String): String {
            if (rawListJson.isBlank() || rawListJson == "[]") return "[]"
            val arr = runCatching { json.parseToJsonElement(rawListJson).jsonArray }.getOrNull() ?: return rawListJson
            val mapped = arr.map { el ->
                val raw = el.jsonPrimitive.content
                JsonPrimitive(registerMedia(raw, bucket))
            }
            return JsonArray(mapped).toString()
        }

        val root = buildJsonObject {
            put("format", BACKUP_FORMAT)
            put("app", "REPORT")
            put("version", BACKUP_VERSION)
            put("db_version", DB_SCHEMA_VERSION)
            put("app_version", BuildConfig.VERSION_NAME)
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
                        put("attachments", rewritePathListJson(r.attachments, "rep"))
                        put("spare_parts", r.spareParts)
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
                        put("total_doses", l.totalDoses)
                        put("completed_doses", l.completedDoses)
                        put("dose_interval_hours", l.doseIntervalHours)
                        put("first_dose_at", l.firstDoseAt)
                        put("second_dose_at", l.secondDoseAt)
                        put("next_dose_at", l.nextDoseAt)
                        put("dose_history", l.doseHistory)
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
                        put("velocity_de_v_mms", v.velocityDeVMms); put("velocity_de_h_mms", v.velocityDeHMms); put("velocity_de_a_mms", v.velocityDeAMms)
                        put("velocity_nde_v_mms", v.velocityNdeVMms); put("velocity_nde_h_mms", v.velocityNdeHMms); put("velocity_nde_a_mms", v.velocityNdeAMms)
                        put("acceleration_g", v.accelerationG); put("acceleration_nde_g", v.accelerationNdeG)
                        put("acceleration_de_v_g", v.accelerationDeVG); put("acceleration_de_h_g", v.accelerationDeHG); put("acceleration_de_a_g", v.accelerationDeAG)
                        put("acceleration_nde_v_g", v.accelerationNdeVG); put("acceleration_nde_h_g", v.accelerationNdeHG); put("acceleration_nde_a_g", v.accelerationNdeAG)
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

            put("thermal_inspections", buildJsonArray {
                thermals.forEach { th ->
                    add(buildJsonObject {
                        put("inspection_date", th.inspectionDate); put("equipment_tag", th.equipmentTag)
                        put("equipment_name", th.equipmentName); put("location", th.location)
                        put("power_rating", th.powerRating); put("target_type", th.targetType)
                        put("max_temp_c", th.maxTempC); put("ambient_temp_c", th.ambientTempC)
                        put("status", th.status); put("engineer_name", th.engineerName)
                        put("photo_paths", rewritePathListJson(th.photoPaths, "thm"))
                        put("notes", th.notes); put("created_at", th.createdAt); put("updated_at", th.updatedAt)
                    })
                }
            })

            put("motor_map", buildJsonArray {
                motorMaps.forEach { m ->
                    add(buildJsonObject {
                        put("serial_number", m.serialNumber); put("kw", m.kw); put("voltage", m.voltage)
                        put("amps", m.amps); put("rpm", m.rpm); put("frame", m.frame); put("make", m.make)
                        put("bearing_de", m.bearingDe); put("bearing_nde", m.bearingNde)
                        put("linked_tags", m.linkedTags); put("notes", m.notes)
                        put("created_at", m.createdAt); put("updated_at", m.updatedAt)
                    })
                }
            })

            put("flow_custom_pins", buildJsonObject {
                flowPinsMap.forEach { (k, v) -> put(k, v) }
            })

            put("contact_members", buildJsonArray {
                contacts.forEach { c ->
                    add(buildJsonObject {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("role", c.role)
                        if (c.parentId != null) put("parent_id", c.parentId)
                        put("department", c.department)
                        put("photo_path", registerMedia(c.photoPath, "cnt"))
                        put("notes", c.notes)
                        put("created_at", c.createdAt)
                        put("updated_at", c.updatedAt)
                    })
                }
            })
        }

        val jsonBytes = json.encodeToString(JsonObject.serializer(), root).toByteArray(Charsets.UTF_8)

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            zos.putNextEntry(ZipEntry(DATA_ENTRY_NAME))
            zos.write(jsonBytes)
            zos.closeEntry()

            mediaFiles.forEach { (entryName, file) ->
                if (file.exists() && file.canRead()) {
                    zos.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }

    /**
     * Restores data from ANY selected Uri: automatically detects full `.zip` backups
     * (including photos & Flow pins) AND legacy plain `.json` backups!
     */
    suspend fun restoreFromUri(
        context: Context,
        db: AppDatabase,
        repository: MaintenanceRepository,
        uri: Uri,
    ): FullRestoreSummary = withContext(Dispatchers.IO) {
        val rawHeader = ByteArray(4)
        val isZip = context.contentResolver.openInputStream(uri)?.use { stream ->
            val read = stream.read(rawHeader)
            read >= 2 && rawHeader[0] == 'P'.code.toByte() && rawHeader[1] == 'K'.code.toByte()
        } ?: error("Unable to read selected backup file")

        val restoredMediaMap = mutableMapOf<String, String>() // archiveName -> absolute local path
        val rawJson: String

        if (isZip) {
            val mediaDir = File(context.filesDir, "restored_media").apply { mkdirs() }
            val mediaDirCanonical = mediaDir.canonicalPath
            var extractedJson: String? = null
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(BufferedInputStream(stream)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.replace('\\', '/')
                        if (!entry.isDirectory && !name.contains("..")) {
                            if (name == DATA_ENTRY_NAME || (extractedJson == null && name.endsWith(".json", ignoreCase = true))) {
                                extractedJson = zis.readBytes().toString(Charsets.UTF_8)
                            } else if (name.startsWith(MEDIA_PREFIX)) {
                                val safeName = File(name).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                val outFile = File(mediaDir, safeName)
                                if (outFile.canonicalPath.startsWith(mediaDirCanonical)) {
                                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                                    restoredMediaMap[name] = outFile.absolutePath
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            rawJson = extractedJson ?: error("ZIP file does not contain backup_data.json")
        } else {
            rawJson = context.contentResolver.openInputStream(uri)?.use { stream ->
                readStreamUtf8(stream)
            } ?: error("Unable to read JSON backup")
        }

        val summary = SupabaseAutoSyncCoordinator.runWithoutAutoSync {
            restoreFromJsonString(context, db, rawJson, restoredMediaMap)
        }
        rescheduleReminders(context, repository)
        summary
    }

    /** Restores a full compressed ZIP backup directly from a local [File] (used by Supabase sync). */
    suspend fun restoreFromZipFile(
        context: Context,
        db: AppDatabase,
        repository: MaintenanceRepository,
        zipFile: File,
    ): FullRestoreSummary = withContext(Dispatchers.IO) {
        val restoredMediaMap = mutableMapOf<String, String>()
        val mediaDir = File(context.filesDir, "restored_media").apply { mkdirs() }
        val mediaDirCanonical = mediaDir.canonicalPath
        var extractedJson: String? = null
        val maxEntryBytes = 25L * 1024L * 1024L // 25 MB safety cap per archive entry

        zipFile.inputStream().use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !name.contains("..")) {
                        if (name == DATA_ENTRY_NAME || (extractedJson == null && name.endsWith(".json", ignoreCase = true))) {
                            extractedJson = readLimitedBytes(zis, maxEntryBytes).toString(Charsets.UTF_8)
                        } else if (name.startsWith(MEDIA_PREFIX)) {
                            val safeName = File(name).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            val outFile = File(mediaDir, safeName)
                            if (outFile.canonicalPath.startsWith(mediaDirCanonical)) {
                                FileOutputStream(outFile).use { fos ->
                                    copyLimited(zis, fos, maxEntryBytes)
                                }
                                restoredMediaMap[name] = outFile.absolutePath
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        val rawJson = extractedJson ?: error("ZIP file does not contain backup_data.json")
        val summary = SupabaseAutoSyncCoordinator.runWithoutAutoSync {
            restoreFromJsonString(context, db, rawJson, restoredMediaMap)
        }
        rescheduleReminders(context, repository)
        summary
    }

    /** Restores directly from a raw `backup_data.json` string snapshot (JSON fallback from Supabase). */
    suspend fun restoreFromJsonSnapshot(
        context: Context,
        db: AppDatabase,
        repository: MaintenanceRepository,
        rawJson: String,
    ): FullRestoreSummary = withContext(Dispatchers.IO) {
        val summary = SupabaseAutoSyncCoordinator.runWithoutAutoSync {
            restoreFromJsonString(context, db, rawJson, emptyMap())
        }
        rescheduleReminders(context, repository)
        summary
    }

    /** Extracts the UTF-8 `backup_data.json` payload from an already-generated backup ZIP. */
    suspend fun extractBackupJsonFromZip(zipFile: File): String? = withContext(Dispatchers.IO) {
        val maxJsonBytes = 10L * 1024L * 1024L
        zipFile.inputStream().use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !name.contains("..") && name == DATA_ENTRY_NAME) {
                        return@withContext readLimitedBytes(zis, maxJsonBytes).toString(Charsets.UTF_8)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        null
    }

    /** Returns a compact Arabic summary of current record counts for cloud snapshot metadata. */
    suspend fun buildQuickSummaryText(db: AppDatabase): String = withContext(Dispatchers.IO) {
        val reports = db.reportDao().getAll().size
        val equipment = db.equipmentDao().getAll().size
        val employees = db.employeeDao().getAll().size
        val contacts = db.contactMemberDao().getAll().size
        buildString {
            append("$reports تقرير • $equipment معدة • $employees موظف")
            if (contacts > 0) append(" • $contacts جهة اتصال")
        }
    }

    private suspend fun rescheduleReminders(
        context: Context,
        repository: MaintenanceRepository,
    ) {
        val pendingTasks = runCatching { repository.getPendingTasksWithReminders() }.getOrDefault(emptyList())
        MaintenanceAlarmScheduler.rescheduleAll(context.applicationContext, pendingTasks)
        val lubes = runCatching { repository.getLubricationRecords() }.getOrDefault(emptyList())
        MaintenanceAlarmScheduler.rescheduleAllLubrication(context.applicationContext, lubes)
    }

    private fun readLimitedBytes(input: InputStream, maxBytes: Long): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) error("Backup entry exceeds safety size limit")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun copyLimited(input: InputStream, output: OutputStream, maxBytes: Long) {
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) error("Backup media file exceeds safety size limit")
            output.write(buffer, 0, read)
        }
    }

    private suspend fun restoreFromJsonString(
        context: Context,
        db: AppDatabase,
        rawJson: String,
        restoredMediaMap: Map<String, String>,
    ): FullRestoreSummary {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val backupVersion = root["version"]?.jsonPrimitive?.intOrNull ?: 1

        fun JsonObject.str(vararg keys: String): String {
            for (k in keys) {
                val el = this[k] ?: continue
                val v = runCatching { el.jsonPrimitive.content }.getOrNull() ?: continue
                if (v != "null") return v
            }
            return ""
        }

        fun rewriteRestoredPaths(rawListJson: String): String {
            if (rawListJson.isBlank() || rawListJson == "[]") return "[]"
            val arr = runCatching { json.parseToJsonElement(rawListJson).jsonArray }.getOrNull() ?: return rawListJson
            val mapped = arr.map { el ->
                val raw = el.jsonPrimitive.content
                JsonPrimitive(restoredMediaMap[raw] ?: raw)
            }
            return JsonArray(mapped).toString()
        }

        var eqCount = 0
        var empCount = 0
        var repCount = 0
        var attCount = 0
        var lubeCount = 0
        var vibCount = 0
        var insCount = 0
        var schCount = 0
        var thmCount = 0
        var mmCount = 0
        var contactCount = 0
        var pinCount = 0

        db.withTransaction {
            (root["equipment"] as? JsonArray)?.forEach { el ->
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

            (root["employees"] as? JsonArray)?.forEach { el ->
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
                            attachments = rewriteRestoredPaths(o.str("attachments").ifBlank { "[]" }),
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
                attCount++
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
                        totalQuantityGrams = o["total_quantity_grams"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        doseQuantityGrams = o["dose_quantity_grams"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        totalDoses = o["total_doses"]?.jsonPrimitive?.intOrNull ?: 1,
                        completedDoses = o["completed_doses"]?.jsonPrimitive?.intOrNull ?: 0,
                        doseIntervalHours = o["dose_interval_hours"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        firstDoseAt = o.str("first_dose_at"),
                        secondDoseAt = o.str("second_dose_at"),
                        nextDoseAt = o.str("next_dose_at"),
                        doseHistory = o.str("dose_history").ifBlank { "[]" },
                    ),
                )
                lubeCount++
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
                val existing = db.vibrationDao().getAllUnbounded()
                existing.forEach { db.vibrationDao().deleteById(it.id) }
                vibArray.forEach { el ->
                    val o = el.jsonObject
                    db.vibrationDao().insert(
                        VibrationRecordEntity(
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            recordedDate = o.str("recorded_date"),
                            recordedAt = o.str("recorded_at"),
                            machineGroup = o.str("machine_group").ifBlank { "GROUP_2" },
                            foundation = o.str("foundation").ifBlank { "RIGID" },
                            velocityMms = o["velocity_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityNdeMms = o["velocity_nde_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityDeVMms = o["velocity_de_v_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityDeHMms = o["velocity_de_h_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityDeAMms = o["velocity_de_a_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityNdeVMms = o["velocity_nde_v_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityNdeHMms = o["velocity_nde_h_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            velocityNdeAMms = o["velocity_nde_a_mms"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationG = o["acceleration_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationNdeG = o["acceleration_nde_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationDeVG = o["acceleration_de_v_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationDeHG = o["acceleration_de_h_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationDeAG = o["acceleration_de_a_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationNdeVG = o["acceleration_nde_v_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationNdeHG = o["acceleration_nde_h_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            accelerationNdeAG = o["acceleration_nde_a_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                            displacementUm = o["displacement_um"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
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
                val existing = db.insulationTestDao().getAllUnbounded()
                existing.forEach { db.insulationTestDao().deleteById(it.id) }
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
                val existing = db.scheduledTaskDao().getAll()
                existing.forEach { db.scheduledTaskDao().deleteById(it.id) }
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

            val thmArray = root["thermal_inspections"] as? JsonArray
            if (thmArray != null && thmArray.isNotEmpty()) {
                val existing = db.thermalInspectionDao().getAllUnbounded()
                existing.forEach { db.thermalInspectionDao().deleteById(it.id) }
                thmArray.forEach { el ->
                    val o = el.jsonObject
                    db.thermalInspectionDao().upsert(
                        ThermalInspectionEntity(
                            inspectionDate = o.str("inspection_date"),
                            equipmentTag = o.str("equipment_tag"),
                            equipmentName = o.str("equipment_name"),
                            location = o.str("location"),
                            powerRating = o.str("power_rating"),
                            targetType = o.str("target_type").ifBlank { "MOTOR" },
                            maxTempC = o.str("max_temp_c"),
                            ambientTempC = o.str("ambient_temp_c"),
                            status = o.str("status").ifBlank { "NORMAL" },
                            engineerName = o.str("engineer_name"),
                            photoPaths = rewriteRestoredPaths(o.str("photo_paths").ifBlank { "[]" }),
                            notes = o.str("notes"),
                            createdAt = o.str("created_at").ifBlank { nowIso() },
                            updatedAt = o.str("updated_at").ifBlank { nowIso() },
                        ),
                    )
                    thmCount++
                }
            }

            (root["motor_map"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                db.motorMapDao().upsert(
                    MotorMapEntity(
                        serialNumber = o.str("serial_number"),
                        kw = o.str("kw"),
                        voltage = o.str("voltage"),
                        amps = o.str("amps"),
                        rpm = o.str("rpm"),
                        frame = o.str("frame"),
                        make = o.str("make"),
                        bearingDe = o.str("bearing_de"),
                        bearingNde = o.str("bearing_nde"),
                        linkedTags = o.str("linked_tags").ifBlank { "[]" },
                        notes = o.str("notes"),
                        createdAt = o.str("created_at").ifBlank { nowIso() },
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    ),
                )
                mmCount++
            }

            val contactArray = root["contact_members"] as? JsonArray
            if (contactArray != null && contactArray.isNotEmpty()) {
                db.contactMemberDao().deleteAll()
                val oldToNewId = mutableMapOf<Long, Long>()
                val pendingParents = mutableListOf<Pair<ContactMemberEntity, Long>>()
                contactArray.forEach { el ->
                    val o = el.jsonObject
                    val oldId = o["id"]?.jsonPrimitive?.longOrNull ?: -1L
                    val oldParentId = o["parent_id"]?.jsonPrimitive?.longOrNull
                    val rawPhoto = o.str("photo_path")
                    val resolvedPhoto = restoredMediaMap[rawPhoto] ?: rawPhoto
                    val entity = ContactMemberEntity(
                        name = o.str("name"),
                        phone = o.str("phone"),
                        role = o.str("role").ifBlank { "TECHNICIAN" },
                        parentId = null,
                        department = o.str("department"),
                        photoPath = resolvedPhoto,
                        notes = o.str("notes"),
                        createdAt = o.str("created_at").ifBlank { nowIso() },
                        updatedAt = o.str("updated_at").ifBlank { nowIso() },
                    )
                    val newId = db.contactMemberDao().upsert(entity)
                    if (oldId > 0L) oldToNewId[oldId] = newId
                    if (oldParentId != null && oldParentId > 0L) {
                        pendingParents.add(entity.copy(id = newId) to oldParentId)
                    }
                    contactCount++
                }
                pendingParents.forEach { (saved, oldParent) ->
                    val mappedParent = oldToNewId[oldParent]
                    if (mappedParent != null && mappedParent != saved.id) {
                        db.contactMemberDao().upsert(saved.copy(parentId = mappedParent))
                    }
                }
            }
        }

        // Restore custom Flow .M0 pins
        (root["flow_custom_pins"] as? JsonObject)?.let { pinsObj ->
            val prefs = context.getSharedPreferences(FLOW_PINS_PREFS, Context.MODE_PRIVATE)
            prefs.edit {
                pinsObj.forEach { (k, v) ->
                    val raw = runCatching { v.jsonPrimitive.content }.getOrNull()
                    if (!raw.isNullOrBlank()) {
                        putString(k, raw)
                        pinCount++
                    }
                }
            }
        }

        return FullRestoreSummary(
            equipment = eqCount,
            employees = empCount,
            reports = repCount,
            attendance = attCount,
            lubrication = lubeCount,
            vibrations = vibCount,
            insulations = insCount,
            schedules = schCount,
            thermals = thmCount,
            motorMaps = mmCount,
            contacts = contactCount,
            mediaFiles = restoredMediaMap.size,
            flowPins = pinCount,
            backupVersion = backupVersion,
        )
    }

    private fun resolveReadableFile(rawPath: String): File? {
        if (rawPath.startsWith("content://")) return null
        val cleaned = rawPath.removePrefix("file://")
        val f = File(cleaned)
        return if (f.exists() && f.isFile && f.canRead()) f else null
    }

    private fun readStreamUtf8(stream: InputStream): String =
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}
