package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.NationState
import com.example.data.RelationStatus
import com.example.data.Treaty
import com.example.data.TreatyType
import com.example.data.WorldCatalog
import com.example.data.WorldNation
import com.example.ui.components.InteractiveWorldMap4D
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldMapScreen(
    playerNation: NationState,
    treaties: List<Treaty>,
    language: String,
    onChatWithNation: (WorldNation) -> Unit,
    onDiplomaticAction: (WorldNation, TreatyType) -> Unit,
    onAnalyzeNationCrisis: (WorldNation) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    var horizonDays by remember { mutableFloatStateOf(0f) }
    var selectedNation by remember { mutableStateOf<WorldNation?>(null) }

    val activeWars = remember(treaties) {
        treaties.filter { it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }.map { it.nationId }.toSet()
    }
    val activeAllies = remember(treaties) {
        treaties.filter { it.treatyType == TreatyType.ALLIANCE.name && it.status == "ACTIVE" }.map { it.nationId }.toSet()
    }

    val filteredNations = remember(searchQuery, filterMode, activeWars, activeAllies) {
        WorldCatalog.nations.filter { n ->
            val matchQuery = searchQuery.isBlank() ||
                n.nameAr.contains(searchQuery, ignoreCase = true) ||
                n.nameEn.contains(searchQuery, ignoreCase = true) ||
                n.regionAr.contains(searchQuery, ignoreCase = true)
            val matchFilter = when (filterMode) {
                "WAR" -> n.id in activeWars || n.defaultStatus == RelationStatus.WAR
                "ALLY" -> n.id in activeAllies || n.defaultStatus == RelationStatus.ALLY
                "CRISIS" -> n.activeCrisisAr != null
                "NUCLEAR" -> n.nuclearCapable
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = tr("الخريطة العالمية رباعية الأبعاد", "4D Geopolitical World Map", language),
                subtitle = tr("اسحب وكبّر للتحرك • اضغط على أي دولة للتفاعل", "Pinch & pan • Tap any nation to interact", language),
            )
        }

        item {
            InteractiveWorldMap4D(
                playerNationId = playerNation.nationId,
                nations = filteredNations.ifEmpty { WorldCatalog.nations },
                treaties = treaties,
                timelineOffsetDays = horizonDays.toInt(),
                language = language,
                onNationClick = { selectedNation = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .testTag("world_map_canvas"),
            )
        }

        // 4D Timeline Slider
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = tr("البُعد الرابع: محاكاة التوترات المستقبلية", "4th Dimension: Tension Forecast", language),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "+${horizonDays.toInt()} ${tr("يوم", "d", language)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = horizonDays,
                        onValueChange = { horizonDays = it },
                        valueRange = 0f..30f,
                        steps = 5,
                        modifier = Modifier.testTag("map_4d_slider"),
                    )
                }
            }
        }

        // Search & Filter chips
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(tr("ابحث عن دولة أو منطقة...", "Search nations or regions...", language)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("مسح", "Clear", language))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    "ALL" to tr("الكل", "All", language),
                    "WAR" to tr("حروب", "Wars", language),
                    "ALLY" to tr("حلفاء", "Allies", language),
                    "CRISIS" to tr("أزمات", "Crises", language),
                    "NUCLEAR" to tr("قوى نووية", "Nuclear", language),
                )
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) },
                    )
                }
            }
        }

        items(filteredNations, key = { it.id }) { nation ->
            val isWar = nation.id in activeWars
            val isAlly = nation.id in activeAllies
            val badgeColor = when {
                isWar -> MaterialTheme.colorScheme.error
                isAlly -> MaterialTheme.colorScheme.tertiary
                nation.defaultStatus == RelationStatus.TENSE -> Color(0xFFF59E0B)
                else -> MaterialTheme.colorScheme.secondary
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedNation = nation },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(nation.flagEmoji, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (language == "en") nation.nameEn else nation.nameAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (language == "en") nation.leaderEn else nation.leaderAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val crisis = if (language == "en") nation.activeCrisisEn else nation.activeCrisisAr
                            if (!crisis.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(crisis, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }
                    Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = when {
                                isWar -> tr("حرب", "War", language)
                                isAlly -> tr("حليف", "Ally", language)
                                else -> "${nation.militaryPower}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }

    selectedNation?.let { target ->
        val isAtWar = target.id in activeWars
        ModalBottomSheet(onDismissRequest = { selectedNation = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(target.flagEmoji, style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (language == "en") target.nameEn else target.nameAr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${if (language == "en") target.leaderEn else target.leaderAr} • ${if (language == "en") target.regionEn else target.regionAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip("${tr("خزينة", "GDP", language)} ${target.defaultTreasury.toInt()}B")
                    InfoChip("${tr("جيش", "Mil", language)} ${target.militaryPower}")
                    if (target.nuclearCapable) InfoChip(tr("نووي", "Nuclear", language))
                }
                val crisis = if (language == "en") target.activeCrisisEn else target.activeCrisisAr
                if (!crisis.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${tr("الأزمة الحالية:", "Current Crisis:", language)} $crisis",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                // Actions grid
                Button(
                    onClick = {
                        selectedNation = null
                        onChatWithNation(target)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("dossier_chat_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Forum, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("تحدث مع الرئيس والتفاوض", "Chat & Negotiate with Leader", language))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDiplomaticAction(target, TreatyType.MILITARY_AID)
                            selectedNation = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.MilitaryTech, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("إرسال جنود", "Send Troops", language), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDiplomaticAction(target, TreatyType.FINANCIAL_AID)
                            selectedNation = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Payments, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("دعم مالي", "Send Aid", language), maxLines = 1)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDiplomaticAction(target, TreatyType.TRADE)
                            selectedNation = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("تجارة", "Trade", language))
                    }
                    OutlinedButton(
                        onClick = {
                            onDiplomaticAction(target, TreatyType.ALLIANCE)
                            selectedNation = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Handshake, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("تحالف", "Alliance", language))
                    }
                }

                if (isAtWar) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onDiplomaticAction(target, TreatyType.PEACE)
                                selectedNation = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(tr("معاهدة سلام", "Peace Treaty", language))
                        }
                        Button(
                            onClick = {
                                onDiplomaticAction(target, TreatyType.PARTITION)
                                selectedNation = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(tr("تقسيم وغنائم", "Partition Spoils", language))
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            onDiplomaticAction(target, TreatyType.WAR)
                            selectedNation = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(tr("إعلان الحرب / الانضمام للصراع", "Declare / Join War", language))
                    }
                }

                OutlinedButton(
                    onClick = {
                        selectedNation = null
                        onAnalyzeNationCrisis(target)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("تحليل استراتيجي معمق لهذه الأزمة", "Deep High-Thinking Analysis", language))
                }
            }
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
