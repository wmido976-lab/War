package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiEngineRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

data class DailyEventDraft(
    val title: String,
    val summary: String,
    val category: EventCategory,
    val severity: EventSeverity,
    val targetNationId: String?,
    val treasuryDelta: Double,
    val happinessDelta: Long,
    val stabilityDelta: Long,
)

class AiEngineRepository {
    private val dailyBriefingSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short headline for today's global/national event"),
            "summary" to Schema.string(description = "2-3 sentence realistic diplomatic/economic/military briefing"),
            "category" to Schema.enumeration(
                values = listOf("WAR", "CRISIS", "UN", "ECONOMY", "DIPLOMACY", "TECH", "CITIZENS"),
                description = "Event category"
            ),
            "severity" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                description = "Event severity"
            ),
            "targetNationId" to Schema.string(
                description = "One of: egypt, saudi, uae, morocco, turkey, usa, france, germany, russia, china, india, brazil, ironia, japan",
                nullable = true,
            ),
            "treasuryDelta" to Schema.double(description = "Treasury impact in billions, between -15.0 and +20.0"),
            "happinessDelta" to Schema.integer(description = "Citizen happiness delta between -6 and +6"),
            "stabilityDelta" to Schema.integer(description = "Stability delta between -5 and +5"),
        ),
        optionalProperties = listOf("targetNationId"),
    )

    private fun dailyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dailyBriefingSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDailyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = dailyConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackDailyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = dailyConfig(ThinkingLevel.MINIMAL),
        )
    }

    private val highThinkingAnalysisModel by lazy {
        // High thinking mode: no maxOutputTokens cap so full deep strategic reasoning completes.
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
        )
    }

    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MEDIUM
                }
            },
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateDailyBriefing(
        nation: NationState,
        activeWars: Int,
        activeAllies: Int,
        language: String,
    ): DailyEventDraft {
        val langLabel = if (language == "en") "English" else "Arabic"
        val prompt = """
            You are the geopolitical simulation engine for the grand strategy game Siyada.
            Respond strictly in $langLabel.
            Current day: ${nation.day + 1}.
            Player country: ${nation.countryNameAr} (${nation.countryNameEn}).
            Treasury: ${nation.treasury}B, GDP growth: ${nation.gdpGrowth}%,
            Happiness: ${nation.happiness}/100, Education: ${nation.educationIndex}/100,
            Stability: ${nation.stability}/100, Military power: ${nation.militaryPower},
            Nuclear warheads: ${nation.nuclearWarheads}, Active wars: $activeWars, Allies: $activeAllies.
            Generate ONE fresh, dramatic, realistic daily event (UN news, crisis, economic shift, citizen mood, tech breakthrough, or military tension).
        """.trimIndent()

        val rawJson = runWithFallback(primaryDailyModel, fallbackDailyModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("Empty AI response for daily briefing.")
        val json = JSONObject(rawJson)
        return DailyEventDraft(
            title = json.optString("title", if (language == "en") "Global Summit Alert" else "تطور دبلوماسي عالمي"),
            summary = json.optString("summary", ""),
            category = EventCategory.fromRaw(json.optString("category", "UN")),
            severity = EventSeverity.fromRaw(json.optString("severity", "MEDIUM")),
            targetNationId = json.optString("targetNationId").takeIf { it.isNotBlank() && it != "null" },
            treasuryDelta = json.optDouble("treasuryDelta", 1.5).coerceIn(-15.0, 20.0),
            happinessDelta = json.optLong("happinessDelta", 1L).coerceIn(-6L, 6L),
            stabilityDelta = json.optLong("stabilityDelta", 0L).coerceIn(-5L, 5L),
        )
    }

    suspend fun sendDiplomaticChatStream(
        contact: DiplomacyContact,
        nation: NationState,
        historyMessages: List<DiplomacyMessage>,
        userMessage: String,
        language: String,
        onChunk: (String) -> Unit,
    ): String {
        val langLabel = if (language == "en") "English" else "Arabic"
        val systemPrompt = when (contact.role) {
            ContactRole.PRIME_MINISTER ->
                "You are ${contact.nameAr} (${contact.nameEn}), the loyal, pragmatic Prime Minister of ${nation.countryNameAr} (${nation.countryNameEn}). Advise the player on economy, education, universities, factories, taxes, and internal stability like a sharp real human leader. Respond concisely in $langLabel."
            ContactRole.PRESIDENT ->
                "You are ${contact.nameAr} (${contact.nameEn}), the ${contact.titleAr} (${contact.titleEn}). Negotiate treaties, peace, war partitions, arms trade, alliances, and aid with the player who leads ${nation.countryNameAr} (${nation.countryNameEn}). Speak firmly and diplomatically in $langLabel like a realistic head of state."
            ContactRole.UN_ENVOY ->
                "You are ${contact.nameAr} (${contact.nameEn}), UN Special Envoy monitoring global conflicts, nuclear proliferation, sanctions, and humanitarian corridors. Respond formally and insightfully in $langLabel."
            ContactRole.CITIZEN ->
                "You are ${contact.nameAr} (${contact.nameEn}), representing everyday citizens of ${nation.countryNameAr} (${nation.countryNameEn}). Reflect the real public mood (happiness=${nation.happiness}/100, education=${nation.educationIndex}/100, tax=${nation.taxRate}%). Speak naturally with emotion in $langLabel."
            ContactRole.SUPPORT ->
                "You are the 24/7 in-game strategic guide and technical support advisor for Siyada strategy game. Help the player clearly understand game systems (map, diplomacy, factories, treaties, cloud sync, offline mode, settings) in $langLabel."
        } + "\nCurrent state: Day ${nation.day}, Treasury ${nation.treasury}B, Military ${nation.militaryPower}, Soldiers ${nation.soldiers}, Nuclear ${nation.nuclearWarheads}, Tech Level ${nation.techLevel}."

        val primary = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory = historyMessages.takeLast(14).map { msg ->
            content(if (msg.sender == "AI") "model" else "user") { text(msg.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun runDeepCrisisAnalysisStream(
        scenario: String,
        nation: NationState,
        language: String,
        onChunk: (String) -> Unit,
    ): String {
        val langLabel = if (language == "en") "English" else "Arabic"
        val prompt = """
            Conduct a DEEP, structured geopolitical & strategic crisis analysis using thorough reasoning.
            Respond strictly in $langLabel with clear sections:
            1) Situation & Root Causes
            2) Military & Economic Risk Assessment
            3) Diplomatic & Treaty Options (including UN impact)
            4) Recommended Action Plan (short-term & long-term)

            Player Nation: ${nation.countryNameAr} (${nation.countryNameEn}) — Day ${nation.day}
            Treasury: ${nation.treasury}B | GDP Growth: ${nation.gdpGrowth}% | Happiness: ${nation.happiness}/100
            Stability: ${nation.stability}/100 | Education: ${nation.educationIndex}/100 | Tech: Lv.${nation.techLevel}
            Soldiers: ${nation.soldiers} | Military Power: ${nation.militaryPower} | Nuclear Warheads: ${nation.nuclearWarheads}

            Crisis / Question:
            $scenario
        """.trimIndent()

        return try {
            withTimeout(45_000L) {
                val accumulated = StringBuilder()
                highThinkingAnalysisModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "High-thinking analysis timed out; trying fallback", e)
            withTimeout(30_000L) {
                val accumulated = StringBuilder()
                fallbackAnalysisModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        }
    }

    suspend fun generateSovereignImage(
        prompt: String,
        resolution: ImageResolutionOption,
        aspectRatio: AspectRatio,
    ): Bitmap? {
        val imageSize = when (resolution) {
            ImageResolutionOption.SIZE_1K -> ImageSize.SIZE_1K
            ImageResolutionOption.SIZE_2K -> ImageSize.SIZE_2K
            ImageResolutionOption.SIZE_4K -> ImageSize.SIZE_4K
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio)
                .setImageSize(imageSize)
                .build()
        }
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config,
        )
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }
}
