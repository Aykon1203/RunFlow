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
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.LiveRunState
import nl.runflow.app.model.PersonalRecordEntry
import nl.runflow.app.model.PersonalRecords
import nl.runflow.app.model.RunPhase
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.UserProfile
import nl.runflow.app.model.WeeklyStats
import nl.runflow.app.ui.components.MiBandStatusPill
import nl.runflow.app.ui.components.WeeklyBarChart
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.util.Formatters
import java.time.LocalTime

@Composable
fun HomeScreen(
    profile: UserProfile,
    bandState: BandConnectionState,
    liveRun: LiveRunState,
    weeklyStats: WeeklyStats,
    personalRecords: PersonalRecords,
    recentRuns: List<RunSession>,
    onStartRunClick: () -> Unit,
    onBandClick: () -> Unit,
    onRunClick: (Long) -> Unit,
    onSeeAllHistoryClick: () -> Unit
) {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Goedemorgen"
        in 12..17 -> "Goedemiddag"
        else -> "Goedenavond"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Mi Band Status
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$greeting,",
                        color = RunFlowColors.TextSecondary,
                        fontSize = 14.sp
                    )
                    Text(
                        text = profile.name.ifBlank { "Hardloper" },
                        color = RunFlowColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                MiBandStatusPill(
                    bandState = bandState,
                    onClick = onBandClick
                )
            }
        }

        // Directe Start-knop (of actieve training heropenen)
        item {
            val isRunning = liveRun.phase != RunPhase.IDLE
            Button(
                onClick = onStartRunClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) RunFlowColors.SportOrange else RunFlowColors.ElectricLime,
                    contentColor = Color(0xFF090B0E)
                )
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.DirectionsRun else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRunning) {
                        "TERUG NAAR ACTIEVE TRAINING (${Formatters.formatDuration(liveRun.elapsedSeconds)})"
                    } else {
                        "START HARDLOOPSESSIE"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Weekdoel-kaart
        item {
            WeeklyGoalCard(weeklyStats = weeklyStats)
        }

        // Persoonlijke records
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = RunFlowColors.ElectricLime,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Persoonlijke records",
                        color = RunFlowColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PersonalRecordTile(
                        title = "Snelste 1 km",
                        record = personalRecords.fastest1Km,
                        onClick = onRunClick,
                        modifier = Modifier.weight(1f)
                    )
                    PersonalRecordTile(
                        title = "Snelste 5 km",
                        record = personalRecords.fastest5Km,
                        onClick = onRunClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PersonalRecordTile(
                        title = "Snelste 10 km",
                        record = personalRecords.fastest10Km,
                        onClick = onRunClick,
                        modifier = Modifier.weight(1f)
                    )
                    PersonalRecordTile(
                        title = "Langste afstand",
                        record = personalRecords.longestRun,
                        onClick = onRunClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recente trainingen
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recente trainingen",
                    color = RunFlowColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (recentRuns.isNotEmpty()) {
                    Text(
                        text = "Alles bekijken",
                        color = RunFlowColors.ElectricLime,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onSeeAllHistoryClick)
                    )
                }
            }
        }

        if (recentRuns.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RunFlowColors.Surface)
                        .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = RunFlowColors.TextMuted,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Nog geen trainingen opgeslagen",
                            color = RunFlowColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Koppel je Mi Smart Band en start je eerste rondje!",
                            color = RunFlowColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(recentRuns.take(3), key = { it.id }) { run ->
                RunSummaryRowCard(run = run, onClick = { onRunClick(run.id) })
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun WeeklyGoalCard(weeklyStats: WeeklyStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RunFlowColors.Surface)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "WEEKDOEL",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Formatters.formatDistanceShortKm(weeklyStats.totalDistanceMeters),
                        color = RunFlowColors.TextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "/ ${String.format(java.util.Locale("nl", "NL"), "%.0f", weeklyStats.goalKm)} km",
                        color = RunFlowColors.TextSecondary,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${(weeklyStats.progress * 100).toInt()}%",
                    color = RunFlowColors.ElectricLime,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${weeklyStats.runCount} trainingen · ${Formatters.formatDuration(weeklyStats.totalDurationSeconds)}",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { weeklyStats.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = RunFlowColors.ElectricLime,
            trackColor = RunFlowColors.SurfaceElevated,
            strokeCap = StrokeCap.Round
        )

        Spacer(Modifier.height(16.dp))
        WeeklyBarChart(dailyKm = weeklyStats.dailyKm)
    }
}

@Composable
private fun PersonalRecordTile(
    title: String,
    record: PersonalRecordEntry?,
    onClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(RunFlowColors.Surface)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(16.dp))
            .clickable(enabled = record != null) {
                if (record != null) onClick(record.runId)
            }
            .padding(14.dp)
    ) {
        Text(
            text = title,
            color = RunFlowColors.TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = record?.valueFormatted ?: "--",
            color = if (record != null) RunFlowColors.TextPrimary else RunFlowColors.TextMuted,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = record?.let { Formatters.formatShortDate(it.achievedAtMillis) } ?: "Nog niet behaald",
            color = RunFlowColors.TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
fun RunSummaryRowCard(
    run: RunSession,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(RunFlowColors.Surface)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = run.title,
                color = RunFlowColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = Formatters.formatDateTime(run.startedAtMillis),
                color = RunFlowColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricMini(
                label = "Afstand",
                value = "${Formatters.formatDistanceKm(run.distanceMeters)} km",
                highlight = true
            )
            MetricMini(
                label = "Tijd",
                value = Formatters.formatDuration(run.durationSeconds)
            )
            MetricMini(
                label = "Tempo",
                value = "${Formatters.formatPace(run.avgPaceSecondsPerKm)} /km"
            )
            MetricMini(
                label = "Hartslag",
                value = run.avgHeartRateBpm?.let { "$it bpm" } ?: "--"
            )
        }
    }
}

@Composable
private fun MetricMini(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(label, color = RunFlowColors.TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = if (highlight) RunFlowColors.ElectricLime else RunFlowColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
