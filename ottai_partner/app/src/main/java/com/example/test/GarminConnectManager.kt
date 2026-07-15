package com.example.test

import android.content.Context
import android.util.Log
import com.garmin.android.connectiq.*

object GarminConnectManager {

    private const val TAG = "GarminConnect"

    private const val APP_ID = "53af62d0-6b1e-4cf8-939c-e11e31b750c3"

    private var connectIQ: ConnectIQ? = null
    private var currentDevice: IQDevice? = null
    private var iqApp: IQApp? = null
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return

        connectIQ = ConnectIQ.getInstance(context, ConnectIQ.IQConnectType.WIRELESS)

        connectIQ?.initialize(context, true, object : ConnectIQ.ConnectIQListener {
            override fun onSdkReady() {
                Log.d(TAG, "ConnectIQ SDK готов")
                isInitialized = true
                refreshConnectedDevices()
            }

            override fun onInitializeError(status: ConnectIQ.IQSdkErrorStatus) {
                Log.e(TAG, "Ошибка инициализации ConnectIQ: $status")
            }

            override fun onSdkShutDown() {
                Log.d(TAG, "ConnectIQ SDK выключен")
                isInitialized = false
            }
        })
    }

    private fun refreshConnectedDevices() {
        val devices: List<IQDevice>? = connectIQ?.getConnectedDevices()

        if (!devices.isNullOrEmpty()) {
            currentDevice = devices[0]
            Log.d(TAG, "Подключено устройство: ${currentDevice?.friendlyName}")
            checkAppOnWatch()
        } else {
            Log.w(TAG, "Нет подключенных Garmin-устройств")
        }
    }

    private fun checkAppOnWatch() {
        currentDevice?.let { device ->

            iqApp = IQApp(APP_ID)

            connectIQ?.getApplicationInfo(APP_ID, device, object : ConnectIQ.IQApplicationInfoListener {
                override fun onApplicationInfoReceived(appInfo: IQApp) {
                    Log.d(TAG, "Приложение на часах установлено ✓")
                }

                override fun onApplicationNotInstalled(appId: String) {
                    Log.w(TAG, "Приложение не установлено на часах: $appId (нужен sideload)")
                }
            })
        }
    }

    fun sendGlucoseValue(glucose: String) {
        if (!isInitialized || currentDevice == null || iqApp == null) {
            Log.w(TAG, "Нельзя отправить — SDK не готов или нет устройства")
            return
        }

        val message = mapOf<String, Any>("glucose" to glucose)

        connectIQ?.sendMessage(currentDevice, iqApp, message, object : ConnectIQ.IQSendMessageListener {
            override fun onMessageStatus(device: IQDevice?, app: IQApp?, status: ConnectIQ.IQMessageStatus?) {
                Log.d(TAG, "Отправлено на часы: glucose=$glucose → статус=$status")
            }
        })
    }
}