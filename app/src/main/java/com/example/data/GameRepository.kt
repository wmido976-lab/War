package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
        check(current == expectedUid) { "Active user mismatch." }
        return current
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeActiveNation(userId: String): Flow<NationState?> =
        db.collection("users").document(userId)
            .collection("nation_states").document("active")
            .snapshots()
            .map { snap -> snap.toObject(NationState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMessages(userId: String): Flow<List<DiplomacyMessage>> =
        db.collection("users").document(userId)
            .collection("diplomacy_messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(DiplomacyMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeEvents(userId: String): Flow<List<WorldEvent>> =
        db.collection("users").document(userId)
            .collection("world_events")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorldEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeTreaties(userId: String): Flow<List<Treaty>> =
        db.collection("users").document(userId)
            .collection("treaties")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(Treaty::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun ensureInitialized(
        userId: String,
        displayName: String,
        defaultLang: String,
    ): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId(userId)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val safeName = displayName.trim().ifBlank { "القائد" }.take(80)
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "language" to if (defaultLang == "en") "en" else "ar",
                        "darkTheme" to true,
                        "largeText" to false,
                        "activeNationId" to "egypt",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val nationRef = profileRef.collection("nation_states").document("active")
            val nationSnap = nationRef.get().await()
            if (!nationSnap.exists()) {
                val starter = WorldCatalog.initialNationState(uid, WorldCatalog.nationById("egypt"))
                writeNationCreate(uid, starter)

                // Seed starter UN & citizen bulletins
                WorldCatalog.starterEvents(uid).forEachIndexed { idx, base ->
                    val evtRef = profileRef.collection("world_events").document("starter_${idx + 1}")
                    val payload = base.toMutableMap().apply {
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    evtRef.set(payload).await()
                }
                // Seed initial war & alliance treaties for immediate map interactivity
                seedTreaty(
                    uid, "tr_init_ally", "saudi", "السعودية",
                    TreatyType.ALLIANCE, "تحالف دفاعي وتعاون اقتصادي خليجي-متوسطي", 65.0, 1L,
                )
                seedTreaty(
                    uid, "tr_init_war", "ironia", "جمهورية أيرونيا",
                    TreatyType.WAR, "نزاع حدودي مفتوح للسيطرة على الممرات الشرقية", 0.0, 1L,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profileRef.path)
            Result.failure(e)
        }
    }

    private suspend fun seedTreaty(
        uid: String,
        docId: String,
        nationId: String,
        nationName: String,
        type: TreatyType,
        terms: String,
        value: Double,
        day: Long,
    ) {
        val ref = db.collection("users").document(uid).collection("treaties").document(docId)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "nationId" to nationId,
                    "nationName" to nationName,
                    "treatyType" to type.name,
                    "terms" to terms,
                    "status" to "ACTIVE",
                    "valueAmount" to value,
                    "day" to day,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    private suspend fun writeNationCreate(uid: String, state: NationState) {
        val ref = db.collection("users").document(uid).collection("nation_states").document("active")
        ref.set(nationToCreateMap(uid, state)).await()
    }

    suspend fun updateProfilePreferences(
        userId: String,
        language: String? = null,
        darkTheme: Boolean? = null,
        largeText: Boolean? = null,
        displayName: String? = null,
        activeNationId: String? = null,
    ): Result<Unit> {
        val ref = db.collection("users").document(userId)
        return try {
            requireUserId(userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (language != null) updates["language"] = if (language == "en") "en" else "ar"
            if (darkTheme != null) updates["darkTheme"] = darkTheme
            if (largeText != null) updates["largeText"] = largeText
            if (displayName != null) updates["displayName"] = displayName.trim().ifBlank { "القائد" }.take(80)
            if (activeNationId != null) updates["activeNationId"] = activeNationId.take(64)
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveNationState(userId: String, state: NationState): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("nation_states").document("active")
        return try {
            val uid = requireUserId(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(nationToCreateMap(uid, state)).await()
            } else {
                ref.update(nationToUpdateMap(state)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        userId: String,
        contactId: String,
        role: ContactRole,
        sender: String,
        text: String,
        day: Long,
    ): Result<Unit> {
        val col = db.collection("users").document(userId).collection("diplomacy_messages")
        return try {
            val uid = requireUserId(userId)
            val safeText = text.trim().take(3900)
            require(safeText.isNotEmpty()) { "Message cannot be empty" }
            col.document().set(
                mapOf(
                    "userId" to uid,
                    "contactId" to contactId.take(64),
                    "contactRole" to role.name,
                    "sender" to if (sender == "AI") "AI" else "USER",
                    "text" to safeText,
                    "day" to day.coerceIn(1L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun addEvent(
        userId: String,
        title: String,
        summary: String,
        category: EventCategory,
        severity: EventSeverity,
        targetNationId: String?,
        day: Long,
        deepAnalysis: String? = null,
    ): Result<String> {
        val col = db.collection("users").document(userId).collection("world_events")
        return try {
            val uid = requireUserId(userId)
            val docRef = col.document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "تحديث عالمي" }.take(190),
                "summary" to summary.trim().ifBlank { "مستجدات استراتيجية جديدة." }.take(1150),
                "deepAnalysis" to deepAnalysis?.trim()?.take(7900),
                "category" to category.name,
                "severity" to severity.name,
                "targetNationId" to targetNationId?.take(64),
                "day" to day.coerceIn(1L, 100000L),
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun markEventRead(userId: String, eventId: String, read: Boolean = true): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("world_events").document(eventId)
        return try {
            requireUserId(userId)
            ref.update(
                mapOf(
                    "readFlag" to read,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveEventDeepAnalysis(userId: String, eventId: String, analysis: String): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("world_events").document(eventId)
        return try {
            requireUserId(userId)
            ref.update(
                mapOf(
                    "deepAnalysis" to analysis.take(7900),
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addTreaty(
        userId: String,
        nationId: String,
        nationName: String,
        type: TreatyType,
        terms: String,
        valueAmount: Double,
        day: Long,
    ): Result<Unit> {
        val col = db.collection("users").document(userId).collection("treaties")
        return try {
            val uid = requireUserId(userId)
            col.document().set(
                mapOf(
                    "userId" to uid,
                    "nationId" to nationId.take(64),
                    "nationName" to nationName.take(80),
                    "treatyType" to type.name,
                    "terms" to terms.trim().ifBlank { type.labelAr }.take(980),
                    "status" to "ACTIVE",
                    "valueAmount" to valueAmount.coerceIn(0.0, 10000000.0),
                    "day" to day.coerceIn(1L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun updateTreatyStatus(userId: String, treatyId: String, status: String): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("treaties").document(treatyId)
        return try {
            requireUserId(userId)
            val validStatus = if (status in listOf("ACTIVE", "COMPLETED", "BROKEN")) status else "COMPLETED"
            ref.update(
                mapOf(
                    "status" to validStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    private fun nationToUpdateMap(state: NationState): Map<String, Any> = mapOf(
        "nationId" to state.nationId.take(64),
        "countryNameAr" to state.countryNameAr.trim().ifBlank { "دولة" }.take(80),
        "countryNameEn" to state.countryNameEn.trim().ifBlank { "State" }.take(80),
        "leaderName" to state.leaderName.trim().ifBlank { "القائد" }.take(80),
        "leaderTitle" to state.leaderTitle.trim().ifBlank { "رئيس الدولة" }.take(80),
        "day" to state.day.coerceIn(1L, 100000L),
        "treasury" to state.treasury.coerceIn(-1000000.0, 100000000.0),
        "gdpGrowth" to state.gdpGrowth.coerceIn(-50.0, 50.0),
        "populationMillions" to state.populationMillions.coerceIn(0.1, 3000.0),
        "happiness" to state.happiness.coerceIn(0L, 100L),
        "educationIndex" to state.educationIndex.coerceIn(0L, 100L),
        "stability" to state.stability.coerceIn(0L, 100L),
        "infrastructure" to state.infrastructure.coerceIn(0L, 100L),
        "techLevel" to state.techLevel.coerceIn(1L, 50L),
        "universities" to state.universities.coerceIn(0L, 1000L),
        "soldiers" to state.soldiers.coerceIn(0L, 50000000L),
        "militaryPower" to state.militaryPower.coerceIn(0L, 500000L),
        "weaponsStock" to state.weaponsStock.coerceIn(0L, 10000000L),
        "missilesStock" to state.missilesStock.coerceIn(0L, 1000000L),
        "nuclearWarheads" to state.nuclearWarheads.coerceIn(0L, 10000L),
        "carsStock" to state.carsStock.coerceIn(0L, 50000000L),
        "factoriesCars" to state.factoriesCars.coerceIn(0L, 1000L),
        "factoriesWeapons" to state.factoriesWeapons.coerceIn(0L, 1000L),
        "factoriesMissiles" to state.factoriesMissiles.coerceIn(0L, 1000L),
        "factoriesNuclear" to state.factoriesNuclear.coerceIn(0L, 200L),
        "taxRate" to state.taxRate.coerceIn(5L, 60L),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun nationToCreateMap(uid: String, state: NationState): Map<String, Any> =
        nationToUpdateMap(state) + mapOf(
            "userId" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
        )
}
