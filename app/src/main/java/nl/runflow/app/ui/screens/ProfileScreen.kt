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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.BandConnectionStatus
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.UserProfile
import nl.runflow.app.ui.theme.RunFlowColors

@Composable
fun ProfileScreen(
    profile: UserProfile,
    bandState: BandConnectionState,
    onUpdateProfile: ((UserProfile) -> UserProfile) -> Unit,
    onOpenBandConnect: () -> Unit,
    onTestAudioCoach: () -> Unit
) {
    var nameText by remember(profile.name) { mutableStateOf(profile.name) }
    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var weightText by remember(profile.weightKg) { mutableStateOf(profile.weightKg.toInt().toString()) }
    var goalText by remember(profile.weeklyGoalKm) { mutableStateOf(profile.weeklyGoalKm.toInt().toString()) }
    var maxHrText by remember(profile.customMaxHr) { mutableStateOf(profile.customMaxHr.toString()) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RunFlowColors.ElectricLime,
        unfocusedBorderColor = RunFlowColors.Border,
        focusedTextColor = RunFlowColors.TextPrimary,
        unfocusedTextColor = RunFlowColors.TextPrimary,
        focusedLabelColor = RunFlowColors.ElectricLime,
        unfocusedLabelColor = RunFlowColors.TextSecondary,
        cursorColor = RunFlowColors.ElectricLime
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Profiel & Instellingen",
                color = RunFlowColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Mi Smart Band kaart
        item {
            val isConnected = bandState.status == BandConnectionStatus.CONNECTED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RunFlowColors.Surface)
                    .border(
                        1.dp,
                        if (isConnected) RunFlowColors.SuccessGreen.copy(alpha = 0.6f) else RunFlowColors.Border,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onOpenBandConnect)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = if (isConnected) RunFlowColors.SuccessGreen else RunFlowColors.ElectricLime,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bandState.deviceName ?: profile.savedBandName ?: "Mi Smart Band",
                        color = RunFlowColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isConnected) {
                            "Verbonden${bandState.heartRateBpm?.let { " · $it bpm" } ?: ""}"
                        } else {
                            "Tik om te koppelen via Bluetooth (Zepp Life)"
                        },
                        color = if (isConnected) RunFlowColors.SuccessGreen else RunFlowColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = RunFlowColors.TextSecondary
                )
            }
        }

        // Persoonlijke gegevens & weekdoel
        item {
            SettingsCard(title = "Jouw gegevens & weekdoel") {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        onUpdateProfile { p -> p.copy(name = it) }
                    },
                    label = { Text("Naam") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { value ->
                            ageText = value.filter { it.isDigit() }.take(2)
                            ageText.toIntOrNull()?.let { age ->
                                if (age in 12..95) onUpdateProfile { it.copy(age = age) }
                            }
                        },
                        label = { Text("Leeftijd") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { value ->
                            weightText = value.filter { it.isDigit() }.take(3)
                            weightText.toFloatOrNull()?.let { kg ->
                                if (kg in 35f..180f) onUpdateProfile { it.copy(weightKg = kg) }
                            }
                        },
                        label = { Text("Gewicht (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { value ->
                            goalText = value.filter { it.isDigit() }.take(3)
                            goalText.toFloatOrNull()?.let { km ->
                                if (km in 1f..300f) onUpdateProfile { it.copy(weeklyGoalKm = km) }
                            }
                        },
                        label = { Text("Weekdoel (km)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hartslagzones & max hartslag
        item {
            SettingsCard(title = "Hartslagzones (max ${profile.effectiveMaxHr} bpm)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Eigen max. hartslag invullen", color = RunFlowColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (profile.useCustomMaxHr) "Handmatig ingesteld" else "Automatisch: 220 − leeftijd (${profile.effectiveMaxHr} bpm)",
                            color = RunFlowColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = profile.useCustomMaxHr,
                        onCheckedChange = { checked ->
                            onUpdateProfile { it.copy(useCustomMaxHr = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF090B0E),
                            checkedTrackColor = RunFlowColors.ElectricLime
                        )
                    )
                }

                if (profile.useCustomMaxHr) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = maxHrText,
                        onValueChange = { value ->
                            maxHrText = value.filter { it.isDigit() }.take(3)
                            maxHrText.toIntOrNull()?.let { hr ->
                                if (hr in 130..220) onUpdateProfile { it.copy(customMaxHr = hr) }
                            }
                        },
                        label = { Text("Maximale hartslag (bpm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeartRateZone.entries.forEach { zone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(zone.colorLong))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${zone.label} · ${zone.title}",
                                color = RunFlowColors.TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = zone.displayBpmRange(profile.effectiveMaxHr),
                                color = RunFlowColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hartslagzone-waarschuwing", color = RunFlowColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Trillen + spraak als je buiten je doelzone komt", color = RunFlowColors.TextSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = profile.hrZoneAlertEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateProfile { it.copy(hrZoneAlertEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF090B0E),
                            checkedTrackColor = RunFlowColors.ElectricLime
                        )
                    )
                }

                if (profile.hrZoneAlertEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Kies je doelzone:", color = RunFlowColors.TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeartRateZone.entries.forEach { zone ->
                            val selected = profile.targetHrZoneNumber == zone.number
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateProfile { it.copy(targetHrZoneNumber = zone.number) }
                                },
                                label = { Text(zone.label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(zone.colorLong),
                                    selectedLabelColor = Color(0xFF090B0E),
                                    containerColor = RunFlowColors.SurfaceElevated,
                                    labelColor = RunFlowColors.TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Nederlandse audio-coach
        item {
            SettingsCard(title = "Nederlandse audio-coach") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gesproken feedback tijdens rennen", color = RunFlowColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Meldt afstand, tempo en Mi Band-hartslag", color = RunFlowColors.TextSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = profile.audioCoachEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateProfile { it.copy(audioCoachEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF090B0E),
                            checkedTrackColor = RunFlowColors.ElectricLime
                        )
                    )
                }

                if (profile.audioCoachEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Spreek bij elke:", color = RunFlowColors.TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 5).forEach { km ->
                            FilterChip(
                                selected = profile.audioCoachIntervalKm == km,
                                onClick = {
                                    onUpdateProfile { it.copy(audioCoachIntervalKm = km) }
                                },
                                label = { Text("$km km", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RunFlowColors.ElectricLime,
                                    selectedLabelColor = Color(0xFF090B0E),
                                    containerColor = RunFlowColors.SurfaceElevated,
                                    labelColor = RunFlowColors.TextPrimary
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onTestAudioCoach,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = RunFlowColors.ElectricLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Test Nederlandse audio-coach", color = RunFlowColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(RunFlowColors.Surface)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = RunFlowColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}
