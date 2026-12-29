package nl.runflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.BandConnectionStatus
import nl.runflow.app.model.ScannedBandDevice
import nl.runflow.app.ui.theme.RunFlowColors

@Composable
fun BandConnectScreen(
    bandState: BandConnectionState,
    scannedDevices: List<ScannedBandDevice>,
    hasBluetoothPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectDevice: (ScannedBandDevice) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit
) {
    val isScanning = bandState.status == BandConnectionStatus.SCANNING
    val isConnected = bandState.status == BandConnectionStatus.CONNECTED

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Terug",
                        tint = RunFlowColors.TextPrimary
                    )
                }
                Text(
                    text = "Mi Smart Band koppelen",
                    color = RunFlowColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Huidige verbindingsstatus
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(RunFlowColors.Surface)
                    .border(
                        width = 1.dp,
                        color = if (isConnected) RunFlowColors.SuccessGreen else RunFlowColors.Border,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                isConnected -> Icons.Rounded.BluetoothConnected
                                isScanning -> Icons.Rounded.BluetoothSearching
                                else -> Icons.Rounded.Bluetooth
                            },
                            contentDescription = null,
                            tint = if (isConnected) RunFlowColors.SuccessGreen else RunFlowColors.ElectricLime,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = bandState.deviceName ?: "Geen Mi Band verbonden",
                                color = RunFlowColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bandState.statusMessage,
                                color = if (bandState.status == BandConnectionStatus.ERROR) {
                                    RunFlowColors.HeartCoral
                                } else RunFlowColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    if (bandState.status == BandConnectionStatus.CONNECTING ||
                        bandState.status == BandConnectionStatus.RECONNECTING
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = RunFlowColors.ElectricLime,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                if (isConnected) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = RunFlowColors.HeartCoral,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = bandState.heartRateBpm?.let { "$it bpm" } ?: "Wachten op hartslag...",
                                color = RunFlowColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (bandState.batteryPercent != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryStd,
                                    contentDescription = null,
                                    tint = RunFlowColors.SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${bandState.batteryPercent}%",
                                    color = RunFlowColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RunFlowColors.HeartCoral)
                    ) {
                        Text("Verbinding verbreken", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Zepp Life koppelgids (Nederlands stappenplan voor Mi Band 4/5/6/7)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF141D26))
                    .border(1.dp, RunFlowColors.InfoBlue.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = RunFlowColors.InfoBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Koppelgids voor Mi Smart Band 4 / 5 / 6 / 7",
                        color = RunFlowColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                GuideStep("1", "Open de Zepp Life app op je telefoon en tik onderaan op Profiel.")
                GuideStep("2", "Tik op jouw Mi Smart Band (4, 5, 6 of 7).")
                GuideStep("3", "Zet 'Activiteitshartslag delen' (Heart rate sharing) én 'Detecteerbaar' AAN.")
                GuideStep("4", "Kom terug naar RunFlow, tik op 'Zoek apparaten' en selecteer jouw Mi Smart Band.")
                Text(
                    text = "Tip: Zepp Life mag gewoon actief blijven op de achtergrond. RunFlow onthoudt je bandje automatisch voor volgende trainingen.",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Scan-knop
        item {
            if (!hasBluetoothPermission) {
                Button(
                    onClick = onRequestPermissions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RunFlowColors.SportOrange,
                        contentColor = Color(0xFF090B0E)
                    )
                ) {
                    Text("Geef Bluetooth-toestemming", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { if (isScanning) onStopScan() else onStartScan() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RunFlowColors.ElectricLime,
                        contentColor = Color(0xFF090B0E)
                    )
                ) {
                    Text(
                        text = if (isScanning) "STOP MET ZOEKEN..." else "ZOEK MI SMART BAND",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Gevonden & gekoppelde apparaten
        item {
            Text(
                text = "Gevonden & gekoppelde apparaten (${scannedDevices.size})",
                color = RunFlowColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (scannedDevices.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RunFlowColors.Surface)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tik op 'Zoek Mi Smart Band' om apparaten in de buurt en gekoppelde bandjes te laden.",
                        color = RunFlowColors.TextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(scannedDevices, key = { it.address }) { device ->
                DeviceRowCard(
                    device = device,
                    isActive = bandState.deviceAddress == device.address && isConnected,
                    onClick = { onConnectDevice(device) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "$number.",
            color = RunFlowColors.ElectricLime,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(20.dp)
        )
        Text(
            text = text,
            color = RunFlowColors.TextPrimary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DeviceRowCard(
    device: ScannedBandDevice,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RunFlowColors.Surface)
            .border(
                width = 1.dp,
                color = when {
                    isActive -> RunFlowColors.SuccessGreen
                    device.isLikelyMiBand -> RunFlowColors.ElectricLime.copy(alpha = 0.5f)
                    else -> RunFlowColors.Border
                },
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (device.isLikelyMiBand) Icons.Rounded.Watch else Icons.Rounded.Bluetooth,
            contentDescription = null,
            tint = if (device.isLikelyMiBand) RunFlowColors.ElectricLime else RunFlowColors.TextSecondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = device.name,
                    color = RunFlowColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (device.isLikelyMiBand) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(RunFlowColors.ElectricLime.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Mi Band", color = RunFlowColors.ElectricLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                text = buildString {
                    append(device.address)
                    if (device.isBonded) append(" · Gekoppeld in Android")
                },
                color = RunFlowColors.TextMuted,
                fontSize = 12.sp
            )
        }
        Text(
            text = if (isActive) "Verbonden" else "Verbind",
            color = if (isActive) RunFlowColors.SuccessGreen else RunFlowColors.ElectricLime,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
