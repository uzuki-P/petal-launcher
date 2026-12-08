package dev.uzukip.launcher.diagnostics

import android.content.Context
import android.os.Build
import dev.uzukip.launcher.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class CrashReport(
    val fileName: String,
    val timestampMs: Long,
    val title: String,
    val content: String
)

object CrashLogStore {
    private const val LOGS_DIR = "logs"
    private const val CRASHES_DIR = "crashes"
    private const val EVENTS_FILE = "events.log"
    private const val PREFS_NAME = "petal_diagnostics_prefs"
    private const val KEY_LOGGING_ENABLED = "logging_enabled"
    internal const val MAX_CRASH_FILES = 20
    internal const val MAX_EVENT_LINES = 250

    private val lock = Any()
    private val formatLock = Any()

    // Guards the in-memory queue of routine log lines that have not reached disk yet.
    private val pendingLock = Any()
    private val pendingLines = ArrayList<String>()
    private var drainScheduled = false

    // Approximate line count of events.log, lazily read on the writer thread.
    private var eventLineCount = -1

    // Routine logging is written on a single background thread so callers on the main
    // thread never block on disk I/O. Fatal crash capture stays synchronous.
    private val ioExecutor: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "petal-crashlog-io").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }
        }
    }
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val fileTimeFormat = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var isEnabled: Boolean = true
        private set

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        isEnabled = runCatching {
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOGGING_ENABLED, true)
        }.getOrDefault(true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        isEnabled = enabled
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LOGGING_ENABLED, enabled)
                .apply()
        }
    }

    private fun logsRoot(context: Context): File =
        File(context.filesDir, LOGS_DIR).apply { mkdirs() }

    private fun crashesDir(context: Context): File =
        File(logsRoot(context), CRASHES_DIR).apply { mkdirs() }

    private fun eventsFile(context: Context): File =
        File(logsRoot(context), EVENTS_FILE)

    fun log(tag: String, message: String, throwable: Throwable? = null) {
        if (!isEnabled) return
        val ctx = appContext ?: return
        val timestamp = synchronized(formatLock) { timeFormat.format(Date()) }
        val line = buildString {
            append(timestamp)
            append(" [")
            append(tag)
            append("] ")
            append(message)
            if (throwable != null) {
                append(" | ")
                append(throwable.javaClass.simpleName)
                append(": ")
                append(throwable.message ?: "(no message)")
            }
        }
        val shouldSchedule = synchronized(pendingLock) {
            pendingLines.add(line)
            if (drainScheduled) {
                false
            } else {
                drainScheduled = true
                true
            }
        }
        if (shouldSchedule) {
            val scheduled = runCatching { ioExecutor.execute { drainPending(ctx) } }.isSuccess
            if (!scheduled) {
                synchronized(pendingLock) { drainScheduled = false }
            }
        }
    }

    private fun drainPending(ctx: Context) {
        synchronized(lock) {
            val lines = synchronized(pendingLock) {
                drainScheduled = false
                if (pendingLines.isEmpty()) return
                val copy = ArrayList(pendingLines)
                pendingLines.clear()
                copy
            }
            runCatching {
                val file = eventsFile(ctx)
                if (eventLineCount < 0) {
                    eventLineCount = if (file.exists()) file.readLines().size else 0
                }
                file.appendText(lines.joinToString(separator = "\n", postfix = "\n"))
                eventLineCount += lines.size
                // Trim in batches so the file is not rewritten on every append.
                if (eventLineCount > MAX_EVENT_LINES * 2) {
                    val trimmed = file.readLines().takeLast(MAX_EVENT_LINES)
                    file.writeText(trimmed.joinToString(separator = "\n", postfix = "\n"))
                    eventLineCount = trimmed.size
                }
            }
        }
    }

    private fun pendingSnapshot(): List<String> =
        synchronized(pendingLock) { ArrayList(pendingLines) }

    fun recordCrash(context: Context, thread: Thread, throwable: Throwable): CrashReport? {
        if (!isEnabled) return null
        val now = System.currentTimeMillis()
        val formattedTime = synchronized(formatLock) { timeFormat.format(Date(now)) }
        val fileStamp = synchronized(formatLock) { fileTimeFormat.format(Date(now)) }
        val fileName = "crash_$fileStamp.txt"
        val title = "${throwable.javaClass.simpleName}: ${throwable.message ?: "No message"}"
        val stackTrace = StringWriter().also { sw ->
            throwable.printStackTrace(PrintWriter(sw))
        }.toString()
        val recentEvents = readRecentEvents(context, maxLines = 60)

        val reportText = buildString {
            appendLine("=== Petal Launcher Crash Report ===")
            appendLine("Time: $formattedTime")
            appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Build: ${if (BuildConfig.DEBUG) "debug" else "release"}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine()
            appendLine("--- Exception ---")
            appendLine(stackTrace.trimEnd())
            if (recentEvents.isNotEmpty()) {
                appendLine()
                appendLine("--- Recent Logs ---")
                recentEvents.forEach { appendLine(it) }
            }
        }

        synchronized(lock) {
            runCatching {
                val dir = crashesDir(context)
                File(dir, fileName).writeText(reportText)
                val all = dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") }
                    ?.sortedByDescending { it.lastModified() }
                    .orEmpty()
                all.drop(MAX_CRASH_FILES).forEach { runCatching { it.delete() } }
            }
        }

        return CrashReport(
            fileName = fileName,
            timestampMs = now,
            title = title,
            content = reportText
        )
    }

    fun listCrashReports(context: Context): List<CrashReport> {
        return synchronized(lock) {
            runCatching {
                val dir = crashesDir(context)
                dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.mapNotNull { file ->
                        runCatching {
                            val text = file.readText()
                            val titleLine = text.lineSequence()
                                .dropWhile { !it.startsWith("--- Exception ---") }
                                .drop(1)
                                .firstOrNull { it.isNotBlank() }
                                ?: file.name
                            CrashReport(
                                fileName = file.name,
                                timestampMs = file.lastModified(),
                                title = titleLine.trim(),
                                content = text
                            )
                        }.getOrNull()
                    }
                    .orEmpty()
            }.getOrDefault(emptyList())
        }
    }

    fun readRecentEvents(context: Context, maxLines: Int = MAX_EVENT_LINES): List<String> {
        return synchronized(lock) {
            runCatching {
                val file = eventsFile(context)
                if (!file.exists()) emptyList() else file.readLines()
            }.getOrDefault(emptyList()) + pendingSnapshot()
        }.takeLast(maxLines)
    }

    fun buildDiagnosticBundle(context: Context): String {
        val now = synchronized(formatLock) { timeFormat.format(Date()) }
        val crashes = listCrashReports(context)
        val events = readRecentEvents(context, maxLines = 120)
        return buildString {
            appendLine("=== Petal Launcher Diagnostics ===")
            appendLine("Generated: $now")
            appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Build: ${if (BuildConfig.DEBUG) "debug" else "release"}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Saved crashes: ${crashes.size}")
            if (crashes.isNotEmpty()) {
                appendLine()
                appendLine("=== Latest Crash Report ===")
                appendLine(crashes.first().content.trimEnd())
            }
            if (events.isNotEmpty()) {
                appendLine()
                appendLine("=== Recent Runtime Logs (${events.size} lines) ===")
                events.forEach { appendLine(it) }
            }
        }
    }

    fun clearAll(context: Context) {
        synchronized(lock) {
            runCatching {
                synchronized(pendingLock) { pendingLines.clear() }
                crashesDir(context).listFiles()?.forEach { it.delete() }
                eventsFile(context).delete()
                eventLineCount = 0
            }
        }
    }
}
