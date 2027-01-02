package com.example.report.data.service

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.core.content.edit
import androidx.room.InvalidationTracker
import com.example.report.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

enum class AutoSyncPhase {
    NOT_CONFIGURED,
    DISABLED,
    IDLE,
    PENDING_DEBOUNCE,
    WAITING_NETWORK,
    SYNCING,
    SYNCED,
    ERROR,
}

data class AutoSyncStatus(
    val enabled: Boolean = true,
    val phase: AutoSyncPhase = AutoSyncPhase.IDLE,
    val lastSyncedAt: String = "",
    val lastError: String = "",
    val pendingSinceMs: Long = 0L,
    val lastChangedTable: String = "",
)

/**
 * Automatic background synchronization engine for Supabase.
 *
 * - Observes ALL 14 Room SQLite tables via [InvalidationTracker.Observer] AND custom Flow pins
 *   via [SharedPreferences.OnSharedPreferenceChangeListener].
 * - Debounces rapid edits/batch transactions (4 s) into a single compressed cloud sync.
 * - Tracks offline pending changes and automatically flushes when connectivity returns.
 * - Suppresses echo uploads during initial asset seeding and cloud/local restores.
 * - Uses zero Google services, zero broad storage permissions, and never logs secrets.
 */
object SupabaseAutoSyncCoordinator {
    private const val PREFS_NAME = "supabase_sync_prefs"
    private const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
    private const val KEY_PENDING_DIRTY = "auto_sync_pending_dirty"
    private const val FLOW_PINS_PREFS = "flow_custom_pins"

    private const val DEBOUNCE_MS = 4_000L
    private const val RETRY_BACKOFF_MS = 20_000L
    private const val RESTORE_GRACE_MS = 2_500L

    private val OBSERVED_TABLES = arrayOf(
        "equipment",
        "employees",
        "reports",
        "report_technicians",
        "attendance",
        "lubrication",
        "evaluations",
        "work_categories",
        "vibration_records",
        "insulation_tests",
        "maintenance_schedule",
        "thermal_inspections",
        "motor_map",
        "contact_members",
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private val suppressDepth = AtomicInteger(0)
    private val isUploading = AtomicBoolean(false)
    private val pendingResync = AtomicBoolean(false)

    @Volatile
    private var suppressUntilMs: Long = 0L

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var appDb: AppDatabase? = null

    @Volatile
    private var debounceJob: Job? = null

    @Volatile
    private var retryJob: Job? = null

    @Volatile
    private var flowPrefsRef: SharedPreferences? = null

    @Volatile
    private var networkCallbackRegistered = false

    private val _status = MutableStateFlow(AutoSyncStatus())
    val status: StateFlow<AutoSyncStatus> = _status.asStateFlow()

    private val flowPinsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        onDataMutated("flow_custom_pins")
    }

    private val tableObserver = object : InvalidationTracker.Observer(OBSERVED_TABLES) {
        override fun onInvalidated(tables: Set<String>) {
            val label = tables.firstOrNull().orEmpty()
            onDataMutated(label)
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val ctx = appContext ?: return
            if (isPendingDirty(ctx) && isEnabled(ctx) && SupabaseSyncManager.isConfigured()) {
                scheduleSync(delayMs = 1_500L, reasonTable = "reconnect")
            }
        }
    }

