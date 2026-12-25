package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LocalSaveBundle(
    val nation: NationState,
    val messages: List<DiplomacyMessage>,
    val events: List<WorldEvent>,
    val treaties: List<Treaty>,
)

class LocalGameStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "siyada_local_save.json")

    suspend fun loadOrDefault(): LocalSaveBundle = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            return@withContext defaultBundle()
        }
        try {
            val root = JSONObject(file.readText())
            val nation = decodeNation(root.getJSONObject("nation"))
            val messages = decodeMessages(root.optJSONArray("messages"))
            val events = decodeEvents(root.optJSONArray("events"))
            val treaties = decodeTreaties(root.optJSONArray("treaties"))
            LocalSaveBundle(nation, messages, events, treaties)
        } catch (_: Exception) {
            defaultBundle()
        }
    }

    suspend fun save(bundle: LocalSaveBundle) = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("nation", encodeNation(bundle.nation))
                put("messages", JSONArray().apply {
                    bundle.messages.takeLast(120).forEach { put(encodeMessage(it)) }
                })
                put("events", JSONArray().apply {
                    bundle.events.take(60).forEach { put(encodeEvent(it)) }
                })
                put("treaties", JSONArray().apply {
                    bundle.treaties.take(60).forEach { put(encodeTreaty(it)) }
                })
            }
            file.writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    private fun defaultBundle(): LocalSaveBundle {
        val nation = WorldCatalog.initialNationState("guest", WorldCatalog.nationById("egypt"))
        val events = WorldCatalog.starterEvents("guest").mapIndexed { idx, map ->
            WorldEvent(
                id = "local_starter_${idx + 1}",
                userId = "guest",
                title = map["title"] as? String ?: "",
                summary = map["summary"] as? String ?: "",
                category = map["category"] as? String ?: EventCategory.UN.name,
                severity = map["severity"] as? String ?: EventSeverity.MEDIUM.name,
                targetNationId = map["targetNationId"] as? String,
                day = (map["day"] as? Number)?.toLong() ?: 1L,
                readFlag = false,
            )
        }
        val treaties = listOf(
            Treaty(
                id = "local_tr_ally",
                userId = "guest",
                nationId = "saudi",
                nationName = "السعودية",
                treatyType = TreatyType.ALLIANCE.name,
                terms = "تحالف دفاعي وتعاون اقتصادي خليجي-متوسطي",
                status = "ACTIVE",
                valueAmount = 65.0,
                day = 1L,
            ),
            Treaty(
                id = "local_tr_war",
                userId = "guest",
                nationId = "ironia",
                nationName = "جمهورية أيرونيا",
                treatyType = TreatyType.WAR.name,
                terms = "نزاع حدودي مفتوح للسيطرة على الممرات الشرقية",
                status = "ACTIVE",
                valueAmount = 0.0,
                day = 1L,
            ),
        )
        return LocalSaveBundle(nation, emptyList(), events, treaties)
    }

    private fun encodeNation(n: NationState): JSONObject = JSONObject().apply {
        put("nationId", n.nationId)
        put("countryNameAr", n.countryNameAr)
        put("countryNameEn", n.countryNameEn)
        put("leaderName", n.leaderName)
        put("leaderTitle", n.leaderTitle)
        put("day", n.day)
        put("treasury", n.treasury)
        put("gdpGrowth", n.gdpGrowth)
        put("populationMillions", n.populationMillions)
        put("happiness", n.happiness)
        put("educationIndex", n.educationIndex)
        put("stability", n.stability)
        put("infrastructure", n.infrastructure)
        put("techLevel", n.techLevel)
        put("universities", n.universities)
        put("soldiers", n.soldiers)
        put("militaryPower", n.militaryPower)
        put("weaponsStock", n.weaponsStock)
        put("missilesStock", n.missilesStock)
        put("nuclearWarheads", n.nuclearWarheads)
        put("carsStock", n.carsStock)
        put("factoriesCars", n.factoriesCars)
        put("factoriesWeapons", n.factoriesWeapons)
        put("factoriesMissiles", n.factoriesMissiles)
        put("factoriesNuclear", n.factoriesNuclear)
        put("taxRate", n.taxRate)
    }

    private fun decodeNation(j: JSONObject): NationState = NationState(
        id = "active",
        userId = "guest",
        nationId = j.optString("nationId", "egypt"),
        countryNameAr = j.optString("countryNameAr", "مصر"),
        countryNameEn = j.optString("countryNameEn", "Egypt"),
        leaderName = j.optString("leaderName", "القائد"),
        leaderTitle = j.optString("leaderTitle", "رئيس الجمهورية"),
        day = j.optLong("day", 1L),
        treasury = j.optDouble("treasury", 185.0),
        gdpGrowth = j.optDouble("gdpGrowth", 4.2),
        populationMillions = j.optDouble("populationMillions", 109.0),
        happiness = j.optLong("happiness", 72L),
        educationIndex = j.optLong("educationIndex", 68L),
        stability = j.optLong("stability", 78L),
        infrastructure = j.optLong("infrastructure", 70L),
        techLevel = j.optLong("techLevel", 3L),
        universities = j.optLong("universities", 28L),
        soldiers = j.optLong("soldiers", 450000L),
        militaryPower = j.optLong("militaryPower", 8400L),
        weaponsStock = j.optLong("weaponsStock", 1200L),
        missilesStock = j.optLong("missilesStock", 140L),
        nuclearWarheads = j.optLong("nuclearWarheads", 0L),
        carsStock = j.optLong("carsStock", 3500L),
        factoriesCars = j.optLong("factoriesCars", 3L),
        factoriesWeapons = j.optLong("factoriesWeapons", 4L),
        factoriesMissiles = j.optLong("factoriesMissiles", 2L),
        factoriesNuclear = j.optLong("factoriesNuclear", 0L),
        taxRate = j.optLong("taxRate", 22L),
    )

    private fun encodeMessage(m: DiplomacyMessage): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("contactId", m.contactId)
        put("contactRole", m.contactRole)
        put("sender", m.sender)
        put("text", m.text)
        put("day", m.day)
    }

    private fun decodeMessages(arr: JSONArray?): List<DiplomacyMessage> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DiplomacyMessage(
                id = o.optString("id", "m_$i"),
                userId = "guest",
                contactId = o.optString("contactId", "prime_minister"),
                contactRole = o.optString("contactRole", ContactRole.PRIME_MINISTER.name),
                sender = o.optString("sender", "USER"),
                text = o.optString("text", ""),
                day = o.optLong("day", 1L),
            )
        }
    }

    private fun encodeEvent(e: WorldEvent): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("title", e.title)
        put("summary", e.summary)
        put("deepAnalysis", e.deepAnalysis ?: "")
        put("category", e.category)
        put("severity", e.severity)
        put("targetNationId", e.targetNationId ?: "")
        put("day", e.day)
        put("readFlag", e.readFlag)
    }

    private fun decodeEvents(arr: JSONArray?): List<WorldEvent> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WorldEvent(
                id = o.optString("id", "e_$i"),
                userId = "guest",
                title = o.optString("title", ""),
                summary = o.optString("summary", ""),
                deepAnalysis = o.optString("deepAnalysis").takeIf { it.isNotBlank() },
                category = o.optString("category", EventCategory.UN.name),
                severity = o.optString("severity", EventSeverity.MEDIUM.name),
                targetNationId = o.optString("targetNationId").takeIf { it.isNotBlank() },
                day = o.optLong("day", 1L),
                readFlag = o.optBoolean("readFlag", false),
            )
        }
    }

    private fun encodeTreaty(t: Treaty): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("nationId", t.nationId)
        put("nationName", t.nationName)
        put("treatyType", t.treatyType)
        put("terms", t.terms)
        put("status", t.status)
        put("valueAmount", t.valueAmount)
        put("day", t.day)
    }

    private fun decodeTreaties(arr: JSONArray?): List<Treaty> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Treaty(
                id = o.optString("id", "t_$i"),
                userId = "guest",
                nationId = o.optString("nationId", ""),
                nationName = o.optString("nationName", ""),
                treatyType = o.optString("treatyType", TreatyType.TRADE.name),
                terms = o.optString("terms", ""),
                status = o.optString("status", "ACTIVE"),
                valueAmount = o.optDouble("valueAmount", 0.0),
                day = o.optLong("day", 1L),
            )
        }
    }
}
