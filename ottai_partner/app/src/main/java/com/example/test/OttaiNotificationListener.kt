package com.example.test

import android.app.Notification
import android.os.Environment
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.widget.RemoteViews
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object GlucoseRepository {
    private val _currentGlucose = kotlinx.coroutines.flow.MutableStateFlow("--")
    val currentGlucose: kotlinx.coroutines.flow.StateFlow<String> = _currentGlucose

    private val _lastUpdate = kotlinx.coroutines.flow.MutableStateFlow<Long?>(null)
    val lastUpdate: kotlinx.coroutines.flow.StateFlow<Long?> = _lastUpdate

    private val _lastPackage = kotlinx.coroutines.flow.MutableStateFlow("")
    val lastPackage: kotlinx.coroutines.flow.StateFlow<String> = _lastPackage

    private val _lastRawText = kotlinx.coroutines.flow.MutableStateFlow("")
    val lastRawText: kotlinx.coroutines.flow.StateFlow<String> = _lastRawText

    private val _remoteViewText = kotlinx.coroutines.flow.MutableStateFlow("")
    val remoteViewText: kotlinx.coroutines.flow.StateFlow<String> = _remoteViewText

    private val _allExtras = kotlinx.coroutines.flow.MutableStateFlow("")
    val allExtras: kotlinx.coroutines.flow.StateFlow<String> = _allExtras

    // === Управление записью логов ===
    private val _isLogging = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLogging: kotlinx.coroutines.flow.StateFlow<Boolean> = _isLogging

    fun toggleLogging() {
        _isLogging.value = !_isLogging.value
    }

    fun update(
        packageName: String,
        glucose: String?,
        rawText: String,
        remoteViewText: String,
        allExtras: String
    ) {
        _lastPackage.value = packageName
        _lastRawText.value = rawText
        _remoteViewText.value = remoteViewText
        _allExtras.value = allExtras

        if (glucose != null) {
            _currentGlucose.value = glucose
            _lastUpdate.value = System.currentTimeMillis()

            // Отправляем на Garmin часы
            GarminConnectManager.sendGlucoseValue(glucose)
        }
    }
}

class OttaiNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "OttaiDebug"
    }

    private val ottaiPackage = "com.ottai.seas"

    override fun onCreate() {
        super.onCreate()
        GarminConnectManager.initialize(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn?.packageName != ottaiPackage) return

        val notification = sbn.notification ?: return
        val extras = notification.extras

        val extrasBuilder = StringBuilder()
        for (key in extras.keySet()) {
            extrasBuilder.appendLine("$key = ${extras.get(key)}")
        }

        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""

        var combinedText = listOf(title, text, bigText)
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        val remoteViewText = extractTextFromRemoteViewsSafe(notification)
        if (!remoteViewText.isNullOrBlank()) {
            combinedText = remoteViewText
        }

        Log.d(TAG, "=== NOTIFICATION from Ottai ===")
        Log.d(TAG, "Combined Text: $combinedText")

        val glucoseValue = findGlucoseValue(combinedText)
        Log.d(TAG, "glucoseValue: $glucoseValue")

        // === ЗАПИСЬ В ЛОГ (если включена) ===
        if (GlucoseRepository.isLogging.value) {
            writeToLogFile(
                packageName = sbn.packageName,
                title = title,
                text = text,
                bigText = bigText,
                combinedText = combinedText,
                remoteViewText = remoteViewText ?: "",
                allExtras = extrasBuilder.toString(),
                glucose = glucoseValue
            )
        }

        GlucoseRepository.update(
            packageName = sbn.packageName,
            glucose = glucoseValue,
            rawText = combinedText,
            remoteViewText = remoteViewText ?: "",
            allExtras = extrasBuilder.toString()
        )
    }

    private fun writeToLogFile(
        packageName: String,
        title: String,
        text: String,
        bigText: String,
        combinedText: String,
        remoteViewText: String,
        allExtras: String,
        glucose: String?
    ) {
        try {
            // Сохраняем в публичную папку Download
            val downloadsDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )

            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }

            val logFile = File(downloadsDir, "ottai_log.txt")

            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                .format(Date())

            val entry = buildString {
                appendLine("==================================================")
                appendLine("TIME: $time")
                appendLine("PACKAGE: $packageName")
                appendLine("TITLE: $title")
                appendLine("TEXT: $text")
                appendLine("BIG_TEXT: $bigText")
                appendLine("COMBINED: $combinedText")
                appendLine("REMOTE_VIEWS: $remoteViewText")
                appendLine("PARSED_GLUCOSE: $glucose")
                appendLine("----- EXTRAS -----")
                appendLine(allExtras)
                appendLine()
            }

            FileOutputStream(logFile, true).use { fos ->
                fos.write(entry.toByteArray(Charsets.UTF_8))
            }

            Log.d(TAG, "Лог записан в: ${logFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка записи лога", e)
        }
    }

    private fun extractTextFromRemoteViewsSafe(notification: Notification): String? {
        val remoteViewsList = listOfNotNull(
            notification.contentView,
            notification.bigContentView
        )

        for (remoteViews in remoteViewsList) {
            try {
                val actions = getActions(remoteViews) ?: continue
                val sb = StringBuilder()

                for (action in actions) {
                    try {
                        val text = extractTextFromAction(action)
                        if (!text.isNullOrBlank()) {
                            sb.append(text).append(" ")
                        }
                    } catch (_: Exception) {}
                }

                val result = sb.toString().trim()
                if (result.isNotEmpty()) return result
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка при обработке RemoteViews", e)
            }
        }
        return null
    }

    private fun getActions(remoteViews: RemoteViews): List<Any>? {
        return try {
            val clazz = RemoteViews::class.java
            val mActionsField = clazz.getDeclaredField("mActions")
            mActionsField.isAccessible = true
            @Suppress("UNCHECKED_ACCESS")
            mActionsField.get(remoteViews) as? ArrayList<Any>
        } catch (_: Exception) {
            null
        }
    }

    private fun extractTextFromAction(action: Any): String? {
        val actionClass = action.javaClass
        return try {
            val valueField = actionClass.getDeclaredField("value")
            valueField.isAccessible = true
            val value = valueField.get(action)
            if (value is CharSequence) return value.toString()

            val methodField = actionClass.getDeclaredField("methodName")
            methodField.isAccessible = true
            val methodName = methodField.get(action) as? String
            if (methodName == "setText") {
                val valueField2 = actionClass.getDeclaredField("value")
                valueField2.isAccessible = true
                val value2 = valueField2.get(action)
                if (value2 is CharSequence) return value2.toString()
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Улучшенный парсер глюкозы.
     * Берёт только значения, стоящие перед mmol/L / ммоль/л
     * и имеющие реалистичную величину (≥ 1.5).
     * Это отсекает ложные срабатывания типа "0,17 ммоль/л в минуту".
     */
    private fun findGlucoseValue(text: String): String? {
        val unitRegex = Regex(
            """(\d+[.,]\d+|\d+)\s*(mmol/L|mmol/l|ммоль/л|ммоль/L)""",
            RegexOption.IGNORE_CASE
        )

        val matches = unitRegex.findAll(text).toList()
        if (matches.isEmpty()) return null

        // Идём с конца — последнее совпадение обычно актуальное значение
        for (match in matches.reversed()) {
            val valueStr = match.groupValues[1].replace(',', '.')
            val value = valueStr.toFloatOrNull() ?: continue

            // Отсекаем слишком маленькие значения (скорость изменения)
            if (value >= 1.5f) {
                return valueStr
            }
        }

        return null
    }
}