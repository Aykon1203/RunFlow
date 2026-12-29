package nl.runflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.LiveRunState
import nl.runflow.app.model.RunPhase
import nl.runflow.app.model.UserProfile
import nl.runflow.app.ui.components.MiBandStatusPill
import nl.runflow.app.ui.components.RouteMapView
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.util.Formatters

@Composable
fun RunScreen(
    profile: UserProfile,
    bandState: BandConnectionState,
    liveRun: LiveRunState,
    hasLocationPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onStartRun: () -> Unit,
    onPauseRun: () -> Unit,
    onResumeRun: () -> Unit,
    onStopAndSaveRun: () -> Unit,
    onDiscardRun: () -> Unit,
    onBandClick: () -> Unit
) {
    var showMap by remember { mutableStateOf(true) }
    var showFinishDialog by remember { mutableStateOf(false) }

    val displayedHr = liveRun.currentHeartRateBpm ?: bandState.heartRateBpm
    val activeZone = displayedHr?.let { HeartRateZone.fromBpm(it, profile.effectiveMaxHr) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bovenbalk: GPS-status + Mi Band pill + Kaart-toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GpsBadge(
                hasPermission = hasLocationPermission,
                hasFix = liveRun.hasGpsFix,
                accuracyMeters = liveRun.gpsAccuracyMeters,
                onRequestPermissions = onRequestPermissions
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiBandStatusPill(bandState = bandState, onClick = onBandClick)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (showMap) RunFlowColors.ElectricLime.copy(alpha = 0.16f)
                            else RunFlowColors.SurfaceElevated
                        )
                        .border(
                            1.dp,
                            if (showMap) RunFlowColors.ElectricLime else RunFlowColors.Border,
                            CircleShape
                        )
                        .clickable { showMap = !showMap },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Kaart tonen/verbergen",
                        tint = if (showMap) RunFlowColors.ElectricLime else RunFlowColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Scrollbare inhoud (kaart + cijfers) met vaste bediening onderaan
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasLocationPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF2B1B0D))
                        .border(1.dp, RunFlowColors.SportOrange, RoundedCornerShape(14.dp))
                        .clickable(onClick = onRequestPermissions)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = RunFlowColors.SportOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Locatietoestemming nodig voor GPS-tracking. Tik hier om toe te staan.",
                        color = RunFlowColors.TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }

            if (liveRun.activeZoneAlertMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF341216))
                        .border(1.dp, RunFlowColors.HeartCoral, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = RunFlowColors.HeartCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = liveRun.activeZoneAlertMessage,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Live OpenStreetMap routekaart
            if (showMap) {
                RouteMapView(
                    trackPoints = liveRun.trackPoints,
                    followLatest = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
                )
            }

            // Hoofdafstand + Tijd
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(RunFlowColors.Surface)
                    .border(1.dp, RunFlowColors.Border, RoundedCornerShape(20.dp))
                    .padding(vertical = 18.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (liveRun.phase == RunPhase.PAUSED) "GEPAUZEERD" else "AFSTAND",
                    color = if (liveRun.phase == RunPhase.PAUSED) RunFlowColors.SportOrange else RunFlowColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Formatters.formatDistanceKm(liveRun.distanceMeters),
                        color = RunFlowColors.TextPrimary,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.5).sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "km",
                        color = RunFlowColors.ElectricLime,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LiveStatItem(
                        label = "TIJD",
                        value = Formatters.formatDuration(liveRun.elapsedSeconds)
                    )
                    LiveStatItem(
                        label = "TEMPO",
                        value = Formatters.formatPace(
                            if (liveRun.currentPaceSecondsPerKm > 0) liveRun.currentPaceSecondsPerKm
                            else liveRun.avgPaceSecondsPerKm
                        ),
                        unit = "/km"
                    )
                    LiveStatItem(
                        label = "GEM. TEMPO",
                        value = Formatters.formatPace(liveRun.avgPaceSecondsPerKm),
                        unit = "/km"
                    )
                    LiveStatItem(
                        label = "KCAL",
                        value = "${liveRun.caloriesKcal}"
                    )
                }
            }

            // Live Mi Smart Band Hartslag & Hartslagzones
            HeartRateZoneLiveCard(
                bpm = displayedHr,
                activeZone = activeZone,
                profile = profile,
                onBandClick = onBandClick
            )
        }

        // Bedieningsknoppen onderaan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (liveRun.phase) {
                RunPhase.IDLE -> {
                    Button(
                        onClick = {
                            if (hasLocationPermission) onStartRun() else onRequestPermissions()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RunFlowColors.ElectricLime,
                            contentColor = Color(0xFF090B0E)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "START TRAINING",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                RunPhase.RUNNING -> {
                    Button(
                        onClick = onPauseRun,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RunFlowColors.SportOrange,
                            contentColor = Color(0xFF090B0E)
                        )
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PAUZEER", fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }

                RunPhase.PAUSED -> {
                    Button(
                        onClick = onResumeRun,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RunFlowColors.ElectricLime,
                            contentColor = Color(0xFF090B0E)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("HERVAT", fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = { showFinishDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RunFlowColors.HeartCoral)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AFRONDEN", fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            containerColor = RunFlowColors.Surface,
            title = {
                Text("Training afronden?", color = RunFlowColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Wil je deze training van ${Formatters.formatDistanceKm(liveRun.distanceMeters)} km (${Formatters.formatDuration(liveRun.elapsedSeconds)}) opslaan in je geschiedenis?",
                    color = RunFlowColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishDialog = false
                        onStopAndSaveRun()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RunFlowColors.ElectricLime,
                        contentColor = Color(0xFF090B0E)
                    )
                ) {
                    Text("Opslaan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showFinishDialog = false
                        onDiscardRun()
                    }) {
                        Text("Verwijderen", color = RunFlowColors.HeartCoral)
                    }
                    TextButton(onClick = { showFinishDialog = false }) {
                        Text("Annuleren", color = RunFlowColors.TextSecondary)
                    }
                }
            }
        )
    }
}

@Composable
private fun GpsBadge(
    hasPermission: Boolean,
    hasFix: Boolean,
    accuracyMeters: Float?,
    onRequestPermissions: () -> Unit
) {
    val tint = when {
        !hasPermission -> RunFlowColors.HeartCoral
        hasFix -> RunFlowColors.SuccessGreen
        else -> RunFlowColors.SportOrange
    }
    val text = when {
        !hasPermission -> "Geen GPS-recht"
        hasFix && accuracyMeters != null -> "GPS ±${accuracyMeters.toInt()}m"
        hasFix -> "GPS actief"
        else -> "GPS zoeken..."
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(RunFlowColors.SurfaceElevated)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(50))
            .clickable(enabled = !hasPermission, onClick = onRequestPermissions)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (hasFix) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
            contentDescription = "GPS status",
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = text, color = RunFlowColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LiveStatItem(label: String, value: String, unit: String = "") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = RunFlowColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = RunFlowColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(2.dp))
                Text(unit, color = RunFlowColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
            }
        }
    }
}

