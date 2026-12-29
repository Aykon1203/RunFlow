package nl.runflow.app.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.runflow.app.data.UserPreferences
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.BandConnectionStatus
import nl.runflow.app.model.ScannedBandDevice
import java.util.UUID

/**
 * Beheert de Bluetooth Low Energy (BLE) hartslagverbinding met een Mi Smart Band 4/5/6/7
 * via de standaard BLE Heart Rate Service (0x180D / 0x2A37), ondersteund via
 * "Activiteitshartslag delen" in Zepp Life.
 */
class MiBandHeartRateManager(
    private val context: Context,
    private val userPreferences: UserPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow(BandConnectionState())
    val connectionState: StateFlow<BandConnectionState> = _connectionState.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<ScannedBandDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedBandDevice>> = _scannedDevices.asStateFlow()

    private val discoveredMap = linkedMapOf<String, ScannedBandDevice>()

    private var activeGatt: BluetoothGatt? = null
    private var scanTimeoutJob: Job? = null
    private var reconnectJob: Job? = null
    private var isScanning = false
    private var shouldAutoReconnect = false
    private var lastTargetAddress: String? = null
    private var lastTargetName: String? = null
    private var reconnectAttempt = 0

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = _connectionState.value.copy(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Zet Bluetooth aan op je telefoon"
            )
            return
        }

        stopScan()
        discoveredMap.clear()

        // Voeg eerst al gekoppelde Bluetooth-apparaten toe (Mi Band gekoppeld aan Zepp Life
        // adverteert vaak niet meer, maar staat wél tussen gekoppelde apparaten!)
        try {
            adapter.bondedDevices?.forEach { device ->
                val name = safeDeviceName(device)
                val address = device.address ?: return@forEach
                val likely = isLikelyMiBandName(name)
                discoveredMap[address] = ScannedBandDevice(
                    name = name,
                    address = address,
                    rssi = -50,
                    isBonded = true,
                    isLikelyMiBand = likely
                )
            }
            emitSortedDevices()
        } catch (_: SecurityException) {
            _connectionState.value = _connectionState.value.copy(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Bluetooth-toestemming vereist"
            )
            return
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _connectionState.value = _connectionState.value.copy(
                status = BandConnectionStatus.ERROR,
                statusMessage = "BLE-scanner niet beschikbaar"
            )
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            isScanning = true
            if (_connectionState.value.status != BandConnectionStatus.CONNECTED) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.SCANNING,
                    statusMessage = "Zoeken naar Mi Smart Band..."
                )
            }
            scanner.startScan(null, settings, scanCallback)

            scanTimeoutJob?.cancel()
            scanTimeoutJob = scope.launch {
                delay(15_000L)
                stopScan()
            }
        } catch (_: SecurityException) {
            isScanning = false
            _connectionState.value = _connectionState.value.copy(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Geen toestemming om te scannen naar Bluetooth-apparaten"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        if (isScanning) {
            isScanning = false
            try {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
            } catch (_: Exception) {
            }
            if (_connectionState.value.status == BandConnectionStatus.SCANNING) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.DISCONNECTED,
                    statusMessage = if (_scannedDevices.value.isEmpty()) {
                        "Geen apparaten gevonden"
                    } else {
                        "Kies je Mi Smart Band uit de lijst"
                    }
                )
            }
        }
    }

    fun connectToSavedBandIfAvailable() {
        val profile = userPreferences.current()
        val address = profile.savedBandAddress ?: return
        val name = profile.savedBandName ?: "Mi Smart Band"
        if (_connectionState.value.status == BandConnectionStatus.CONNECTED &&
            _connectionState.value.deviceAddress == address
        ) {
            return
        }
        connect(address, name)
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, displayName: String? = null) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = BandConnectionState(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Zet Bluetooth aan om te verbinden"
            )
            return
        }

        stopScan()
        reconnectJob?.cancel()
        shouldAutoReconnect = true
        lastTargetAddress = address
        lastTargetName = displayName ?: lastTargetName ?: "Mi Smart Band"
        reconnectAttempt = 0

        closeActiveGatt()

        try {
            val device = adapter.getRemoteDevice(address)
            val resolvedName = displayName ?: safeDeviceName(device)
            lastTargetName = resolvedName
            _connectionState.value = BandConnectionState(
                status = BandConnectionStatus.CONNECTING,
                deviceName = resolvedName,
                deviceAddress = address,
                statusMessage = "Verbinden met $resolvedName..."
            )
            activeGatt = device.connectGatt(
                context.applicationContext,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE
            )
        } catch (_: SecurityException) {
            _connectionState.value = BandConnectionState(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Bluetooth-verbindingsrechten ontbreken"
            )
        } catch (_: IllegalArgumentException) {
            _connectionState.value = BandConnectionState(
                status = BandConnectionStatus.ERROR,
                statusMessage = "Ongeldig Bluetooth-adres"
            )
        }
    }

    fun disconnect() {
        shouldAutoReconnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        closeActiveGatt()
        _connectionState.value = BandConnectionState(
            status = BandConnectionStatus.DISCONNECTED,
            statusMessage = "Verbinding verbroken"
        )
    }

    @SuppressLint("MissingPermission")
    private fun closeActiveGatt() {
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: Exception) {
        }
        activeGatt = null
    }

    private fun scheduleReconnect() {
        if (!shouldAutoReconnect) return
        val address = lastTargetAddress ?: return
        val name = lastTargetName ?: "Mi Smart Band"

        reconnectJob?.cancel()
        reconnectAttempt = (reconnectAttempt + 1).coerceAtMost(6)
        val delayMs = (reconnectAttempt * 3_000L).coerceAtMost(15_000L)

        _connectionState.value = _connectionState.value.copy(
            status = BandConnectionStatus.RECONNECTING,
            heartRateBpm = null,
            statusMessage = "Signaal weggevallen — opnieuw verbinden met $name..."
        )

        reconnectJob = scope.launch {
            delay(delayMs)
            if (shouldAutoReconnect) {
                connectInternalReconnect(address, name)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectInternalReconnect(address: String, name: String) {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return
        closeActiveGatt()
        try {
            val device = adapter.getRemoteDevice(address)
            activeGatt = device.connectGatt(
                context.applicationContext,
                true,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE
            )
        } catch (_: Exception) {
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val advName = result.scanRecord?.deviceName
            val deviceName = advName?.takeIf { it.isNotBlank() } ?: safeDeviceName(device)
            val hasHrService = result.scanRecord?.serviceUuids?.any {
                it == ParcelUuid(HEART_RATE_SERVICE_UUID)
            } == true

            val existing = discoveredMap[address]
            val likely = hasHrService || isLikelyMiBandName(deviceName) || (existing?.isLikelyMiBand == true)
            val isBonded = existing?.isBonded == true || try {
                device.bondState == BluetoothDevice.BOND_BONDED
            } catch (_: SecurityException) {
                false
            }

            // Filter volledig naamloze, niet-gekoppelde apparaten zonder HR-service om de lijst schoon te houden
            if (deviceName == "Onbekend apparaat" && !likely && !isBonded) return

            discoveredMap[address] = ScannedBandDevice(
                name = deviceName,
                address = address,
                rssi = result.rssi,
                isBonded = isBonded,
                isLikelyMiBand = likely
            )
            emitSortedDevices()
        }
    }

    private fun emitSortedDevices() {
        val sorted = discoveredMap.values.sortedWith(
            compareByDescending<ScannedBandDevice> { it.isLikelyMiBand }
                .thenByDescending { it.isBonded }
                .thenByDescending { it.rssi }
        )
        _scannedDevices.value = sorted
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                reconnectAttempt = 0
                val address = gatt.device.address
                val name = lastTargetName ?: safeDeviceName(gatt.device)
                userPreferences.saveBand(address, name)

                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.CONNECTING,
                    deviceName = name,
                    deviceAddress = address,
                    statusMessage = "Hartslagservice opzoeken op $name..."
                )
                try {
                    gatt.discoverServices()
                } catch (_: SecurityException) {
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                if (activeGatt == gatt) {
                    try {
                        gatt.close()
                    } catch (_: Exception) {
                    }
                    activeGatt = null
                }
                if (shouldAutoReconnect) {
                    scheduleReconnect()
                } else {
                    _connectionState.value = BandConnectionState(
                        status = BandConnectionStatus.DISCONNECTED,
                        statusMessage = "Niet verbonden"
                    )
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.ERROR,
                    statusMessage = "Kan Bluetooth-services niet lezen (code $status)"
                )
                return
            }

            val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
            val hrChar = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)

            if (hrChar == null) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.ERROR,
                    statusMessage = "Geen hartslagservice gevonden. Zet in Zepp Life 'Activiteitshartslag delen' aan."
                )
                return
            }

            try {
                gatt.setCharacteristicNotification(hrChar, true)
                val cccd = hrChar.getDescriptor(CCCD_UUID)
                if (cccd != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(cccd)
                    }
                }
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.CONNECTED,
                    statusMessage = "Verbonden — wachten op hartslag..."
                )
            } catch (_: SecurityException) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.ERROR,
                    statusMessage = "Bluetooth-toestemming geweigerd"
                )
            }
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (descriptor.uuid == CCCD_UUID && status == BluetoothGatt.GATT_SUCCESS) {
                _connectionState.value = _connectionState.value.copy(
                    status = BandConnectionStatus.CONNECTED,
                    statusMessage = "Live hartslag actief"
                )
                // Probeer optioneel batterijniveau te lezen
                val batteryChar = gatt.getService(BATTERY_SERVICE_UUID)
                    ?.getCharacteristic(BATTERY_LEVEL_UUID)
                if (batteryChar != null) {
                    try {
                        gatt.readCharacteristic(batteryChar)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BATTERY_LEVEL_UUID) {
                handleBatteryBytes(value)
            }
        }

        @Deprecated("Deprecated in Android 13")
        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                status == BluetoothGatt.GATT_SUCCESS &&
                characteristic.uuid == BATTERY_LEVEL_UUID
            ) {
                characteristic.value?.let { handleBatteryBytes(it) }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                handleHeartRateBytes(value)
            }
        }

        @Deprecated("Deprecated in Android 13")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                characteristic.uuid == HEART_RATE_MEASUREMENT_UUID
            ) {
                characteristic.value?.let { handleHeartRateBytes(it) }
            }
        }
    }

    private fun handleHeartRateBytes(data: ByteArray) {
        val bpm = parseHeartRateBpm(data) ?: return
        if (bpm !in 30..240) return
        _connectionState.value = _connectionState.value.copy(
            status = BandConnectionStatus.CONNECTED,
            heartRateBpm = bpm,
            lastUpdatedMillis = System.currentTimeMillis(),
            statusMessage = "Live hartslag actief"
        )
    }

    private fun handleBatteryBytes(data: ByteArray) {
        if (data.isEmpty()) return
        val pct = data[0].toInt() and 0xFF
        if (pct in 0..100) {
            _connectionState.value = _connectionState.value.copy(batteryPercent = pct)
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String {
        return try {
            device.name?.takeIf { it.isNotBlank() } ?: "Onbekend apparaat"
        } catch (_: SecurityException) {
            "Bluetooth-apparaat"
        }
    }

    private fun isLikelyMiBandName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("mi smart band") ||
            lower.contains("mi band") ||
            lower.contains("xiaomi") ||
            lower.contains("amazfit") ||
            lower.contains("zepp") ||
            lower.contains("band") ||
            lower.contains("hr") ||
            lower.contains("polar") ||
            lower.contains("garmin")
    }

    companion object {
        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val BATTERY_LEVEL_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

        /**
         * Parse standaard BLE Heart Rate Measurement (0x2A37) payload.
         * Bit 0 van byte 0 bepaalt of HR UINT8 (0) of UINT16 little-endian (1) is.
         */
        fun parseHeartRateBpm(data: ByteArray): Int? {
            if (data.size < 2) return null
            val flags = data[0].toInt() and 0xFF
            val isUint16 = (flags and 0x01) != 0
            return if (isUint16) {
                if (data.size < 3) null
                else (data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)
            } else {
                data[1].toInt() and 0xFF
            }
        }
    }
}
