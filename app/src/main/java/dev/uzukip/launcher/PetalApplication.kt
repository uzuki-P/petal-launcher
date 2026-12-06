package dev.uzukip.launcher

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.diagnostics.CrashReportActivity
import kotlin.system.exitProcess

class PetalApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashLogStore.init(this)
        val isCrashProcess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            getProcessName().endsWith(":crash")
        if (isCrashProcess) return

        CrashLogStore.log(
            "App",
            "Application.onCreate v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        )
        installCrashHandler()
    }

    private fun installCrashHandler() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val report = runCatching {
                CrashLogStore.recordCrash(applicationContext, thread, throwable)
            }.getOrNull()

            if (report != null) {
                runCatching {
                    val intent = Intent(applicationContext, CrashReportActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                                Intent.FLAG_ACTIVITY_NO_ANIMATION
                        )
                        putExtra(CrashReportActivity.EXTRA_REPORT_TEXT, report.content)
                        putExtra(CrashReportActivity.EXTRA_REPORT_TITLE, report.title)
                    }
                    applicationContext.startActivity(intent)
                }
            }

            // Exit cleanly so the crash report activity in :crash process stays visible.
            runCatching { Thread.sleep(250) }
            if (report == null && previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }
}