    fun start(context: Context, db: AppDatabase) {
        if (!started.compareAndSet(false, true)) return
        val ctx = context.applicationContext
        appContext = ctx
        appDb = db

        val enabled = isEnabled(ctx)
        val configured = SupabaseSyncManager.isConfigured()
        val lastMeta = SupabaseSyncManager.getLastSyncMeta(ctx)
        val initialPhase = when {
            !configured -> AutoSyncPhase.NOT_CONFIGURED
            !enabled -> AutoSyncPhase.DISABLED
            isPendingDirty(ctx) && !isOnline(ctx) -> AutoSyncPhase.WAITING_NETWORK
            else -> AutoSyncPhase.IDLE
        }
        _status.value = AutoSyncStatus(
            enabled = enabled,
            phase = initialPhase,
            lastSyncedAt = lastMeta.lastSyncAt,
        )

        db.invalidationTracker.addObserver(tableObserver)

        val fp = ctx.getSharedPreferences(FLOW_PINS_PREFS, Context.MODE_PRIVATE)
        flowPrefsRef = fp
        fp.registerOnSharedPreferenceChangeListener(flowPinsListener)

        registerNetworkCallback(ctx)

        // Flush any dirty changes saved while offline on the previous session
        if (configured && enabled && isPendingDirty(ctx)) {
            if (isOnline(ctx)) {
                scheduleSync(delayMs = 3_000L, reasonTable = "pending")
            } else {
                _status.value = _status.value.copy(phase = AutoSyncPhase.WAITING_NETWORK)
            }
        }
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SYNC_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        val ctx = context.applicationContext
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_AUTO_SYNC_ENABLED, enabled)
        }
        val configured = SupabaseSyncManager.isConfigured()
        when {
            !configured -> _status.value = _status.value.copy(
                enabled = enabled,
                phase = AutoSyncPhase.NOT_CONFIGURED,
            )
            !enabled -> {
                debounceJob?.cancel()
                retryJob?.cancel()
                _status.value = _status.value.copy(
                    enabled = false,
                    phase = AutoSyncPhase.DISABLED,
                )
            }
            else -> {
                _status.value = _status.value.copy(
                    enabled = true,
                    phase = if (isPendingDirty(ctx) && !isOnline(ctx)) {
                        AutoSyncPhase.WAITING_NETWORK
                    } else {
                        AutoSyncPhase.IDLE
                    },
                )
                if (isPendingDirty(ctx)) {
                    scheduleSync(delayMs = 1_500L, reasonTable = "enabled")
                }
            }
        }
    }

    /** Executes [block] (e.g. initial seed or restore) without triggering an echo upload. */
    suspend fun <T> runWithoutAutoSync(block: suspend () -> T): T {
        suppressDepth.incrementAndGet()
        return try {
            block()
        } finally {
            suppressUntilMs = System.currentTimeMillis() + RESTORE_GRACE_MS
            suppressDepth.decrementAndGet()
            debounceJob?.cancel()
            retryJob?.cancel()
            appContext?.let { setPendingDirty(it, false) }
        }
    }

    /** Marks the workspace as freshly synced after a manual push/pull succeeds. */
    fun markManuallySynced(context: Context, syncedAt: String) {
        debounceJob?.cancel()
        retryJob?.cancel()
        pendingResync.set(false)
        setPendingDirty(context, false)
        _status.value = _status.value.copy(
            phase = AutoSyncPhase.SYNCED,
            lastSyncedAt = syncedAt.ifBlank { nowStamp() },
            lastError = "",
            pendingSinceMs = 0L,
        )
    }

    /** Manually triggers an immediate background upload if configured & online. */
    fun triggerNow() {
        val ctx = appContext ?: return
        if (!SupabaseSyncManager.isConfigured()) {
            _status.value = _status.value.copy(phase = AutoSyncPhase.NOT_CONFIGURED)
            return
        }
        if (!isEnabled(ctx)) return
        scheduleSync(delayMs = 500L, reasonTable = "manual")
    }

    private fun onDataMutated(tableName: String) {
        val ctx = appContext ?: return
        if (suppressDepth.get() > 0 || System.currentTimeMillis() < suppressUntilMs) return
        if (!isEnabled(ctx)) {
            _status.value = _status.value.copy(enabled = false, phase = AutoSyncPhase.DISABLED)
            return
        }

        // Persist dirty flag so edits survive app restart while offline or unconfigured
        setPendingDirty(ctx, true)

        if (!SupabaseSyncManager.isConfigured()) {
            _status.value = _status.value.copy(
                phase = AutoSyncPhase.NOT_CONFIGURED,
                lastChangedTable = tableName,
            )
            return
        }

        if (isUploading.get()) {
            pendingResync.set(true)
            return
        }

        if (!isOnline(ctx)) {
            _status.value = _status.value.copy(
                phase = AutoSyncPhase.WAITING_NETWORK,
                pendingSinceMs = System.currentTimeMillis(),
                lastChangedTable = tableName,
            )
            return
        }

        scheduleSync(delayMs = DEBOUNCE_MS, reasonTable = tableName)
    }

    private fun scheduleSync(delayMs: Long, reasonTable: String) {
        val ctx = appContext ?: return
        debounceJob?.cancel()
        retryJob?.cancel()
        _status.value = _status.value.copy(
            phase = AutoSyncPhase.PENDING_DEBOUNCE,
            pendingSinceMs = System.currentTimeMillis(),
            lastChangedTable = reasonTable,
            lastError = "",
        )
        debounceJob = scope.launch {
            delay(delayMs)
            executeUpload(ctx)
        }
    }

    private suspend fun executeUpload(ctx: Context) {
        val db = appDb ?: return
        if (!isEnabled(ctx)) return
        if (!SupabaseSyncManager.isConfigured()) {
            _status.value = _status.value.copy(phase = AutoSyncPhase.NOT_CONFIGURED)
            return
        }
        if (!isOnline(ctx)) {
            _status.value = _status.value.copy(phase = AutoSyncPhase.WAITING_NETWORK)
            return
        }
        if (!isUploading.compareAndSet(false, true)) {
            pendingResync.set(true)
            return
        }

        try {
            pendingResync.set(false)
            _status.value = _status.value.copy(
                phase = AutoSyncPhase.SYNCING,
                lastError = "",
            )
            when (val result = SupabaseSyncManager.pushBackup(ctx, db)) {
                is SupabaseSyncResult.Success -> {
                    val syncedAt = result.updatedAt.ifBlank { nowStamp() }
                    if (!pendingResync.get()) {
                        setPendingDirty(ctx, false)
                    }
                    _status.value = _status.value.copy(
                        phase = AutoSyncPhase.SYNCED,
                        lastSyncedAt = syncedAt,
                        lastError = "",
                        pendingSinceMs = 0L,
                    )
                }
                is SupabaseSyncResult.Error -> {
                    setPendingDirty(ctx, true)
                    _status.value = _status.value.copy(
                        phase = AutoSyncPhase.ERROR,
                        lastError = result.messageAr,
                    )
                    // Single light retry after backoff if online and still enabled
                    if (isOnline(ctx) && isEnabled(ctx)) {
                        retryJob?.cancel()
                        retryJob = scope.launch {
                            delay(RETRY_BACKOFF_MS)
                            if (isPendingDirty(ctx) && isEnabled(ctx) && isOnline(ctx) && !isUploading.get()) {
                                executeUpload(ctx)
                            }
                        }
                    }
                }
            }
        } finally {
            isUploading.set(false)
            if (pendingResync.getAndSet(false) && isEnabled(ctx) && SupabaseSyncManager.isConfigured()) {
                scheduleSync(delayMs = DEBOUNCE_MS, reasonTable = "follow-up")
            }
        }
    }

    private fun isPendingDirty(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING_DIRTY, false)

    private fun setPendingDirty(context: Context, dirty: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_PENDING_DIRTY, dirty)
        }
    }

    private fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallback(context: Context) {
        if (networkCallbackRegistered) return
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun nowStamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
}
