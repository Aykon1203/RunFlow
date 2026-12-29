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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.RunSession
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.util.Formatters

@Composable
fun HistoryScreen(
    runs: List<RunSession>,
    onRunClick: (Long) -> Unit
) {
    val totalDistance = runs.sumOf { it.distanceMeters }
    val totalDuration = runs.sumOf { it.durationSeconds }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RunFlowColors.Background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Geschiedenis",
                color = RunFlowColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Totaaloverzicht
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RunFlowColors.Surface)
                    .border(1.dp, RunFlowColors.Border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TotalStatBox("Trainingen", "${runs.size}")
                TotalStatBox("Totaal km", "${Formatters.formatDistanceShortKm(totalDistance)} km", highlight = true)
                TotalStatBox("Totale tijd", Formatters.formatDuration(totalDuration))
            }
        }

        if (runs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = RunFlowColors.TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Je hebt nog geen trainingen gelopen",
                            color = RunFlowColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Zodra je een training afrondt, verschijnt die hier met route, grafieken en splits.",
                            color = RunFlowColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(runs, key = { it.id }) { run ->
                RunSummaryRowCard(run = run, onClick = { onRunClick(run.id) })
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun TotalStatBox(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(label, color = RunFlowColors.TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = if (highlight) RunFlowColors.ElectricLime else RunFlowColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
