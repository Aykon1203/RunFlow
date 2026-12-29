package nl.runflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.TrackPoint
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.util.Formatters

@Composable
fun HeartRateChart(
    trackPoints: List<TrackPoint>,
    maxHr: Int,
    modifier: Modifier = Modifier
) {
    val hrPoints = trackPoints.mapNotNull { pt ->
        pt.heartRateBpm?.let { pt.elapsedSeconds to it }
    }

    if (hrPoints.size < 2) {
        EmptyChartPlaceholder("Geen hartslaggegevens voor deze training", modifier)
        return
    }

    val minVal = (hrPoints.minOf { it.second } - 10).coerceAtLeast(50)
    val maxVal = (hrPoints.maxOf { it.second } + 10).coerceAtMost(maxHr.coerceAtLeast(180) + 15)
    val span = (maxVal - minVal).coerceAtLeast(20).toFloat()
    val avgBpm = hrPoints.map { it.second }.average().toInt()
    val peakBpm = hrPoints.maxOf { it.second }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Gem: $avgBpm bpm", color = RunFlowColors.TextSecondary, fontSize = 12.sp)
            Text("Max: $peakBpm bpm", color = RunFlowColors.HeartCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RunFlowColors.Background)
        ) {
            val w = size.width
            val h = size.height
            val padY = 12f
            val chartH = h - padY * 2

            // Subtiele horizontale rasters
            for (i in 0..3) {
                val y = padY + chartH * (i / 3f)
                drawLine(
                    color = RunFlowColors.Border.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val maxTime = hrPoints.last().first.coerceAtLeast(1L).toFloat()
            val linePath = Path()
            val fillPath = Path()

            hrPoints.forEachIndexed { idx, (timeSec, bpm) ->
                val x = (timeSec / maxTime) * w
                val normY = ((bpm - minVal) / span).coerceIn(0f, 1f)
                val y = padY + chartH * (1f - normY)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RunFlowColors.HeartCoral.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                color = RunFlowColors.HeartCoral,
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun PaceChart(
    trackPoints: List<TrackPoint>,
    modifier: Modifier = Modifier
) {
    // Bereken gladgestreken tempo-samples uit trackpoints
    val samples = buildList {
        if (trackPoints.size >= 4) {
            val step = (trackPoints.size / 40).coerceAtLeast(1)
            var i = step
            while (i < trackPoints.size) {
                val prev = trackPoints[(i - step).coerceAtLeast(0)]
                val curr = trackPoints[i]
                val dist = curr.distanceMeters - prev.distanceMeters
                val dt = (curr.elapsedSeconds - prev.elapsedSeconds).toDouble()
                if (dist >= 10.0 && dt > 0.0) {
                    val pace = (dt / (dist / 1000.0)).coerceIn(150.0, 900.0)
                    add(curr.distanceMeters to pace)
                }
                i += step
            }
        }
    }

    if (samples.size < 2) {
        EmptyChartPlaceholder("Te weinig GPS-punten voor tempografiek", modifier)
        return
    }

    val minPace = samples.minOf { it.second }
    val maxPace = samples.maxOf { it.second }
    val span = (maxPace - minPace).coerceAtLeast(30.0).toFloat()

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Snelst: ${Formatters.formatPace(minPace)} /km",
                color = RunFlowColors.ElectricLime,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Langzaamst: ${Formatters.formatPace(maxPace)} /km",
                color = RunFlowColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RunFlowColors.Background)
        ) {
            val w = size.width
            val h = size.height
            val padY = 12f
            val chartH = h - padY * 2
            val maxDist = samples.last().first.coerceAtLeast(1.0).toFloat()

            for (i in 0..3) {
                val y = padY + chartH * (i / 3f)
                drawLine(
                    color = RunFlowColors.Border.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val linePath = Path()
            val fillPath = Path()
            samples.forEachIndexed { idx, (dist, pace) ->
                val x = (dist.toFloat() / maxDist) * w
                // Sneller tempo (lagere sec/km) staat hoger in de grafiek
                val normFast = ((maxPace - pace) / span).toFloat().coerceIn(0f, 1f)
                val y = padY + chartH * (1f - normFast)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RunFlowColors.ElectricLime.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                color = RunFlowColors.ElectricLime,
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun ZoneDistributionCard(
    distributionSeconds: Map<HeartRateZone, Long>,
    maxHr: Int,
    modifier: Modifier = Modifier
) {
    val total = distributionSeconds.values.sum()
    if (total <= 0L) {
        EmptyChartPlaceholder("Geen hartslagzones gemeten tijdens deze training", modifier)
        return
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Gestapelde gekleurde balk
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(RunFlowColors.Background)
        ) {
            HeartRateZone.entries.forEach { zone ->
                val sec = distributionSeconds[zone] ?: 0L
                val weight = sec.toFloat() / total.toFloat()
                if (weight > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(12.dp)
                            .background(Color(zone.colorLong))
                    )
                }
            }
        }

        HeartRateZone.entries.forEach { zone ->
            val sec = distributionSeconds[zone] ?: 0L
            val pct = ((sec * 100.0) / total.toDouble()).toInt()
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
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = zone.displayBpmRange(maxHr),
                    color = RunFlowColors.TextMuted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${Formatters.formatDuration(sec)} ($pct%)",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun WeeklyBarChart(
    dailyKm: List<Float>,
    modifier: Modifier = Modifier
) {
    val days = listOf("Ma", "Di", "Wo", "Do", "Vr", "Za", "Zo")
    val maxDay = (dailyKm.maxOrNull() ?: 0f).coerceAtLeast(5f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            val count = 7
            val slotW = size.width / count
            val barW = slotW * 0.44f
            for (i in 0 until count) {
                val km = dailyKm.getOrElse(i) { 0f }
                val ratio = (km / maxDay).coerceIn(0f, 1f)
                val barH = (size.height * ratio).coerceAtLeast(if (km > 0f) 10f else 5f)
                val x = slotW * i + (slotW - barW) / 2f
                val y = size.height - barH

                drawRoundRect(
                    color = if (km > 0f) RunFlowColors.ElectricLime else RunFlowColors.Border,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val hasRun = dailyKm.getOrElse(idx) { 0f } > 0f
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (hasRun) FontWeight.Bold else FontWeight.Normal,
                        color = if (hasRun) RunFlowColors.TextPrimary else RunFlowColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RunFlowColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = RunFlowColors.TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
