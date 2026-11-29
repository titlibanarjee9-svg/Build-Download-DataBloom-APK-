package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryCount
import com.example.data.InterventionMetric
import com.example.data.MusselObservation
import com.example.ui.theme.*

private val ChartPalette = listOf(
    ForestTeal,
    EmeraldAccent,
    PearlBlue,
    SolarAmber,
    Color(0xFF5D7A6E),
    Color(0xFF8C6239)
)

@Composable
fun HorizontalBarChartCard(
    title: String,
    subtitle: String,
    items: List<CategoryCount>,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    DataBloomCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty() || items.all { it.count == 0 }) {
            Text(
                text = "No recorded observations yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val maxCount = items.maxOf { it.count }.coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    val fraction = (item.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${item.count}/${item.denominator} (${"%.1f".format(item.percentage)}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (item.count > 0) fraction.coerceAtLeast(0.03f) else 0f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DonutChartCard(
    title: String,
    subtitle: String,
    items: List<CategoryCount>
) {
    val nonZero = items.filter { it.count > 0 }
    val total = nonZero.sumOf { it.count }

    DataBloomCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        if (total == 0) {
            Text(
                text = "No responses recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = -90f
                        val strokeWidth = 22.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        nonZero.forEachIndexed { index, item ->
                            val sweep = (item.count.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = ChartPalette[index % ChartPalette.size],
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "n=$total",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "responses",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    nonZero.forEachIndexed { idx, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(ChartPalette[idx % ChartPalette.size])
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.count} (${"%.0f".format(item.percentage)}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InterventionGroupedChartCard(metrics: List<InterventionMetric>) {
    DataBloomCard {
        Text("Intervention Awareness vs Usage vs Adoption Interest", style = MaterialTheme.typography.titleMedium)
        Text(
            "Comparison across all 5 SART aquavoltaics & pearl farming interventions",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot("Aware", PearlBlue)
            LegendDot("Using", EmeraldAccent)
            LegendDot("Interested", ForestTeal)
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            metrics.forEach { m ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "n=${m.sampleSize}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MiniPctBar("Aware", m.awarePct, "${m.awareCount}/${m.sampleSize}", PearlBlue)
                    MiniPctBar("Using", m.usingPct, "${m.usingCount}/${m.sampleSize}", EmeraldAccent)
                    MiniPctBar("Interested", m.interestedPct, "${m.interestedCount}/${m.sampleSize}", ForestTeal)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniPctBar(label: String, pct: Double, ratio: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((pct.toFloat() / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
        Text(
            text = "${"%.0f".format(pct)}% ($ratio)",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            modifier = Modifier.width(74.dp)
        )
    }
}

@Composable
fun MusselGrowthTrendCard(observations: List<MusselObservation>) {
    DataBloomCard {
        Text("Mussel Growth & Mortality Trend", style = MaterialTheme.typography.titleMedium)
        Text(
            "Actual recorded length (mm), weight (g) & mortality across observation dates (n=${observations.size})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot("Avg Length (mm)", ForestTeal)
            LegendDot("Avg Weight (g)", EmeraldAccent)
            LegendDot("Mortality", ErrorCrimson)
        }
        Spacer(Modifier.height(12.dp))
        if (observations.size < 2) {
            Text(
                text = "Record at least 2 dated mussel observations to plot chronological growth & mortality trends.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val points = observations.takeLast(10)
            val maxLen = points.maxOf { it.averageLengthMm }.coerceAtLeast(1.0)
            val maxWt = points.maxOf { it.averageWeightG }.coerceAtLeast(1.0)
            val maxMort = points.maxOf { it.mortalityCount.toDouble() }.coerceAtLeast(1.0)
            val gridColor = MaterialTheme.colorScheme.outlineVariant

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                val w = size.width
                val h = size.height
                // Horizontal guide lines
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                val stepX = w / (points.size - 1).coerceAtLeast(1)

                fun drawSeries(values: List<Double>, maxVal: Double, color: Color) {
                    val path = Path()
                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = h - ((v / maxVal).toFloat().coerceIn(0f, 1f) * (h - 12f)) - 6f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = color, radius = 5f, center = Offset(x, y))
                    }
                    drawPath(path, color = color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                }

                drawSeries(points.map { it.averageLengthMm }, maxLen, ForestTeal)
                drawSeries(points.map { it.averageWeightG }, maxWt, EmeraldAccent)
                drawSeries(points.map { it.mortalityCount.toDouble() }, maxMort, ErrorCrimson)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().observationDate,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points.last().observationDate,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
