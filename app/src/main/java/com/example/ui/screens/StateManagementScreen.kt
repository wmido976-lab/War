package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.FactoryType
import com.example.data.ImageResolutionOption
import com.example.data.NationState
import com.example.data.StudioPreset
import com.example.data.TradeGood
import com.example.data.Treaty
import com.example.data.TreatyType
import com.example.data.WorldCatalog
import com.example.ui.ImageGenState
import com.google.firebase.ai.type.AspectRatio
import java.util.Locale

@Composable
fun StateManagementScreen(
    nation: NationState,
    treaties: List<Treaty>,
    imageGenState: ImageGenState,
    language: String,
    onBuildFactory: (FactoryType) -> Unit,
    onTrade: (TradeGood, Boolean) -> Unit,
    onRecruit: (Long, Double) -> Unit,
    onBuildUniversity: () -> Unit,
    onResearchTech: () -> Unit,
    onTaxRateChange: (Long) -> Unit,
    onEndWarPartition: (Treaty, Boolean) -> Unit,
    onGenerateStudioImage: (String, StudioPreset, ImageResolutionOption, AspectRatio) -> Unit,
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("الاقتصاد", "Economy", language),
        tr("المصانع", "Factories", language),
        tr("الجيش", "Military", language),
        tr("التقنية والفن", "Tech & Art", language),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = subTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (subTab) {
                0 -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = tr("السياسة الضريبية والخزينة", "Fiscal Policy & Treasury", language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${tr("الرصيد المتاح:", "Treasury:", language)} ${String.format(Locale.US, "%.1f", nation.treasury)}B  •  ${tr("الضريبة:", "Tax:", language)} ${nation.taxRate}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Slider(
                                    value = nation.taxRate.toFloat(),
                                    onValueChange = { onTaxRateChange(it.toLong()) },
                                    valueRange = 5f..60f,
                                    modifier = Modifier.testTag("tax_rate_slider"),
                                )
                            }
                        }
                    }
                    items(TradeGood.entries) { good ->
                        val stock = when (good) {
                            TradeGood.CARS -> nation.carsStock
                            TradeGood.WEAPONS -> nation.weaponsStock
                            TradeGood.MISSILES -> nation.missilesStock
                        }
                        val price = good.unitPrice * good.batchQty
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (language == "en") good.titleEn else good.titleAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${tr("المخزون:", "Stock:", language)} $stock",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onTrade(good, true) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("${tr("شراء", "Buy", language)} (${String.format(Locale.US, "%.1f", price)}B)")
                                    }
                                    Button(
                                        onClick = { onTrade(good, false) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("${tr("تصدير", "Sell", language)} (+${String.format(Locale.US, "%.1f", price)}B)")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(FactoryType.entries) { factory ->
                        val count = when (factory) {
                            FactoryType.CARS -> nation.factoriesCars
                            FactoryType.WEAPONS -> nation.factoriesWeapons
                            FactoryType.MISSILES -> nation.factoriesMissiles
                            FactoryType.NUCLEAR -> nation.factoriesNuclear
                        }
                        val icon = when (factory) {
                            FactoryType.CARS -> Icons.Rounded.DirectionsCar
                            FactoryType.WEAPONS -> Icons.Rounded.Security
                            FactoryType.MISSILES -> Icons.Rounded.RocketLaunch
                            FactoryType.NUCLEAR -> Icons.Rounded.Warning
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (language == "en") factory.titleEn else factory.titleAr} ($count)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (language == "en") factory.descEn else factory.descAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = { onBuildFactory(factory) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("build_factory_${factory.name}"),
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                    Text("${factory.cost.toInt()}B")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MilitaryTech, null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = tr("القيادة العسكرية والتجنيد", "Armed Forces & Recruitment", language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "${tr("الجنود:", "Troops:", language)} ${nation.soldiers}  •  ${tr("الصواريخ:", "Missiles:", language)} ${nation.missilesStock}  •  ${tr("الرؤوس النووية:", "Warheads:", language)} ${nation.nuclearWarheads}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onRecruit(25000L, 10.0) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(tr("+25 ألف (10B)", "+25K (10B)", language))
                                    }
                                    Button(
                                        onClick = { onRecruit(100000L, 35.0) },
                                        modifier = Modifier.weight(1f).testTag("recruit_100k_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(tr("+100 ألف (35B)", "+100K (35B)", language))
                                    }
                                }
                            }
                        }
                    }

                    val activeWars = treaties.filter { it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }
                    item {
                        Text(
                            text = tr("غرفة العمليات والحروب النشطة", "Active Wars & Treaties", language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (activeWars.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tr("لا توجد حروب نشطة حالياً — يسود السلام حدود دولتك.", "No active wars — peace holds along your borders.", language),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    } else {
                        items(activeWars, key = { it.id.ifBlank { it.nationId } }) { war ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "⚔️ ${war.nationName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(war.terms, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onEndWarPartition(war, false) },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(tr("معاهدة سلام", "Peace", language))
                                        }
                                        Button(
                                            onClick = { onEndWarPartition(war, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(tr("تقسيم وغنائم", "Partition", language))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = tr("الجامعات والتطوير التكنولوجي", "Universities & R&D", language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${tr("مؤشر التعليم:", "Education:", language)} ${nation.educationIndex}%  •  ${tr("المستوى التقني:", "Tech Lv.", language)} ${nation.techLevel}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                LinearProgressIndicator(
                                    progress = { (nation.educationIndex / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onBuildUniversity,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.School, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("جامعة (15B)", "Univ. (15B)", language))
                                    }
                                    Button(
                                        onClick = onResearchTech,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.Science, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("أبحاث (22B)", "R&D (22B)", language))
                                    }
                                }
                            }
                        }
                    }
                    item {
                        VisualStudioCard(
                            imageGenState = imageGenState,
                            language = language,
                            onGenerate = onGenerateStudioImage,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
