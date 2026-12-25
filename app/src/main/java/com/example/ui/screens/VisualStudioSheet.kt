package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.ImageResolutionOption
import com.example.data.StudioPreset
import com.example.ui.ImageGenState
import com.google.firebase.ai.type.AspectRatio

@Composable
fun VisualStudioCard(
    imageGenState: ImageGenState,
    language: String,
    onGenerate: (String, StudioPreset, ImageResolutionOption, AspectRatio) -> Unit,
) {
    var selectedPreset by remember { mutableStateOf(StudioPreset.FLAG) }
    var selectedRes by remember { mutableStateOf(ImageResolutionOption.SIZE_1K) }
    var customSubject by remember { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = tr("استوديو التصميم السيادي بالذكاء الاصطناعي", "AI Sovereign Visual Studio", language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = tr("توليد الأعلام والشعارات والمدن بدقة 1K / 2K / 4K", "Generate flags, emblems & cities in 1K / 2K / 4K", language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Preset chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                StudioPreset.entries.take(2).forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(if (language == "en") preset.labelEn else preset.labelAr) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                StudioPreset.entries.drop(2).forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(if (language == "en") preset.labelEn else preset.labelAr) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Resolution Selector (1K / 2K / 4K)
            Text(
                text = tr("دقة الصورة المطلوبة:", "Output Resolution:", language),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageResolutionOption.entries.forEach { res ->
                    FilterChip(
                        selected = selectedRes == res,
                        onClick = { selectedRes = res },
                        label = { Text(res.label, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("studio_res_${res.label}"),
                    )
                }
            }

            OutlinedTextField(
                value = customSubject,
                onValueChange = { customSubject = it },
                placeholder = { Text(tr("وصف إضافي (مثال: ألوان ذهبية وزرقاء مع صقر)...", "Optional details (e.g. gold & navy falcon)...", language)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val ratio = if (selectedPreset == StudioPreset.CAPITAL || selectedPreset == StudioPreset.DEFENSE) {
                        AspectRatio.LANDSCAPE_16x9
                    } else {
                        AspectRatio.SQUARE_1x1
                    }
                    onGenerate(customSubject, selectedPreset, selectedRes, ratio)
                },
                enabled = imageGenState !is ImageGenState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("studio_generate_btn"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("توليد الصورة (${selectedRes.label})", "Generate Image (${selectedRes.label})", language))
            }

            when (imageGenState) {
                is ImageGenState.Loading -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tr("جارٍ التوليد... (قد يستغرق 30-60 ثانية)", "Generating image (may take 30-60s)...", language),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                is ImageGenState.Success -> {
                    Image(
                        bitmap = imageGenState.bitmap.asImageBitmap(),
                        contentDescription = tr("صورة مولدة بالذكاء الاصطناعي", "AI generated sovereign asset", language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Text(
                        text = "${tr("الدقة:", "Resolution:", language)} ${imageGenState.resolution.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                is ImageGenState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = imageGenState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                is ImageGenState.Idle -> Unit
            }
        }
    }
}
