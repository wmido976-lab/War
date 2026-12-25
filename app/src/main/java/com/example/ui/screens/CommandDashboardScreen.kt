package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.tr
import com.example.data.AiStreamState
import com.example.data.EventCategory
import com.example.data.EventSeverity
import com.example.data.NationState
import com.example.data.Treaty
import com.example.data.TreatyType
import com.example.data.WorldCatalog
import com.example.data.WorldEvent
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SovereignImage
import com.example.ui.components.SyncStatusBadge
import java.util.Locale

@Composable
fun CommandDashboardScreen(
    nation: NationState,
    events: List<WorldEvent>,
    treaties: List<Treaty>,
    dailyAiState: AiStreamState,
    isOnline: Boolean,
    language: String,
    onAdvanceDay: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenCountryPicker: () -> Unit,
    onOpenEvent: (WorldEvent) -> Unit,
) {
    val activeWars = treaties.count { it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }
    val activeAllies = treaties.count { it.treatyType == TreatyType.ALLIANCE.name && it.status == "ACTIVE" }
    val unreadCount = events.count { !it.readFlag }
    val nationTemplate = WorldCatalog.nationById(nation.nationId)
    val countryName = if (language == "en") nation.countryNameEn else nation.countryNameAr

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Sovereign Command Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onOpenCountryPicker() }
                    .testTag("dashboard_hero_card"),
            ) {
                SovereignImage(
                    resId = R.drawable.img_command_banner,
                    contentDescription = tr("غرفة القيادة الاستراتيجية", "Strategic Command Room", language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x66070B14), Color(0xBB070B14), Color(0xEE070B14))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color(0xCC0F172A),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "${tr("اليوم", "Day", language)} ${nation.day}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    SyncStatusBadge(isOnline = isOnline, language = language)
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                ) {
                    Text(
                        text = "${nationTemplate.flagEmoji} $countryName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${nation.leaderTitle} • ${nation.leaderName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniStatusTag(
                            label = "${tr("حروب", "Wars", language)}: $activeWars",
                            color = if (activeWars > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        )
                        MiniStatusTag(
                            label = "${tr("حلفاء", "Allies", language)}: $activeAllies",
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        MiniStatusTag(
                            label = "${tr("نووي", "Nukes", language)}: ${nation.nuclearWarheads}",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Primary Action: Advance Day + AI Briefing
        item {
            Button(
                onClick = onAdvanceDay,
                enabled = dailyAiState !is AiStreamState.Loading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("advance_day_button"),
            ) {
                if (dailyAiState is AiStreamState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(tr("جارٍ محاكاة اليوم الجديد بالذكاء الاصطناعي...", "Simulating next day with AI...", language))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("اليوم التالي • تقرير عالمي ذكي", "Next Day • AI World Briefing", language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (dailyAiState is AiStreamState.Error) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = dailyAiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        // KPI Grid (2 x 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        icon = Icons.Rounded.AccountBalance,
                        label = tr("الخزينة", "Treasury", language),
                        value = "${String.format(Locale.US, "%.1f", nation.treasury)}B",
                        sublabel = "${if (nation.gdpGrowth >= 0) "+" else ""}${String.format(Locale.US, "%.1f", nation.gdpGrowth)}% ${tr("نمو", "GDP", language)}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        icon = Icons.Rounded.MilitaryTech,
                        label = tr("القوة العسكرية", "Military", language),
                        value = "${nation.militaryPower}",
                        sublabel = "${nation.soldiers / 1000}K ${tr("جندي", "troops", language)}",
                        accent = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        icon = Icons.Rounded.Mood,
                        label = tr("رضا المواطنين", "Citizens", language),
                        value = "${nation.happiness}%",
                        sublabel = "${tr("الاستقرار", "Stability", language)} ${nation.stability}%",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        icon = Icons.Rounded.School,
                        label = tr("التعليم والتقنية", "Edu & Tech", language),
                        value = "${nation.educationIndex}%",
                        sublabel = "Tech Lv.${nation.techLevel} • ${nation.universities} ${tr("جامعة", "Univ.", language)}",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Quick Actions Horizontal Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Public,
                    label = tr("خريطة 4D", "4D Map", language),
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.testTag("quick_map_btn"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Forum,
                    label = tr("تحدث مع الرؤساء", "Talk to Leaders", language),
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.testTag("quick_chat_btn"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Factory,
                    label = tr("بناء المصانع", "Factories", language),
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.testTag("quick_factory_btn"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Psychology,
                    label = tr("تحليل عميق", "Deep Analysis", language),
                    onClick = { onNavigateTab(4) },
                    modifier = Modifier.testTag("quick_analysis_btn"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Shield,
                    label = tr("تغيير الدولة", "Switch Nation", language),
                    onClick = onOpenCountryPicker,
                    modifier = Modifier.testTag("quick_nation_btn"),
                )
            }
        }

        // Live UN News & World Bulletins
        item {
            SectionHeader(
                title = tr("أخبار الأمم المتحدة والأزمات", "UN News & Global Crises", language),
                subtitle = if (unreadCount > 0) {
                    tr("$unreadCount إشعار غير مقروء", "$unreadCount unread alerts", language)
                } else {
                    tr("جميع التنبيهات مقروءة", "All alerts read", language)
                },
                trailing = {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onNavigateTab(4) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("الكل", "All", language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                },
            )
        }

        items(events.take(5), key = { it.id.ifBlank { "${it.day}_${it.title}" } }) { event ->
            EventBulletinCard(
                event = event,
                language = language,
                onClick = { onOpenEvent(event) },
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MiniStatusTag(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun EventBulletinCard(
    event: WorldEvent,
    language: String,
    onClick: () -> Unit,
) {
    val severity = EventSeverity.fromRaw(event.severity)
    val category = EventCategory.fromRaw(event.category)
    val badgeColor = when (severity) {
        EventSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        EventSeverity.HIGH -> Color(0xFFF59E0B)
        EventSeverity.MEDIUM -> MaterialTheme.colorScheme.secondary
        EventSeverity.LOW -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (!event.readFlag) badgeColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = if (language == "en") category.labelEn else category.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "${tr("اليوم", "Day", language)} ${event.day}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = event.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
