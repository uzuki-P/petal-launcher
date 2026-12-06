package dev.uzukip.launcher.platform

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.uzukip.launcher.diagnostics.CrashLogStore
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationPreview(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

object NotificationBadgeStore {
    private val enabled = AtomicBoolean(true)

    private val _countsByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())
    val countsByPackage: StateFlow<Map<String, Int>> = _countsByPackage.asStateFlow()

    private val _previewsByPackage = MutableStateFlow<Map<String, List<NotificationPreview>>>(emptyMap())
    val previewsByPackage: StateFlow<Map<String, List<NotificationPreview>>> = _previewsByPackage.asStateFlow()

    fun isEnabled(): Boolean = enabled.get()

    fun setEnabled(isEnabled: Boolean) {
        val changed = enabled.getAndSet(isEnabled) != isEnabled
        if (!isEnabled && changed) {
            clear()
        }
    }

    fun isListenerEnabled(context: Context): Boolean {
        val enabledListeners = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        return enabledListeners.contains(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure { err ->
            CrashLogStore.log("Notifications", "Failed to open notification access settings", err)
        }
    }

    internal fun publish(
        counts: Map<String, Int>,
        previews: Map<String, List<NotificationPreview>>
    ) {
        if (!enabled.get()) {
            clear()
            return
        }
        _countsByPackage.value = counts
        _previewsByPackage.value = previews
    }

    fun clear() {
        if (_countsByPackage.value.isNotEmpty()) _countsByPackage.value = emptyMap()
        if (_previewsByPackage.value.isNotEmpty()) _previewsByPackage.value = emptyMap()
    }
}

class LauncherNotificationService : NotificationListenerService() {

    private data class TrackedNotification(
        val key: String,
        val packageName: String,
        val title: String,
        val text: String,
        val postTime: Long
    )

    private val worker = Executors.newSingleThreadExecutor()
    private val trackedByKey = LinkedHashMap<String, TrackedNotification>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        worker.execute {
            if (!NotificationBadgeStore.isEnabled()) {
                trackedByKey.clear()
                NotificationBadgeStore.clear()
                return@execute
            }
            val active = runCatching { activeNotifications }.getOrNull().orEmpty()
            val rankingMap = runCatching { currentRanking }.getOrNull()
            trackedByKey.clear()
            for (sbn in active) {
                parseTrackable(sbn, rankingMap)?.let { entry ->
                    trackedByKey[entry.key] = entry
                }
            }
            publishSnapshot()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        worker.execute {
            trackedByKey.clear()
            NotificationBadgeStore.clear()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || !NotificationBadgeStore.isEnabled()) return
        val rankingMap = runCatching { currentRanking }.getOrNull()
        val parsed = parseTrackable(sbn, rankingMap)
        val key = sbn.key
        worker.execute {
            if (!NotificationBadgeStore.isEnabled()) {
                trackedByKey.clear()
                NotificationBadgeStore.clear()
                return@execute
            }
            if (parsed != null) {
                trackedByKey[key] = parsed
            } else {
                trackedByKey.remove(key)
            }
            publishSnapshot()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val key = sbn.key
        worker.execute {
            if (trackedByKey.remove(key) != null) {
                publishSnapshot()
            }
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun parseTrackable(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?
    ): TrackedNotification? {
        val notification = sbn.notification ?: return null
        val flags = notification.flags
        val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isOngoing || isGroupSummary) return null

        if (rankingMap != null) {
            val ranking = Ranking()
            if (rankingMap.getRanking(sbn.key, ranking) && !ranking.canShowBadge()) {
                return null
            }
        }

        val pkg = sbn.packageName ?: return null
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()

        return TrackedNotification(
            key = sbn.key,
            packageName = pkg,
            title = title,
            text = text,
            postTime = sbn.postTime
        )
    }

    private fun publishSnapshot() {
        val counts = LinkedHashMap<String, Int>()
        val groupedPreviews = LinkedHashMap<String, MutableList<NotificationPreview>>()

        for (item in trackedByKey.values) {
            counts[item.packageName] = (counts[item.packageName] ?: 0) + 1
            if (item.title.isNotEmpty() || item.text.isNotEmpty()) {
                groupedPreviews.getOrPut(item.packageName) { mutableListOf() }.add(
                    NotificationPreview(
                        key = item.key,
                        packageName = item.packageName,
                        title = item.title,
                        text = item.text,
                        postTime = item.postTime
                    )
                )
            }
        }

        val previews = groupedPreviews.mapValues { (_, list) ->
            list.sortedByDescending { it.postTime }.take(3)
        }
        NotificationBadgeStore.publish(counts, previews)
    }
}
