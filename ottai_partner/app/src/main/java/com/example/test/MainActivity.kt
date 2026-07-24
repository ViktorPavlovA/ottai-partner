package com.example.test

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.test.ui.theme.TestTheme
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Инициализируем Garmin Connect IQ SDK
        GarminConnectManager.initialize(this)

        enableEdgeToEdge()
        setContent {
            TestTheme {
                GlucoseScreen(
                    onOpenNotificationSettings = {
                        startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlucoseScreen(onOpenNotificationSettings: () -> Unit) {
    val glucose by GlucoseRepository.currentGlucose.collectAsStateWithLifecycle()
    val lastUpdate by GlucoseRepository.lastUpdate.collectAsStateWithLifecycle()
    val lastPackage by GlucoseRepository.lastPackage.collectAsStateWithLifecycle()
    val lastRawText by GlucoseRepository.lastRawText.collectAsStateWithLifecycle()
    val isLogging by GlucoseRepository.isLogging.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ottai Debug") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Большое значение сахара
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ТЕКУЩИЙ САХАР", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = glucose,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (lastUpdate != null) {
                val time = remember(lastUpdate) {
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastUpdate!!))
                }
                Text("Обновлено: $time", style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // === КНОПКА ЗАПИСИ ЛОГОВ ===
            Button(
                onClick = { GlucoseRepository.toggleLogging() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLogging) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    if (isLogging) "⏹ Остановить запись логов" else "⏺ Начать запись логов",
                    fontWeight = FontWeight.Bold
                )
            }

            if (isLogging) {
                Text(
                    "Запись включена → log.txt",
                    color = Color(0xFFD32F2F),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // === БЛОК ОТЛАДКИ ===
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "ОТЛАДКА (последнее уведомление)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Пакет:", style = MaterialTheme.typography.labelMedium)
                    Text(
                        lastPackage.ifEmpty { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (lastPackage == "com.ottai.seas") Color(0xFF4CAF50) else Color.Red
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Текст уведомления:", style = MaterialTheme.typography.labelMedium)
                    Text(
                        lastRawText.ifEmpty { "Уведомлений пока не было" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onOpenNotificationSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Открыть настройки доступа к уведомлениям")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GlucoseScreenPreview() {
    TestTheme {
        GlucoseScreen(onOpenNotificationSettings = {})
    }
}