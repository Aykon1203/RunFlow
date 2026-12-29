package nl.runflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.KilometerSplit
import nl.runflow.app.model.RunSession
import nl.runflow.app.stats.RunStatsCalculator
import nl.runflow.app.ui.components.HeartRateChart
import nl.runflow.app.ui.components.PaceChart
import nl.runflow.app.ui.components.RouteMapView
import nl.runflow.app.ui.components.ZoneDistributionCard
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.util.Formatters

@Composable
fun RunDetailScreen(
    run: RunSession?,
    maxHr: Int,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (run == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RunFlowColors.Background),
            contentAlignment = Alignment.Center
        ) {
            Text("Training niet gevonden", color = RunFlowColors.TextSecondary)
        }
        return
    }

    val zoneDist = remember(run, maxHr) {
        RunStatsCalculator.calculateZoneDistributionSeconds(run.trackPoints, maxHr)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Topbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Terug",
                        tint = RunFlowColors.TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = run.title,
                        color = RunFlowColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = Formatters.formatDateTime(run.startedAtMillis),
                        color = RunFlowColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Verwijder training",
                        tint = RunFlowColors.HeartCoral
                    )
                }
            }
        }

        // Routekaart
        item {
            RouteMapView(
                trackPoints = run.trackPoints,
                followLatest = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
            )
        }

        // Kernstatistieken (2 rijen van 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricTile(
                        label = "Afstand",
                        value = "${Formatters.formatDistanceKm(run.distanceMeters)} km",
                        accent = true,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricTile(
                        label = "Tijd",
                        value = Formatters.formatDuration(run.durationSeconds),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricTile(
                        label = "Gem. tempo",
                        value = "${Formatters.formatPace(run.avgPaceSecondsPerKm)} /km",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricTile(
                        label = "Gem. hartslag",
                        value = run.avgHeartRateBpm?.let { "$it bpm" } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricTile(
                        label = "Max hartslag",
                        value = run.maxHeartRateBpm?.let { "$it bpm" } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricTile(
                        label = "Calorieën",
                        value = "${run.caloriesKcal} kcal",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hartslaggrafiek
        item {
            DetailSectionCard(title = "Hartslagverloop") {
                HeartRateChart(trackPoints = run.trackPoints, maxHr = maxHr)
            }
        }

        // Hartslagzones verdeling
        item {
            DetailSectionCard(title = "Tijd per hartslagzone") {
                ZoneDistributionCard(distributionSeconds = zoneDist, maxHr = maxHr)
            }
        }

        // Tempografiek
        item {
            DetailSectionCard(title = "Tempoverloop") {
                PaceChart(trackPoints = run.trackPoints)
            }
        }

        // Kilometer-splits
        item {
            DetailSectionCard(title = "Kilometer-splits") {
                if (run.splits.isEmpty()) {
                    Text(
                        text = "Voltooi minstens 1 volledige kilometer om kilometer-splits te zien.",
                        color = RunFlowColors.TextMuted,
                        fontSize = 13.sp
                    )
                } else {
                    SplitsTable(splits = run.splits)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = RunFlowColors.Surface,
            title = { Text("Training verwijderen?", color = RunFlowColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Weet je zeker dat je deze training definitief wilt verwijderen?",
                    color = RunFlowColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(run.id)
                }) {
                    Text("Verwijderen", color = RunFlowColors.HeartCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annuleren", color = RunFlowColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DetailMetricTile(
    label: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RunFlowColors.Surface)
            .border(1.dp, RunFlowColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, color = RunFlowColors.TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = if (accent) RunFlowColors.ElectricLime else RunFlowColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun DetailSectionCard(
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

@Composable
private fun SplitsTable(splits: List<KilometerSplit>) {
    val slowest = splits.maxOf { it.paceSecondsPerKm }.coerceAtLeast(1.0)
    val fastest = splits.minOf { it.paceSecondsPerKm }.coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("KM", color = RunFlowColors.TextMuted, fontSize = 11.sp, modifier = Modifier.width(34.dp))
            Text("TEMPO", color = RunFlowColors.TextMuted, fontSize = 11.sp, modifier = Modifier.width(64.dp))
            Text("VERGELIJKING", color = RunFlowColors.TextMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("HR", color = RunFlowColors.TextMuted, fontSize = 11.sp, modifier = Modifier.width(48.dp))
        }

        splits.forEach { split ->
            // Snellere split krijgt een langere balk
            val ratio = if (slowest > fastest) {
                (0.35 + 0.65 * ((slowest - split.paceSecondsPerKm) / (slowest - fastest))).toFloat()
            } else 0.8f

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${split.kilometerNumber}",
                    color = RunFlowColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(34.dp)
                )
                Text(
                    text = Formatters.formatPace(split.paceSecondsPerKm),
                    color = RunFlowColors.ElectricLime,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(64.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(RunFlowColors.Background)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceIn(0.15f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(RunFlowColors.ElectricLime)
                    )
                }
                Text(
                    text = split.avgHeartRateBpm?.let { "$it" } ?: "--",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}