@Composable
private fun HeartRateZoneLiveCard(
    bpm: Int?,
    activeZone: HeartRateZone?,
    profile: UserProfile,
    onBandClick: () -> Unit
) {
    val zoneColor = activeZone?.let { Color(it.colorLong) } ?: RunFlowColors.TextMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RunFlowColors.Surface)
            .border(
                width = 1.dp,
                color = if (activeZone != null) zoneColor.copy(alpha = 0.55f) else RunFlowColors.Border,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onBandClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = if (bpm != null) RunFlowColors.HeartCoral else RunFlowColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bpm?.toString() ?: "--",
                    color = RunFlowColors.TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "bpm",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

            if (activeZone != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(zoneColor.copy(alpha = 0.18f))
                        .border(1.dp, zoneColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${activeZone.label} · ${activeZone.title}",
                        color = zoneColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "Tik om Mi Band te koppelen",
                    color = RunFlowColors.ElectricLime,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 5-zones indicatorbalk
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            HeartRateZone.entries.forEach { zone ->
                val isActive = activeZone == zone
                val isTarget = profile.hrZoneAlertEnabled && profile.targetHrZone == zone
                val barColor = Color(zone.colorLong)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isActive) 10.dp else 6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isActive) barColor else barColor.copy(alpha = 0.25f))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTarget) "${zone.label}★" else zone.label,
                        color = if (isActive) barColor else RunFlowColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (isActive || isTarget) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
