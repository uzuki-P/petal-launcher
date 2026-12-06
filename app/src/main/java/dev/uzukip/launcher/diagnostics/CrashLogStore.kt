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
    private const val MAX_CRASH_FILES = 20
    private const val MAX_EVENT_LINES = 250

    private val lock = Any()
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val fileTimeFormat = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun logsRoot(context: Context): File =
        File(context.filesDir, LOGS_DIR).apply { mkdirs() }

    private fun crashesDir(context: Context): File =
        File(logsRoot(context), CRASHES_DIR).apply { mkdirs() }

    private fun eventsFile(context: Context): File =
        File(logsRoot(context), EVENTS_FILE)

    fun log(tag: String, message: String, throwable: Throwable? = null) {
        val ctx = appContext ?: return
        val timestamp = synchronized(lock) { timeFormat.format(Date()) }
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
        synchronized(lock) {
            runCatching {
                val file = eventsFile(ctx)
                val existing = if (file.exists()) file.readLines() else emptyList()
                val trimmed = (existing + line).takeLast(MAX_EVENT_LINES)
                file.writeText(trimmed.joinToString("\n") + "\n")
            }
        }
    }

    fun recordCrash(context: Context, thread: Thread, throwable: Throwable): CrashReport {
        val now = System.currentTimeMillis()
        val formattedTime = synchronized(lock) { timeFormat.format(Date(now)) }
        val fileStamp = synchronized(lock) { fileTimeFormat.format(Date(now)) }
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
                if (!file.exists()) emptyList() else file.readLines().takeLast(maxLines)
            }.getOrDefault(emptyList())
        }
    }

    fun buildDiagnosticBundle(context: Context): String {
        val now = synchronized(lock) { timeFormat.format(Date()) }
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
                crashesDir(context).listFiles()?.forEach { it.delete() }
                eventsFile(context).delete()
            }
        }
    }
}
