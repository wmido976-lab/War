package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.NationState
import com.example.data.WorldCatalog

@Composable
fun PowerTrendChart(
    nation: NationState,
    language: String,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant

    val ecoPoints = List(6) { i ->
        val factor = 0.72f + i * 0.06f + ((nation.gdpGrowth.toFloat().coerceAtLeast(-2f)) * 0.015f)
        (nation.treasury.toFloat() * factor).coerceAtLeast(10f)
    }
    val milPoints = List(6) { i ->
        (nation.militaryPower.toFloat() * (0.75f + i * 0.055f)).coerceAtLeast(100f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr("منحنى القوة الاقتصادية والعسكرية", "Economic & Military Trajectory", language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                val maxEco = ecoPoints.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                val maxMil = milPoints.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                val stepX = size.width / (ecoPoints.size - 1)

                for (g in 0..3) {
                    val y = size.height * (g / 3f)
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                val ecoPath = Path()
                ecoPoints.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - (v / (maxEco * 1.15f)) * size.height
                    if (idx == 0) ecoPath.moveTo(x, y) else ecoPath.lineTo(x, y)
                    drawCircle(gold, radius = 5f, center = Offset(x, y))
                }
                drawPath(ecoPath, color = gold, style = Stroke(width = 4f, cap = StrokeCap.Round))

                val milPath = Path()
                milPoints.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - (v / (maxMil * 1.15f)) * size.height
                    if (idx == 0) milPath.moveTo(x, y) else milPath.lineTo(x, y)
                    drawCircle(cyan, radius = 5f, center = Offset(x, y))
                }
                drawPath(milPath, color = cyan, style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = gold, label = tr("الخزينة", "Treasury", language))
                LegendDot(color = cyan, label = tr("الجيش", "Military", language))
            }
        }
    }
}

@Composable
fun AllocationDonutChart(
    nation: NationState,
    language: String,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val emerald = MaterialTheme.colorScheme.tertiary
    val crimson = MaterialTheme.colorScheme.error

    val segments = listOf(
        Triple(tr("الصناعة", "Industry", language), (nation.factoriesCars + nation.factoriesWeapons).coerceAtLeast(1L).toFloat(), gold),
        Triple(tr("التعليم", "Education", language), (nation.universities / 6L).coerceAtLeast(2L).toFloat(), emerald),
        Triple(tr("الدفاع", "Defense", language), (nation.factoriesMissiles + nation.factoriesNuclear * 2L + 2L).toFloat(), crimson),
        Triple(tr("البنية", "Infra", language), (nation.techLevel + 2L).toFloat(), cyan),
    )
    val total = segments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Canvas(modifier = Modifier.size(110.dp)) {
                var startAngle = -90f
                segments.forEach { (_, value, color) ->
                    val sweep = (value / total) * 360f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep - 3f,
                        useCenter = false,
                        style = Stroke(width = 20f, cap = StrokeCap.Butt),
                        size = Size(size.width, size.height),
                    )
                    startAngle += sweep
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("توزيع الميزانية الوطنية", "National Budget Mix", language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                segments.forEach { (label, value, color) ->
                    val pct = ((value / total) * 100f).toInt()
                    LegendDot(color = color, label = "$label • $pct%")
                }
            }
        }
    }
}

@Composable
fun GlobalRankingBars(
    nation: NationState,
    language: String,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val entries = remember(nation.nationId, nation.militaryPower) {
        WorldCatalog.nations
            .map {
                val power = if (it.id == nation.nationId) nation.militaryPower.toInt() else it.militaryPower
                Triple(it.id, "${it.flagEmoji} ${if (language == "en") it.nameEn else it.nameAr}", power)
            }
            .sortedByDescending { it.third }
            .take(6)
    }
    val maxPower = entries.maxOfOrNull { it.third }?.coerceAtLeast(1) ?: 1

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr("ترتيب القوى العالمية", "Global Power Index", language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            entries.forEach { (id, label, power) ->
                val isPlayer = id == nation.nationId
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isPlayer) FontWeight.Bold else FontWeight.Normal,
                            color = if (isPlayer) gold else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$power",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPlayer) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                        drawRoundRect(
                            color = Color.Gray.copy(alpha = 0.2f),
                            size = size,
                        )
                        drawRoundRect(
                            color = if (isPlayer) gold else cyan,
                            size = Size(size.width * (power.toFloat() / maxPower), size.height),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.size(10.dp)) { drawCircle(color) }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
