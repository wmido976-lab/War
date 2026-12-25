package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GamePreferences
import com.example.data.AiEngineRepository
import com.example.data.AiStreamState
import com.example.data.ContactRole
import com.example.data.DiplomacyContact
import com.example.data.DiplomacyMessage
import com.example.data.EventCategory
import com.example.data.EventSeverity
import com.example.data.FactoryType
import com.example.data.GameRepository
import com.example.data.ImageResolutionOption
import com.example.data.LocalGameStore
import com.example.data.LocalSaveBundle
import com.example.data.NationState
import com.example.data.StudioPreset
import com.example.data.TradeGood
import com.example.data.Treaty
import com.example.data.TreatyType
import com.example.data.UiDataState
import com.example.data.UserProfile
import com.example.data.WorldCatalog
import com.example.data.WorldEvent
import com.example.data.WorldNation
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val resolution: ImageResolutionOption) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

private const val TAG = "GameViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class GameViewModel(
    private val repository: GameRepository?,
    private val localStore: LocalGameStore,
    private val aiRepository: AiEngineRepository,
    private val prefs: GamePreferences,
    private val userId: String?,
    initialDisplayName: String,
    initialLanguage: String,
) : ViewModel() {

    val isGuestMode: Boolean get() = repository == null || userId.isNullOrBlank()

    private val _toastFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastFlow = _toastFlow.asSharedFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedContact = MutableStateFlow(WorldCatalog.baseContacts.first())
    val selectedContact: StateFlow<DiplomacyContact> = _selectedContact.asStateFlow()

    private val _dailyAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val dailyAiState: StateFlow<AiStreamState> = _dailyAiState.asStateFlow()

    private val _chatAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val chatAiState: StateFlow<AiStreamState> = _chatAiState.asStateFlow()

    private val _deepAnalysisState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val deepAnalysisState: StateFlow<AiStreamState> = _deepAnalysisState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Local guest reactive backing flows
    private val _localNation = MutableStateFlow<UiDataState<NationState>>(UiDataState.Loading)
    private val _localMessages = MutableStateFlow<UiDataState<List<DiplomacyMessage>>>(UiDataState.Success(emptyList()))
    private val _localEvents = MutableStateFlow<UiDataState<List<WorldEvent>>>(UiDataState.Success(emptyList()))
    private val _localTreaties = MutableStateFlow<UiDataState<List<Treaty>>>(UiDataState.Success(emptyList()))

    val profileState: StateFlow<UiDataState<UserProfile?>> =
        if (repository != null && !userId.isNullOrBlank()) {
            repository.observeProfile(userId)
                .map<UserProfile?, UiDataState<UserProfile?>> { UiDataState.Success(it) }
                .catch { error -> emit(handleStreamError("profile", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiDataState.Loading)
        } else {
            MutableStateFlow<UiDataState<UserProfile?>>(UiDataState.Success(null)).asStateFlow()
        }

    val nationState: StateFlow<UiDataState<NationState>> =
        if (repository != null && !userId.isNullOrBlank()) {
            repository.observeActiveNation(userId)
                .map<NationState?, UiDataState<NationState>> { state ->
                    UiDataState.Success(state ?: WorldCatalog.initialNationState(userId, WorldCatalog.nationById("egypt")))
                }
                .catch { error -> emit(handleStreamError("nation", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiDataState.Loading)
        } else {
            _localNation.asStateFlow()
        }

    val messagesState: StateFlow<UiDataState<List<DiplomacyMessage>>> =
        if (repository != null && !userId.isNullOrBlank()) {
            repository.observeMessages(userId)
                .map<List<DiplomacyMessage>, UiDataState<List<DiplomacyMessage>>> { UiDataState.Success(it) }
                .catch { error -> emit(handleStreamError("messages", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiDataState.Loading)
        } else {
            _localMessages.asStateFlow()
        }

    val eventsState: StateFlow<UiDataState<List<WorldEvent>>> =
        if (repository != null && !userId.isNullOrBlank()) {
            repository.observeEvents(userId)
                .map<List<WorldEvent>, UiDataState<List<WorldEvent>>> { UiDataState.Success(it) }
                .catch { error -> emit(handleStreamError("events", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiDataState.Loading)
        } else {
            _localEvents.asStateFlow()
        }

    val treatiesState: StateFlow<UiDataState<List<Treaty>>> =
        if (repository != null && !userId.isNullOrBlank()) {
            repository.observeTreaties(userId)
                .map<List<Treaty>, UiDataState<List<Treaty>>> { UiDataState.Success(it) }
                .catch { error -> emit(handleStreamError("treaties", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiDataState.Loading)
        } else {
            _localTreaties.asStateFlow()
        }

    init {
        viewModelScope.launch {
            if (repository != null && !userId.isNullOrBlank()) {
                val result = repository.ensureInitialized(userId, initialDisplayName, initialLanguage)
                result.onFailure {
                    _toastFlow.tryEmit(it.localizedMessage ?: "Failed to initialize cloud save")
                }
            } else {
                val bundle = localStore.loadOrDefault()
                _localNation.value = UiDataState.Success(bundle.nation)
                _localMessages.value = UiDataState.Success(bundle.messages)
                _localEvents.value = UiDataState.Success(bundle.events)
                _localTreaties.value = UiDataState.Success(bundle.treaties)
            }
        }
    }

    private fun persistLocal() {
        if (!isGuestMode) return
        val n = (nationState.value as? UiDataState.Success)?.data ?: return
        val msgs = (messagesState.value as? UiDataState.Success)?.data.orEmpty()
        val evts = (eventsState.value as? UiDataState.Success)?.data.orEmpty()
        val trs = (treatiesState.value as? UiDataState.Success)?.data.orEmpty()
        viewModelScope.launch {
            localStore.save(LocalSaveBundle(n, msgs, evts, trs))
        }
    }

    private fun handleStreamError(label: String, error: Throwable): UiDataState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error ($label)", root)
        return UiDataState.Error(root.message ?: "Failed to load $label")
    }

    private fun currentNation(): NationState =
        (nationState.value as? UiDataState.Success)?.data
            ?: WorldCatalog.initialNationState(userId ?: "guest", WorldCatalog.nationById("egypt"))

    private fun currentTreaties(): List<Treaty> =
        (treatiesState.value as? UiDataState.Success)?.data.orEmpty()

    private fun currentEvents(): List<WorldEvent> =
        (eventsState.value as? UiDataState.Success)?.data.orEmpty()

    private fun currentMessages(): List<DiplomacyMessage> =
        (messagesState.value as? UiDataState.Success)?.data.orEmpty()

    fun setOnline(online: Boolean) {
        _isOnline.value = online
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index.coerceIn(0, 4)
    }

    fun selectContact(contact: DiplomacyContact) {
        _selectedContact.value = contact
        _chatAiState.value = AiStreamState.Idle
    }

    fun openChatWithNation(nation: WorldNation) {
        val contact = WorldCatalog.allContacts().firstOrNull { it.nationId == nation.id }
            ?: DiplomacyContact(
                id = "leader_${nation.id}",
                nameAr = nation.leaderAr,
                nameEn = nation.leaderEn,
                titleAr = "رئيس ${nation.nameAr}",
                titleEn = "Leader of ${nation.nameEn}",
                avatarEmoji = nation.flagEmoji,
                role = ContactRole.PRESIDENT,
                nationId = nation.id,
            )
        _selectedContact.value = contact
        _chatAiState.value = AiStreamState.Idle
        _selectedTab.value = 2
    }

    fun toggleLanguage(currentLang: String) {
        val next = if (currentLang == "en") "ar" else "en"
        viewModelScope.launch {
            prefs.setLanguage(next)
            if (repository != null && !userId.isNullOrBlank()) {
                repository.updateProfilePreferences(userId, language = next)
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setDarkTheme(enabled)
            if (repository != null && !userId.isNullOrBlank()) {
                repository.updateProfilePreferences(userId, darkTheme = enabled)
            }
        }
    }

    fun setLargeText(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLargeText(enabled)
            if (repository != null && !userId.isNullOrBlank()) {
                repository.updateProfilePreferences(userId, largeText = enabled)
            }
        }
    }

    fun forceSyncNow(language: String) {
        viewModelScope.launch {
            if (repository != null && !userId.isNullOrBlank()) {
                repository.saveNationState(userId, currentNation())
                    .onSuccess {
                        _toastFlow.tryEmit(if (language == "en") "Cloud save synchronized" else "تمت مزامنة بيانات دولتك سحابياً")
                    }
                    .onFailure {
                        _toastFlow.tryEmit(it.localizedMessage ?: "Sync failed")
                    }
            } else {
                persistLocal()
                _toastFlow.tryEmit(if (language == "en") "Saved locally on device" else "تم الحفظ محلياً على الجهاز")
            }
        }
    }

    private suspend fun writeNation(state: NationState): Result<Unit> {
        return if (repository != null && !userId.isNullOrBlank()) {
            repository.saveNationState(userId, state)
        } else {
            _localNation.value = UiDataState.Success(state)
            persistLocal()
            Result.success(Unit)
        }
    }

    private suspend fun writeMessage(contactId: String, role: ContactRole, sender: String, text: String, day: Long) {
        if (repository != null && !userId.isNullOrBlank()) {
            repository.addMessage(userId, contactId, role, sender, text, day)
                .onFailure { _toastFlow.tryEmit(it.localizedMessage ?: "Message save failed") }
        } else {
            val msg = DiplomacyMessage(
                id = UUID.randomUUID().toString(),
                userId = "guest",
                contactId = contactId,
                contactRole = role.name,
                sender = sender,
                text = text.trim(),
                day = day,
            )
            _localMessages.value = UiDataState.Success(currentMessages() + msg)
            persistLocal()
        }
    }

    private suspend fun writeEvent(
        title: String,
        summary: String,
        category: EventCategory,
        severity: EventSeverity,
        targetNationId: String?,
        day: Long,
        deepAnalysis: String? = null,
    ) {
        if (repository != null && !userId.isNullOrBlank()) {
            repository.addEvent(userId, title, summary, category, severity, targetNationId, day, deepAnalysis)
        } else {
            val evt = WorldEvent(
                id = UUID.randomUUID().toString(),
                userId = "guest",
                title = title,
                summary = summary,
                deepAnalysis = deepAnalysis,
                category = category.name,
                severity = severity.name,
                targetNationId = targetNationId,
                day = day,
                readFlag = false,
            )
            _localEvents.value = UiDataState.Success(listOf(evt) + currentEvents())
            persistLocal()
        }
    }

    private suspend fun writeTreaty(
        nationId: String,
        nationName: String,
        type: TreatyType,
        terms: String,
        valueAmount: Double,
        day: Long,
    ) {
        if (repository != null && !userId.isNullOrBlank()) {
            repository.addTreaty(userId, nationId, nationName, type, terms, valueAmount, day)
        } else {
            val tr = Treaty(
                id = UUID.randomUUID().toString(),
                userId = "guest",
                nationId = nationId,
                nationName = nationName,
                treatyType = type.name,
                terms = terms,
                status = "ACTIVE",
                valueAmount = valueAmount,
                day = day,
            )
            _localTreaties.value = UiDataState.Success(listOf(tr) + currentTreaties())
            persistLocal()
        }
    }

    private suspend fun closeWarTreatiesWith(nationId: String) {
        if (repository != null && !userId.isNullOrBlank()) {
            currentTreaties()
                .filter { it.nationId == nationId && it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }
                .forEach { repository.updateTreatyStatus(userId, it.id, "COMPLETED") }
        } else {
            val updated = currentTreaties().map {
                if (it.nationId == nationId && it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE") {
                    it.copy(status = "COMPLETED")
                } else it
            }
            _localTreaties.value = UiDataState.Success(updated)
            persistLocal()
        }
    }

    fun chooseOrCreateNation(
        template: WorldNation,
        customNameAr: String?,
        customNameEn: String?,
        customLeader: String?,
        language: String,
    ) {
        viewModelScope.launch {
            val uid = userId ?: "guest"
            val fresh = WorldCatalog.initialNationState(uid, template).copy(
                countryNameAr = customNameAr?.trim()?.takeIf { it.isNotEmpty() } ?: template.nameAr,
                countryNameEn = customNameEn?.trim()?.takeIf { it.isNotEmpty() } ?: template.nameEn,
                leaderName = customLeader?.trim()?.takeIf { it.isNotEmpty() } ?: template.leaderAr,
            )
            writeNation(fresh).onSuccess {
                if (repository != null && !userId.isNullOrBlank()) {
                    repository.updateProfilePreferences(userId, activeNationId = template.id)
                }
                _toastFlow.tryEmit(
                    if (language == "en") "Now leading ${fresh.countryNameEn}" else "أنت تقود الآن ${fresh.countryNameAr}"
                )
            }.onFailure {
                _toastFlow.tryEmit(it.localizedMessage ?: "Error")
            }
        }
    }

    fun advanceDayWithAiBriefing(language: String) {
        val current = currentNation()
        val treaties = currentTreaties()
        val activeWars = treaties.count { it.treatyType == TreatyType.WAR.name && it.status == "ACTIVE" }
        val activeAllies = treaties.count { it.treatyType == TreatyType.ALLIANCE.name && it.status == "ACTIVE" }

        val carIncome = current.factoriesCars * 1.6
        val taxIncome = (current.populationMillions * 0.14) * (current.taxRate / 22.0)
        val warCost = activeWars * 4.5
        val producedCars = current.factoriesCars * 120L
        val producedWeapons = current.factoriesWeapons * 35L
        val producedMissiles = current.factoriesMissiles * 8L
        val producedWarheads = if (current.factoriesNuclear > 0) 1L else 0L

        val baseUpdated = current.copy(
            day = current.day + 1L,
            treasury = (current.treasury + carIncome + taxIncome - warCost).coerceAtLeast(-50.0),
            carsStock = current.carsStock + producedCars,
            weaponsStock = current.weaponsStock + producedWeapons,
            missilesStock = current.missilesStock + producedMissiles,
            nuclearWarheads = current.nuclearWarheads + producedWarheads,
            militaryPower = current.militaryPower + (producedWeapons / 10L) + (producedMissiles * 5L) + (producedWarheads * 400L),
        )

        viewModelScope.launch {
            writeNation(baseUpdated)
            _dailyAiState.value = AiStreamState.Loading
            try {
                val draft = aiRepository.generateDailyBriefing(baseUpdated, activeWars, activeAllies, language)
                val adjusted = baseUpdated.copy(
                    treasury = (baseUpdated.treasury + draft.treasuryDelta).coerceAtLeast(-50.0),
                    happiness = (baseUpdated.happiness + draft.happinessDelta).coerceIn(0L, 100L),
                    stability = (baseUpdated.stability + draft.stabilityDelta).coerceIn(0L, 100L),
                )
                writeNation(adjusted)
                writeEvent(draft.title, draft.summary, draft.category, draft.severity, draft.targetNationId, adjusted.day)
                _dailyAiState.value = AiStreamState.Success(draft.title)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily briefing timed out", e)
                _dailyAiState.value = AiStreamState.Error(
                    if (language == "en") "AI briefing timed out; economic day still advanced." else "انتهت مهلة الذكاء الاصطناعي؛ تم تحديث اليوم الاقتصادي."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily AI briefing failed", e)
                _dailyAiState.value = AiStreamState.Error(
                    formatAiError(
                        e = e,
                        language = language,
                        fallbackAr = "تعذر توليد التقرير اليومي بالذكاء الاصطناعي.",
                        fallbackEn = "AI briefing failed.",
                    )
                )
            }
        }
    }

    private fun formatAiError(
        e: Throwable,
        language: String,
        fallbackAr: String,
        fallbackEn: String,
    ): String {
        val raw = e.message.orEmpty()
        if (raw.contains("app check", ignoreCase = true)) {
            return if (language == "en") {
                "Firebase App Check token is invalid or missing. Relaunch the app after rebuilding so the debug token is attached, or verify debug token registration in Firebase App Check."
            } else {
                "رمز التحقق من Firebase App Check غير صالح أو مفقود. أعد تشغيل التطبيق بعد إعادة البناء لتمرير رمز التصحيح، أو تحقق من تسجيل رمز التصحيح في Firebase App Check."
            }
        }
        return e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: if (language == "en") fallbackEn else fallbackAr
    }

    fun sendChatMessage(text: String, language: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val contact = _selectedContact.value
        val nation = currentNation()
        val existingHistory = currentMessages().filter { it.contactId == contact.id }

        viewModelScope.launch {
            writeMessage(contact.id, contact.role, "USER", trimmed, nation.day)
            _chatAiState.value = AiStreamState.Loading
            try {
                val reply = aiRepository.sendDiplomaticChatStream(
                    contact = contact,
                    nation = nation,
                    historyMessages = existingHistory,
                    userMessage = trimmed,
                    language = language,
                    onChunk = { partial -> _chatAiState.value = AiStreamState.Streaming(partial) },
                )
                if (reply.isNotBlank()) {
                    writeMessage(contact.id, contact.role, "AI", reply, nation.day)
                    _chatAiState.value = AiStreamState.Idle
                } else {
                    _chatAiState.value = AiStreamState.Error(
                        if (language == "en") "Empty reply received." else "وصل رد فارغ من الذكاء الاصطناعي."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _chatAiState.value = AiStreamState.Error(
                    if (language == "en") "Response timed out. Please try again." else "انتهت مهلة الرد، يرجى المحاولة مجدداً."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatAiState.value = AiStreamState.Error(
                    formatAiError(
                        e = e,
                        language = language,
                        fallbackAr = "تعذر إكمال المحادثة مع الذكاء الاصطناعي.",
                        fallbackEn = "Chat error",
                    )
                )
            }
        }
    }

    fun runDeepCrisisAnalysis(scenario: String, eventIdToAttach: String?, language: String) {
        val trimmed = scenario.trim()
        if (trimmed.isEmpty()) return
        val nation = currentNation()

        viewModelScope.launch {
            _deepAnalysisState.value = AiStreamState.Loading
            try {
                val full = aiRepository.runDeepCrisisAnalysisStream(
                    scenario = trimmed,
                    nation = nation,
                    language = language,
                    onChunk = { partial -> _deepAnalysisState.value = AiStreamState.Streaming(partial) },
                )
                if (full.isNotBlank()) {
                    _deepAnalysisState.value = AiStreamState.Success(full)
                    if (eventIdToAttach != null && repository != null && !userId.isNullOrBlank()) {
                        repository.saveEventDeepAnalysis(userId, eventIdToAttach, full)
                    } else if (eventIdToAttach != null && isGuestMode) {
                        val updated = currentEvents().map {
                            if (it.id == eventIdToAttach) it.copy(deepAnalysis = full, readFlag = true) else it
                        }
                        _localEvents.value = UiDataState.Success(updated)
                        persistLocal()
                    } else {
                        writeEvent(
                            title = if (language == "en") "Deep Strategic Analysis" else "تحليل استراتيجي معمق",
                            summary = trimmed.take(180),
                            category = EventCategory.CRISIS,
                            severity = EventSeverity.HIGH,
                            targetNationId = null,
                            day = nation.day,
                            deepAnalysis = full,
                        )
                    }
                } else {
                    _deepAnalysisState.value = AiStreamState.Error("Empty analysis returned.")
                }
            } catch (e: TimeoutCancellationException) {
                _deepAnalysisState.value = AiStreamState.Error(
                    if (language == "en") "Deep analysis timed out." else "انتهت مهلة التحليل العميق."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep analysis failed", e)
                _deepAnalysisState.value = AiStreamState.Error(
                    formatAiError(
                        e = e,
                        language = language,
                        fallbackAr = "تعذر إتمام التحليل الاستراتيجي العميق.",
                        fallbackEn = "Deep analysis failed",
                    )
                )
            }
        }
    }

    fun generateStudioImage(
        customSubject: String,
        preset: StudioPreset,
        resolution: ImageResolutionOption,
        aspectRatio: AspectRatio,
        language: String,
    ) {
        val nation = currentNation()
        val fullPrompt = "${nation.countryNameEn} — ${customSubject.trim().ifBlank { nation.countryNameEn }}, ${preset.promptSuffix}"
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            try {
                val bitmap = aiRepository.generateSovereignImage(fullPrompt, resolution, aspectRatio)
                if (bitmap != null) {
                    _imageGenState.value = ImageGenState.Success(bitmap, resolution)
                } else {
                    _imageGenState.value = ImageGenState.Error(
                        if (language == "en") "No image was returned." else "لم يتم إرجاع أي صورة."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenState.Error(
                    if (language == "en") "Image generation timed out (60s)." else "انتهت مهلة توليد الصورة (60 ثانية)."
                )
            } catch (e: QuotaExceededException) {
                _imageGenState.value = ImageGenState.Error(
                    if (language == "en") "Image quota exceeded. Please try again later." else "تم تجاوز حد توليد الصور مؤقتاً."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenState.Error(
                    formatAiError(
                        e = e,
                        language = language,
                        fallbackAr = "تعذر توليد الصورة بالذكاء الاصطناعي.",
                        fallbackEn = "Image generation failed",
                    )
                )
            }
        }
    }

    fun buildFactory(type: FactoryType, language: String) {
        val n = currentNation()
        if (n.treasury < type.cost) {
            _toastFlow.tryEmit(if (language == "en") "Insufficient treasury!" else "رصيد الخزينة غير كافٍ!")
            return
        }
        val updated = when (type) {
            FactoryType.CARS -> n.copy(
                treasury = n.treasury - type.cost,
                factoriesCars = n.factoriesCars + 1L,
                gdpGrowth = (n.gdpGrowth + 0.25).coerceAtMost(20.0),
                infrastructure = (n.infrastructure + 2L).coerceAtMost(100L),
            )
            FactoryType.WEAPONS -> n.copy(
                treasury = n.treasury - type.cost,
                factoriesWeapons = n.factoriesWeapons + 1L,
                militaryPower = n.militaryPower + 350L,
            )
            FactoryType.MISSILES -> n.copy(
                treasury = n.treasury - type.cost,
                factoriesMissiles = n.factoriesMissiles + 1L,
                missilesStock = n.missilesStock + 10L,
                militaryPower = n.militaryPower + 700L,
            )
            FactoryType.NUCLEAR -> n.copy(
                treasury = n.treasury - type.cost,
                factoriesNuclear = n.factoriesNuclear + 1L,
                nuclearWarheads = n.nuclearWarheads + 1L,
                militaryPower = n.militaryPower + 2200L,
                stability = (n.stability - 2L).coerceAtLeast(10L),
            )
        }
        saveNationWithToast(updated, if (language == "en") "Built ${type.titleEn}" else "تم إنشاء ${type.titleAr}")
    }

    fun recruitSoldiers(amount: Long, cost: Double, language: String) {
        val n = currentNation()
        if (n.treasury < cost) {
            _toastFlow.tryEmit(if (language == "en") "Insufficient treasury!" else "رصيد الخزينة غير كافٍ!")
            return
        }
        val updated = n.copy(
            treasury = n.treasury - cost,
            soldiers = n.soldiers + amount,
            militaryPower = n.militaryPower + (amount / 120L),
        )
        saveNationWithToast(
            updated,
            if (language == "en") "Recruited $amount troops" else "تم تجنيد $amount جندي",
        )
    }

    fun buildUniversity(language: String) {
        val n = currentNation()
        val cost = 15.0
        if (n.treasury < cost) {
            _toastFlow.tryEmit(if (language == "en") "Insufficient treasury!" else "رصيد الخزينة غير كافٍ!")
            return
        }
        val updated = n.copy(
            treasury = n.treasury - cost,
            universities = n.universities + 1L,
            educationIndex = (n.educationIndex + 3L).coerceAtMost(100L),
            happiness = (n.happiness + 2L).coerceAtMost(100L),
            gdpGrowth = (n.gdpGrowth + 0.15).coerceAtMost(20.0),
        )
        saveNationWithToast(
            updated,
            if (language == "en") "New university opened" else "تم افتتاح جامعة جديدة",
        )
    }

    fun investTechResearch(language: String) {
        val n = currentNation()
        val cost = 22.0
        if (n.treasury < cost) {
            _toastFlow.tryEmit(if (language == "en") "Insufficient treasury!" else "رصيد الخزينة غير كافٍ!")
            return
        }
        val updated = n.copy(
            treasury = n.treasury - cost,
            techLevel = (n.techLevel + 1L).coerceAtMost(50L),
            educationIndex = (n.educationIndex + 2L).coerceAtMost(100L),
            infrastructure = (n.infrastructure + 3L).coerceAtMost(100L),
            militaryPower = n.militaryPower + 500L,
        )
        saveNationWithToast(
            updated,
            if (language == "en") "Tech advanced to Lv.${updated.techLevel}" else "ارتقى التقدم التقني إلى المستوى ${updated.techLevel}",
        )
    }

    fun setTaxRate(rate: Long) {
        val n = currentNation()
        val clamped = rate.coerceIn(5L, 60L)
        val happinessDelta = when {
            clamped > n.taxRate -> -2L
            clamped < n.taxRate -> 2L
            else -> 0L
        }
        val updated = n.copy(
            taxRate = clamped,
            happiness = (n.happiness + happinessDelta).coerceIn(0L, 100L),
        )
        viewModelScope.launch { writeNation(updated) }
    }

    fun executeTrade(good: TradeGood, isBuying: Boolean, language: String) {
        val n = currentNation()
        val totalValue = good.unitPrice * good.batchQty
        if (isBuying && n.treasury < totalValue) {
            _toastFlow.tryEmit(if (language == "en") "Insufficient treasury!" else "رصيد الخزينة غير كافٍ!")
            return
        }
        val updated = when (good) {
            TradeGood.CARS -> {
                if (!isBuying && n.carsStock < good.batchQty) {
                    _toastFlow.tryEmit(if (language == "en") "Not enough cars" else "مخزون السيارات غير كافٍ")
                    return
                }
                n.copy(
                    treasury = if (isBuying) n.treasury - totalValue else n.treasury + totalValue,
                    carsStock = if (isBuying) n.carsStock + good.batchQty else n.carsStock - good.batchQty,
                )
            }
            TradeGood.WEAPONS -> {
                if (!isBuying && n.weaponsStock < good.batchQty) {
                    _toastFlow.tryEmit(if (language == "en") "Not enough weapons" else "مخزون الأسلحة غير كافٍ")
                    return
                }
                n.copy(
                    treasury = if (isBuying) n.treasury - totalValue else n.treasury + totalValue,
                    weaponsStock = if (isBuying) n.weaponsStock + good.batchQty else n.weaponsStock - good.batchQty,
                    militaryPower = if (isBuying) n.militaryPower + 120L else (n.militaryPower - 80L).coerceAtLeast(100L),
                )
            }
            TradeGood.MISSILES -> {
                if (!isBuying && n.missilesStock < good.batchQty) {
                    _toastFlow.tryEmit(if (language == "en") "Not enough missiles" else "مخزون الصواريخ غير كافٍ")
                    return
                }
                n.copy(
                    treasury = if (isBuying) n.treasury - totalValue else n.treasury + totalValue,
                    missilesStock = if (isBuying) n.missilesStock + good.batchQty else n.missilesStock - good.batchQty,
                    militaryPower = if (isBuying) n.militaryPower + 260L else (n.militaryPower - 180L).coerceAtLeast(100L),
                )
            }
        }
        val verb = if (isBuying) {
            if (language == "en") "Purchased" else "تم شراء"
        } else {
            if (language == "en") "Exported" else "تم تصدير"
        }
        saveNationWithToast(updated, "$verb ${good.batchQty} ${if (language == "en") good.titleEn else good.titleAr}")
    }

    fun performDiplomaticAction(
        nation: WorldNation,
        type: TreatyType,
        language: String,
    ) {
        val current = currentNation()
        val displayNation = if (language == "en") nation.nameEn else nation.nameAr
        val valueAmount = when (type) {
            TreatyType.FINANCIAL_AID -> 12.0
            TreatyType.MILITARY_AID -> 8.0
            TreatyType.TRADE -> 20.0
            TreatyType.PARTITION -> 35.0
            else -> 0.0
        }
        val updatedNation = when (type) {
            TreatyType.FINANCIAL_AID -> {
                if (current.treasury < valueAmount) {
                    _toastFlow.tryEmit(if (language == "en") "Need ${valueAmount}B" else "تحتاج ${valueAmount} مليار")
                    return
                }
                current.copy(
                    treasury = current.treasury - valueAmount,
                    stability = (current.stability + 2L).coerceAtMost(100L),
                )
            }
            TreatyType.MILITARY_AID -> {
                if (current.soldiers < 15000L) {
                    _toastFlow.tryEmit(if (language == "en") "Need 15,000 soldiers" else "تحتاج 15,000 جندي")
                    return
                }
                current.copy(
                    soldiers = current.soldiers - 15000L,
                    stability = (current.stability + 1L).coerceAtMost(100L),
                )
            }
            TreatyType.TRADE -> current.copy(
                gdpGrowth = (current.gdpGrowth + 0.3).coerceAtMost(25.0),
                treasury = current.treasury + 6.0,
            )
            TreatyType.ALLIANCE -> current.copy(
                stability = (current.stability + 4L).coerceAtMost(100L),
                happiness = (current.happiness + 2L).coerceAtMost(100L),
            )
            TreatyType.PEACE -> current.copy(
                stability = (current.stability + 6L).coerceAtMost(100L),
                happiness = (current.happiness + 5L).coerceAtMost(100L),
            )
            TreatyType.WAR -> current.copy(
                happiness = (current.happiness - 6L).coerceAtLeast(0L),
                stability = (current.stability - 5L).coerceAtLeast(0L),
            )
            TreatyType.PARTITION -> current.copy(
                treasury = current.treasury + valueAmount,
                populationMillions = current.populationMillions + 2.4,
                stability = (current.stability + 3L).coerceAtMost(100L),
            )
        }
        val terms = when (type) {
            TreatyType.PEACE -> if (language == "en") "Mutual ceasefire & diplomatic normalization." else "وقف إطلاق نار متبادل وتطبيع دبلوماسي شامل."
            TreatyType.ALLIANCE -> if (language == "en") "Joint defense pact & intelligence sharing." else "حلف دفاعي مشترك وتبادل استخباراتي."
            TreatyType.TRADE -> if (language == "en") "Preferential tariff-free trade corridor." else "ممر تجاري تفضيلي وتبادل صناعي."
            TreatyType.MILITARY_AID -> if (language == "en") "15,000 peacekeepers deployed as support." else "إرسال 15,000 جندي كقوة دعم ومساعدة."
            TreatyType.FINANCIAL_AID -> if (language == "en") "12B humanitarian & reconstruction grant." else "منحة مالية بقيمة 12 مليار لإعادة الإعمار."
            TreatyType.WAR -> if (language == "en") "Active military operation declared." else "إعلان حالة حرب وعمليات عسكرية نشطة."
            TreatyType.PARTITION -> if (language == "en") "Post-war territory split & 35B spoils secured." else "اتفاق تقسيم ما بعد الحرب وغنائم بقيمة 35 مليار."
        }

        viewModelScope.launch {
            writeNation(updatedNation)
            if (type == TreatyType.PEACE || type == TreatyType.PARTITION) {
                closeWarTreatiesWith(nation.id)
            }
            writeTreaty(nation.id, displayNation, type, terms, valueAmount, updatedNation.day)
            writeEvent(
                title = "${if (language == "en") type.labelEn else type.labelAr}: $displayNation",
                summary = terms,
                category = when (type) {
                    TreatyType.WAR -> EventCategory.WAR
                    TreatyType.TRADE, TreatyType.FINANCIAL_AID -> EventCategory.ECONOMY
                    else -> EventCategory.DIPLOMACY
                },
                severity = if (type == TreatyType.WAR) EventSeverity.CRITICAL else EventSeverity.MEDIUM,
                targetNationId = nation.id,
                day = updatedNation.day,
            )
            _toastFlow.tryEmit("${if (language == "en") type.labelEn else type.labelAr} ✓")
        }
    }

    fun markEventRead(eventId: String) {
        viewModelScope.launch {
            if (repository != null && !userId.isNullOrBlank()) {
                repository.markEventRead(userId, eventId, true)
            } else {
                val updated = currentEvents().map {
                    if (it.id == eventId) it.copy(readFlag = true) else it
                }
                _localEvents.value = UiDataState.Success(updated)
                persistLocal()
            }
        }
    }

    private fun saveNationWithToast(updated: NationState, message: String) {
        viewModelScope.launch {
            writeNation(updated)
                .onSuccess { _toastFlow.tryEmit(message) }
                .onFailure { _toastFlow.tryEmit(it.localizedMessage ?: "Save error") }
        }
    }
}
