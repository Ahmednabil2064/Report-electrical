# REPORT — Electrical Maintenance Reporting System (Android)

Native Android (Kotlin + Jetpack Compose + Material 3 + Room) rewrite of the imported **REPORT v1.2** Flutter application for electrical maintenance teams in cement plants (National Cement Company — NCC).

## Key Features
- **Daily Maintenance Log:** Create, edit, and delete multiple reports per date with automatic equipment tag lookup (588+ bundled motors/equipment), motor serial number, 10 bilingual work categories (English & Arabic), auto RTL/LTR work details, up to 10 spare parts, file/image attachments copied to private storage, up to 6 technician signatures with internal performance & compliance sliders (Safety, Supervisor Instructions, Housekeeping), and single-PDF export.
- **Equipment History:** Search by Tag No. or browse equipment with expandable motor specifications, recent reported tags, work-type filtering, summary KPIs, and PDF/WhatsApp export.
- **Employee Evaluation & KPIs:** Look up staff by Code No., SAP No., or name; filter by period preset (All Time, This Month, Last 30 Days, Custom Range); view 8 KPI metrics (attendance rate, average job score, PM/cleaning share, inspection share, safety/instructions/housekeeping averages, jobs participated); manage attendance & shift changes; tap-to-filter work-type breakdown; record 5-star supervisor ratings & bilingual notes; export evaluation PDF.
- **Attendance Register (25th–25th Cycle):** Arabic/English status register (`Present`, `Absent`, `Sick Leave`, `Shift Change`, `Rest`, `Present on Rest Day`) with monthly cycle PDF export.
- **Lubrication Register:** Track up to 150 motors with DE/NDE bearings, interval hours, last lubrication timestamp, overdue and 8-hour warning alerts, and one-tap completion confirmation.
- **Master Data & Backup:** Manage Employees, Equipment Tags, and Work Categories (soft deactivation); import `.xlsx`/`.csv` spreadsheets; export/restore full JSON backups.
- **PDF & Sharing:** Built-in native Android `PdfDocument` generator using bundled Cairo fonts and the NCC/REPORT logo, supporting bilingual text, image attachments, and direct sharing via WhatsApp, generic share sheet, or PDF viewer.

## Architecture
- **UI:** Jetpack Compose + Material 3, adaptive `NavigationBar` / `NavigationRail` (`BoxWithConstraints`), edge-to-edge layout, Cairo typography.
- **Data:** Offline-first Room SQLite database (`cement_maint_v1.db`) pre-seeded from `app/src/main/assets/data/equipment.json` and `employees.json`.
- **Import/Export:** Pure Kotlin `.xlsx`/`.csv` parser (`XmlPullParser` + `ZipInputStream`), `kotlinx.serialization` JSON backup/restore, `FileProvider` sharing.

## Developer Credit
Developed by **Eng.AhmedNabil**.

## Known Limitations
- Custom work categories managed in Master Data are stored persistently, while the report-entry work-type dropdown uses the 10 built-in categories matching the original data model.
- Future KPIs referenced in the Evaluation dashboard (LOTO compliance, near-miss reporting, first-time fix rate, PM schedule compliance, rework rate, emergency-work ratio, MTTR, RCA closure) are not yet captured in source forms.