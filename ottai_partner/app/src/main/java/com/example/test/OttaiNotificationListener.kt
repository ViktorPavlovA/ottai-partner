package com.example.test

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.widget.RemoteViews
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.regex.Pattern

object GlucoseRepository {
    private val _currentGlucose = MutableStateFlow("--")
    val currentGlucose: StateFlow<String> = _currentGlucose.asStateFlow()

    private val _lastUpdate = MutableStateFlow<Long?>(null)
    val lastUpdate: StateFlow<Long?> = _lastUpdate.asStateFlow()

    private val _lastPackage = MutableStateFlow("")
    val lastPackage: StateFlow<String> = _lastPackage.asStateFlow()

    private val _lastRawText = MutableStateFlow("")
    val lastRawText: StateFlow<String> = _lastRawText.asStateFlow()

    private val _remoteViewText = MutableStateFlow("")
    val remoteViewText: StateFlow<String> = _remoteViewText.asStateFlow()

    private val _allExtras = MutableStateFlow("")
    val allExtras: StateFlow<String> = _allExtras.asStateFlow()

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
        }
    }
}

class OttaiNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "OttaiDebug"
        private val GLUCOSE_PATTERN = Pattern.compile("(\\d+[.,]?\\d*)\\s*(mmol|mg)?", Pattern.CASE_INSENSITIVE)
    }

    private val ottaiPackage = "com.ottai.seas"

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

        // Пытаемся вытащить из RemoteViews (улучшенная версия)
        val remoteViewText = extractTextFromRemoteViewsSafe(notification)
        if (!remoteViewText.isNullOrBlank()) {
            combinedText = remoteViewText
        }

        Log.d(TAG, "=== NOTIFICATION from Ottai ===")
        Log.d(TAG, "Combined Text: $combinedText")


        val glucoseValue = findGlucoseValue(combinedText)

        Log.d(TAG, "glucoseValue: $glucoseValue")

        GlucoseRepository.update(
            packageName = sbn.packageName,
            glucose = glucoseValue,
            rawText = combinedText,
            remoteViewText = remoteViewText ?: "",
            allExtras = extrasBuilder.toString()
        )
    }

    /**
     * Более безопасная версия извлечения текста из RemoteViews
     */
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
                    } catch (e: Exception) {
                        // Игнорируем ошибки на отдельных действиях
                    }
                }

                val result = sb.toString().trim()
                if (result.isNotEmpty()) {
                    return result
                }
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
            @Suppress("UNCHECKED_CAST")
            mActionsField.get(remoteViews) as? ArrayList<Any>
        } catch (e: Exception) {
            null
        }
    }

    private fun extractTextFromAction(action: Any): String? {
        val actionClass = action.javaClass

        // Пробуем разные способы получить текст
        return try {
            // Способ 1: Поле value (самый частый)
            val valueField = actionClass.getDeclaredField("value")
            valueField.isAccessible = true
            val value = valueField.get(action)
            if (value is CharSequence) return value.toString()

            // Способ 2: Поле methodName + value (старая версия)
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
        } catch (e: Exception) {
            null
        }
    }

    private fun findGlucoseValue(text: String): String? {
        // 1. Сначала пытаемся найти число с единицей измерения
        val withUnitRegex = Regex(
            """(\d+[.,]?\d*)\s*(mmol/L|mmol/l|mg/dL|mg/dl|mmol|mg)""",
            RegexOption.IGNORE_CASE
        )

        val matchWithUnit = withUnitRegex.find(text)
        if (matchWithUnit != null) {
            return matchWithUnit.groupValues[1].replace(',', '.')
        }

        // 2. Если единицы нет — берём последнее число в строке (часто это и есть сахар)
        val numberRegex = Regex("""(\d+[.,]?\d*)""")
        val allMatches = numberRegex.findAll(text).toList()

        return if (allMatches.isNotEmpty()) {
            allMatches.last().groupValues[1].replace(',', '.')
        } else {
            null
        }
    }
}