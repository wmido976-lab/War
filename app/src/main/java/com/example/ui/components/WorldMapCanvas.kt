package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RelationStatus
import com.example.data.Treaty
import com.example.data.TreatyType
import com.example.data.WorldNation
import kotlin.math.roundToInt

@Composable
fun InteractiveWorldMap4D(
    playerNationId: String,
    nations: List<WorldNation>,
    treaties: List<Treaty>,
    timelineOffsetDays: Int, // 4th dimension: time projection slider
    language: String,
    onNationClick: (WorldNation) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val pulseTransition = rememberInfiniteTransition(label = "mapPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseVal",
    )

    val gold = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val emerald = MaterialTheme.colorScheme.tertiary
    val crimson = MaterialTheme.colorScheme.error

    val activeWars = remember(treaties) {
        treaties.filter { it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }.map { it.nationId }.toSet()
    }
    val activeAllies = remember(treaties) {
        treaties.filter { it.treatyType == TreatyType.ALLIANCE.name && it.status == "ACTIVE" }.map { it.nationId }.toSet()
    }
    val activeTrade = remember(treaties) {
        treaties.filter { it.treatyType == TreatyType.TRADE.name && it.status == "ACTIVE" }.map { it.nationId }.toSet()
    }

    val playerNation = nations.firstOrNull { it.id == playerNationId } ?: nations.first()

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF070B14))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 2.8f)
                    scale = newScale
                    val maxX = size.width * (newScale - 1f) * 0.5f
                    val maxY = size.height * (newScale - 1f) * 0.5f
                    offset = Offset(
                        x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                        y = (offset.y + pan.y).coerceIn(-maxY, maxY),
                    )
                }
            }
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            SovereignImage(
                resId = R.drawable.img_world_map_art,
                contentDescription = if (language == "en") "Interactive 4D World Map" else "خريطة العالم التفاعلية رباعية الأبعاد",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )

            // Animated tactical arcs, 4D tension projection rings & war lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pStart = Offset(playerNation.mapX * size.width, playerNation.mapY * size.height)

                nations.forEach { target ->
                    if (target.id == playerNation.id) return@forEach
                    val pEnd = Offset(target.mapX * size.width, target.mapY * size.height)

                    val isWar = target.id in activeWars
                    val isAlly = target.id in activeAllies
                    val isTrade = target.id in activeTrade

                    if (isWar || isAlly || isTrade) {
                        val arcColor = when {
                            isWar -> crimson
                            isAlly -> emerald
                            else -> cyan
                        }
                        val mid = Offset(
                            x = (pStart.x + pEnd.x) * 0.5f,
                            y = (pStart.y + pEnd.y) * 0.5f - (32f + timelineOffsetDays * 1.5f),
                        )
                        val path = Path().apply {
                            moveTo(pStart.x, pStart.y)
                            quadraticTo(mid.x, mid.y, pEnd.x, pEnd.y)
                        }
                        drawPath(
                            path = path,
                            color = arcColor.copy(alpha = 0.72f),
                            style = Stroke(
                                width = if (isWar) 3.5f else 2.5f,
                                pathEffect = if (isWar) PathEffect.dashPathEffect(floatArrayOf(12f, 8f), phase = -pulse * 40f) else null,
                            ),
                        )
                    }

                    // Crisis / 4D tension pulse halo
                    if (isWar || target.defaultStatus == RelationStatus.TENSE || (timelineOffsetDays > 15 && target.nuclearCapable)) {
                        drawCircle(
                            color = crimson.copy(alpha = 0.25f * pulse),
                            radius = (18f + timelineOffsetDays * 0.6f) * (0.7f + 0.5f * pulse),
                            center = pEnd,
                        )
                    }
                }

                // Player sovereign aura
                drawCircle(
                    color = gold.copy(alpha = 0.22f + 0.16f * pulse),
                    radius = 28f * (0.9f + 0.25f * pulse),
                    center = pStart,
                )
            }

            // Tappable nation pins (48dp touch target)
            nations.forEach { nation ->
                val isPlayer = nation.id == playerNation.id
                val isWar = nation.id in activeWars
                val isAlly = nation.id in activeAllies
                val ringColor = when {
                    isPlayer -> gold
                    isWar -> crimson
                    isAlly -> emerald
                    nation.defaultStatus == RelationStatus.TENSE -> Color(0xFFF59E0B)
                    else -> cyan
                }
                val xPx = (nation.mapX * widthPx).roundToInt()
                val yPx = (nation.mapY * heightPx).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx - with(density) { 24.dp.roundToPx() }, yPx - with(density) { 24.dp.roundToPx() }) }
                        .size(48.dp)
                        .clickable { onNationClick(nation) },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = Color(0xEE0F172A),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(2.dp, ringColor),
                        modifier = Modifier.size(if (isPlayer) 32.dp else 26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = nation.flagEmoji,
                                fontSize = if (isPlayer) 15.sp else 12.sp,
                            )
                        }
                    }
                }
            }
        }

        // Overlay 4D indicator pill
        Surface(
            color = Color(0xCC0F172A),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Text(
                text = if (language == "en") "4D Horizon: +${timelineOffsetDays}d" else "الأفق 4D: +$timelineOffsetDays يوم",
                style = MaterialTheme.typography.labelSmall,
                color = gold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
