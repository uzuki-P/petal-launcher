package dev.uzukip.launcher.diagnostics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.uzukip.launcher.MainActivity

/**
 * Standalone, zero-Compose crash viewer running in a separate :crash process so even
 * startup crashes can display, copy, and share the full stack trace.
 */
class CrashReportActivity : Activity() {
    companion object {
        const val EXTRA_REPORT_TEXT = "extra_report_text"
        const val EXTRA_REPORT_TITLE = "extra_report_title"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val reportText = intent?.getStringExtra(EXTRA_REPORT_TEXT)
            ?: CrashLogStore.listCrashReports(this).firstOrNull()?.content
            ?: "No crash report details available."
        val reportTitle = intent?.getStringExtra(EXTRA_REPORT_TITLE)
            ?: "Petal Launcher encountered an unexpected error"

        val dp = { value: Int ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics
            ).toInt()
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#10141E"))
            setPadding(dp(20), dp(48), dp(20), dp(24))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val header = TextView(this).apply {
            text = "Petal Launcher Crashed"
            setTextColor(Color.parseColor("#FFB4AB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(typeface, Typeface.BOLD)
        }
        root.addView(header)

        val summary = TextView(this).apply {
            text = reportTitle
            setTextColor(Color.parseColor("#E3E7F2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(8), 0, dp(14))
        }
        root.addView(summary)

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
            setPadding(0, 0, 0, dp(12))
        }

        val copyBtn = Button(this).apply {
            text = "Copy Report"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Petal Launcher Crash Report", reportText))
                Toast.makeText(this@CrashReportActivity, "Crash report copied", Toast.LENGTH_SHORT).show()
            }
        }
        val shareBtn = Button(this).apply {
            text = "Share"
            setOnClickListener {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Petal Launcher Crash Report")
                    putExtra(Intent.EXTRA_TEXT, reportText)
                }
                runCatching {
                    startActivity(Intent.createChooser(shareIntent, "Share Crash Report"))
                }
            }
        }
        val restartBtn = Button(this).apply {
            text = "Restart"
            setOnClickListener {
                val restart = Intent(this@CrashReportActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(restart)
                finish()
            }
        }

        actionsRow.addView(copyBtn)
        actionsRow.addView(shareBtn)
        actionsRow.addView(restartBtn)
        root.addView(actionsRow)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#181E2C"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val logView = TextView(this).apply {
            text = reportText
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scrollView.addView(logView)
        root.addView(scrollView)

        setContentView(root)
    }
}
