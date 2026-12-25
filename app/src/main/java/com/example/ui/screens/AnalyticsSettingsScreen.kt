package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.AiStreamState
import com.example.data.EventCategory
import com.example.data.NationState
import com.example.data.WorldEvent
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.GlobalRankingBars
import com.example.ui.components.PowerTrendChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusBadge

@Composable
fun AnalyticsSettingsScreen(
    nation: NationState,
    events: List<WorldEvent>,
    deepAnalysisState: AiStreamState,
    isOnline: Boolean,
    language: String,
    darkTheme: Boolean,
    largeText: Boolean,
    userEmail: String?,
    isGuestMode: Boolean,
    onRunDeepAnalysis: (String) -> Unit,
    onOpenEvent: (WorldEvent) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleLargeText: (Boolean) -> Unit,
    onForceSync: () -> Unit,
    onOpenCountryPicker: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    var analysisPrompt by remember { mutableStateOf("") }
    var eventSearch by remember { mutableStateOf("") }
    var eventCategoryFilter by remember { mutableStateOf("ALL") }

    val filteredEvents = remember(events, eventSearch, eventCategoryFilter) {
        events.filter { evt ->
            val matchText = eventSearch.isBlank() ||
                evt.title.contains(eventSearch, ignoreCase = true) ||
                evt.summary.contains(eventSearch, ignoreCase = true)
            val matchCat = eventCategoryFilter == "ALL" || evt.category == eventCategoryFilter
            matchText && matchCat
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = tr("التقارير والتحليلات الذكية", "Analytics & Deep Intelligence", language),
                subtitle = tr("إحصائيات الأداء، التفكير العميق، الإشعارات، والإعدادات", "Metrics, high-thinking AI analysis, alerts & settings", language),
            )
        }

        // Native Canvas Charts
        item { PowerTrendChart(nation = nation, language = language) }
        item { AllocationDonutChart(nation = nation, language = language) }
        item { GlobalRankingBars(nation = nation, language = language) }

        // Deep Strategic Crisis Analysis (High Thinking Mode)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Psychology, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr("التحليل العميق للأزمات (تفكير عالٍ)", "Deep Crisis Analysis (High Thinking)", language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = tr("استدلال جيوستراتيجي متعدد الخطوات للأزمات المعقدة", "Multi-step geopolitical reasoning for complex crises", language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = analysisPrompt,
                        onValueChange = { analysisPrompt = it },
                        placeholder = { Text(tr("اكتب الأزمة أو السؤال الاستراتيجي للتحليل...", "Describe the crisis or strategic dilemma...", language)) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("deep_analysis_input"),
                    )

                    Button(
                        onClick = {
                            if (analysisPrompt.isNotBlank()) onRunDeepAnalysis(analysisPrompt)
                        },
                        enabled = deepAnalysisState !is AiStreamState.Loading && analysisPrompt.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("deep_analysis_run_btn"),
                    ) {
                        if (deepAnalysisState is AiStreamState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(tr("جارٍ التفكير والتحليل العميق...", "Thinking deeply...", language))
                        } else {
                            Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("تشغيل التحليل العميق", "Run Deep Analysis", language))
                        }
                    }

                    when (deepAnalysisState) {
                        is AiStreamState.Streaming -> Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(deepAnalysisState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                        is AiStreamState.Success -> Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(deepAnalysisState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                        is AiStreamState.Error -> Text(
                            deepAnalysisState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        else -> Unit
                    }
                }
            }
        }

        // Notifications & Alerts Center with Advanced Search & Filter
        item {
            SectionHeader(
                title = tr("مركز الإشعارات والبحث المتقدم", "Alerts Center & Advanced Filter", language),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = eventSearch,
                onValueChange = { eventSearch = it },
                placeholder = { Text(tr("ابحث في الأحداث والتنبيهات...", "Search events & alerts...", language)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = eventCategoryFilter == "ALL",
                    onClick = { eventCategoryFilter = "ALL" },
                    label = { Text(tr("الكل", "All", language)) },
                )
                EventCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = eventCategoryFilter == cat.name,
                        onClick = { eventCategoryFilter = cat.name },
                        label = { Text(if (language == "en") cat.labelEn else cat.labelAr) },
                    )
                }
            }
        }

        items(filteredEvents.take(8), key = { it.id.ifBlank { "${it.day}_${it.title}" } }) { evt ->
            EventBulletinCard(event = evt, language = language, onClick = { onOpenEvent(evt) })
        }

        // Account, Sync, Language, Theme, Accessibility & Support
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = tr("الحساب والمزامنة السحابية", "Account & Cloud Sync", language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isGuestMode) {
                                    tr("وضع الضيف — حفظ محلي على الجهاز", "Guest mode — saved locally on device", language)
                                } else {
                                    userEmail ?: tr("مستخدم مسجّل", "Signed-in Leader", language)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SyncStatusBadge(isOnline = isOnline && !isGuestMode, language = language)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onForceSync, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGuestMode) tr("حفظ محلي", "Save Local", language) else tr("مزامنة الآن", "Sync Now", language))
                        }
                        OutlinedButton(onClick = onOpenCountryPicker, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("الدول", "Nations", language))
                        }
                    }

                    SettingsToggleRow(
                        icon = Icons.Rounded.Language,
                        title = tr("اللغة / Language", "Language / اللغة", language),
                        subtitle = if (language == "en") "English (LTR)" else "العربية (RTL)",
                        trailing = {
                            OutlinedButton(onClick = onToggleLanguage, shape = RoundedCornerShape(10.dp)) {
                                Text(if (language == "en") "العربية" else "EN")
                            }
                        },
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.DarkMode,
                        title = tr("الوضع الليلي", "Dark Mode", language),
                        subtitle = tr("راحة العين أثناء اللعب", "Eye comfort display", language),
                        trailing = {
                            Switch(checked = darkTheme, onCheckedChange = onToggleDarkTheme)
                        },
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = tr("دعم إمكانية الوصول (خط كبير)", "Accessibility Large Text", language),
                        subtitle = tr("تكبير النصوص لسهولة القراءة", "Enlarge text across all screens", language),
                        trailing = {
                            Switch(checked = largeText, onCheckedChange = onToggleLargeText)
                        },
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSupportChat,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(tr("دعم فني 24/7", "24/7 Support", language))
                        }
                        if (isGuestMode) {
                            Button(
                                onClick = onSignIn,
                                modifier = Modifier.weight(1f).testTag("settings_sign_in_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(tr("ربط Google", "Sign in", language))
                            }
                        } else {
                            Button(
                                onClick = onSignOut,
                                modifier = Modifier.weight(1f).testTag("sign_out_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("خروج", "Sign Out", language))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}
