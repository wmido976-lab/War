package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.WorldCatalog
import com.example.data.WorldNation

@Composable
fun CountryPickerDialog(
    currentNationId: String,
    language: String,
    onDismiss: () -> Unit,
    onConfirm: (WorldNation, String?, String?, String?) -> Unit,
) {
    var selected by remember { mutableStateOf(WorldCatalog.nationById(currentNationId)) }
    var customName by remember { mutableStateOf("") }
    var customLeader by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr("اختر دولتك أو أنشئ دولة مخصصة", "Choose or Create Your Nation", language),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    placeholder = { Text(tr("اسم دولة مخصصة (اختياري)", "Custom nation name (optional)", language)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customLeader,
                    onValueChange = { customLeader = it },
                    placeholder = { Text(tr("اسم القائد / الرئيس (اختياري)", "Leader name (optional)", language)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(WorldCatalog.nations, key = { it.id }) { nation ->
                        val isSel = nation.id == selected.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { selected = nation },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(nation.flagEmoji, style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (language == "en") nation.nameEn else nation.nameAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${tr("الخزينة", "GDP", language)} ${nation.defaultTreasury.toInt()}B • ${tr("الجيش", "Mil", language)} ${nation.militaryPower}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cName = customName.trim().takeIf { it.isNotEmpty() }
                onConfirm(selected, cName, cName, customLeader.trim().takeIf { it.isNotEmpty() })
                onDismiss()
            }) {
                Text(tr("تولي القيادة", "Start Leading", language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إلغاء", "Cancel", language))
            }
        },
    )
}
