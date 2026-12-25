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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.tr
import com.example.data.AiStreamState
import com.example.data.ContactRole
import com.example.data.DiplomacyContact
import com.example.data.DiplomacyMessage
import com.example.data.WorldCatalog
import com.example.ui.components.SovereignImage

@Composable
fun DiplomacyScreen(
    selectedContact: DiplomacyContact,
    allMessages: List<DiplomacyMessage>,
    chatAiState: AiStreamState,
    language: String,
    onSelectContact: (DiplomacyContact) -> Unit,
    onSendMessage: (String) -> Unit,
) {
    val contacts = remember { WorldCatalog.allContacts() }
    val threadMessages = remember(allMessages, selectedContact.id) {
        allMessages.filter { it.contactId == selectedContact.id }
    }
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(threadMessages.size, chatAiState) {
        if (threadMessages.isNotEmpty()) {
            listState.animateScrollToItem(threadMessages.size - 1)
        }
    }

    val quickPrompts = remember(selectedContact.role, language) {
        when (selectedContact.role) {
            ContactRole.PRIME_MINISTER -> listOf(
                tr("ما أولويات الاقتصاد اليوم؟", "What are today's economic priorities?", language),
                tr("كيف نرفع رضا المواطنين؟", "How can we boost citizen happiness?", language),
            )
            ContactRole.PRESIDENT -> listOf(
                tr("نقترح معاهدة سلام وتعاون تجاري", "We propose a peace & trade treaty", language),
                tr("هل تدعمنا عسكرياً أو تقسيم مناطق النفوذ؟", "Will you support us militarily or negotiate borders?", language),
            )
            ContactRole.UN_ENVOY -> listOf(
                tr("ما موقف الأمم المتحدة من النزاعات الحالية؟", "What is the UN stance on current conflicts?", language),
                tr("اطلب وساطة دولية لوقف الحرب", "Request international mediation", language),
            )
            ContactRole.CITIZEN -> listOf(
                tr("ما أهم مطالب الشارع حالياً؟", "What do citizens demand right now?", language),
                tr("كيف تقيّمون التعليم والخدمات؟", "How do you rate education & services?", language),
            )
            ContactRole.SUPPORT -> listOf(
                tr("كيف أستخدم الخريطة 4D والتحالفات؟", "How do I use the 4D map & alliances?", language),
                tr("هل تحفظ بياناتي بدون إنترنت؟", "Is my progress saved offline?", language),
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Summit Chamber Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        ) {
            SovereignImage(
                resId = R.drawable.img_diplomacy_hall,
                contentDescription = tr("قاعة القمة الدبلوماسية", "Diplomatic Summit Hall", language),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0x99070B14), Color(0xEE090E1A)))
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selectedContact.avatarEmoji, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == "en") selectedContact.nameEn else selectedContact.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (language == "en") selectedContact.titleEn else selectedContact.titleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(50)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Contact Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            contacts.forEach { contact ->
                val selected = contact.id == selectedContact.id
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.clickable { onSelectContact(contact) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(contact.avatarEmoji)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (language == "en") contact.titleEn else contact.titleAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        // Chat Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (threadMessages.isEmpty() && chatAiState is AiStreamState.Idle) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(selectedContact.avatarEmoji, style = MaterialTheme.typography.displayLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr(
                                    "ابدأ الحوار المباشر مع ${selectedContact.nameAr}",
                                    "Start negotiating directly with ${selectedContact.nameEn}",
                                    language,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = tr(
                                    "يستجيب كل رئيس ومواطن بناءً على حالة دولتك الحالية.",
                                    "Every leader and citizen reacts dynamically to your nation's current state.",
                                    language,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(threadMessages, key = { it.id.ifBlank { "${it.day}_${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.sender == "USER"
                MessageBubble(text = msg.text, isUser = isUser, day = msg.day, language = language)
            }

            when (chatAiState) {
                is AiStreamState.Loading -> item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("جارٍ صياغة الرد الدبلوماسي...", "Drafting diplomatic response...", language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is AiStreamState.Streaming -> item {
                    MessageBubble(text = chatAiState.text, isUser = false, day = null, language = language)
                }
                is AiStreamState.Error -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = chatAiState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                else -> Unit
            }
        }

        // Quick Proposals
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPrompts.forEach { q ->
                SuggestionChip(
                    onClick = { onSendMessage(q) },
                    label = { Text(q, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        // Message Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(tr("اكتب رسالتك أو مقترح الاتفاقية...", "Write your message or treaty proposal...", language)) },
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("diplomacy_chat_input"),
            )
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(48.dp),
            ) {
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && chatAiState !is AiStreamState.Loading) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier.testTag("diplomacy_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = tr("إرسال", "Send", language),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    text: String,
    isUser: Boolean,
    day: Long?,
    language: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp,
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                if (day != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${tr("اليوم", "Day", language)} $day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
