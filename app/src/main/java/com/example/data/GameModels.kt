package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val language: String = "ar",
    val darkTheme: Boolean = true,
    val largeText: Boolean = false,
    val activeNationId: String = "egypt",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NationState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nationId: String = "egypt",
    val countryNameAr: String = "مصر",
    val countryNameEn: String = "Egypt",
    val leaderName: String = "القائد",
    val leaderTitle: String = "رئيس الجمهورية",
    val day: Long = 1L,
    val treasury: Double = 185.0,
    val gdpGrowth: Double = 4.2,
    val populationMillions: Double = 109.0,
    val happiness: Long = 72L,
    val educationIndex: Long = 68L,
    val stability: Long = 78L,
    val infrastructure: Long = 70L,
    val techLevel: Long = 3L,
    val universities: Long = 28L,
    val soldiers: Long = 450000L,
    val militaryPower: Long = 8400L,
    val weaponsStock: Long = 1200L,
    val missilesStock: Long = 140L,
    val nuclearWarheads: Long = 0L,
    val carsStock: Long = 3500L,
    val factoriesCars: Long = 3L,
    val factoriesWeapons: Long = 4L,
    val factoriesMissiles: Long = 2L,
    val factoriesNuclear: Long = 0L,
    val taxRate: Long = 22L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class ContactRole(val labelAr: String, val labelEn: String) {
    PRIME_MINISTER("رئيس الوزراء", "Prime Minister"),
    PRESIDENT("رئيس دولة", "President"),
    UN_ENVOY("مبعوث الأمم المتحدة", "UN Envoy"),
    CITIZEN("ممثل المواطنين", "Citizens Rep"),
    SUPPORT("الدعم الفني والمستشار", "24/7 Advisor");

    companion object {
        fun fromRaw(raw: String): ContactRole =
            entries.firstOrNull { it.name == raw } ?: PRIME_MINISTER
    }
}

@Keep
@IgnoreExtraProperties
data class DiplomacyMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactId: String = "prime_minister",
    val contactRole: String = ContactRole.PRIME_MINISTER.name,
    val sender: String = "USER",
    val text: String = "",
    val day: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class EventCategory(val labelAr: String, val labelEn: String) {
    WAR("حرب", "War"),
    CRISIS("أزمة", "Crisis"),
    UN("الأمم المتحدة", "UN"),
    ECONOMY("اقتصاد", "Economy"),
    DIPLOMACY("دبلوماسية", "Diplomacy"),
    TECH("تكنولوجيا", "Tech"),
    CITIZENS("المواطنون", "Citizens");

    companion object {
        fun fromRaw(raw: String): EventCategory =
            entries.firstOrNull { it.name == raw } ?: UN
    }
}

enum class EventSeverity(val labelAr: String, val labelEn: String) {
    LOW("منخفض", "Low"),
    MEDIUM("متوسط", "Medium"),
    HIGH("مرتفع", "High"),
    CRITICAL("حرج", "Critical");

    companion object {
        fun fromRaw(raw: String): EventSeverity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class WorldEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val deepAnalysis: String? = null,
    val category: String = EventCategory.UN.name,
    val severity: String = EventSeverity.MEDIUM.name,
    val targetNationId: String? = null,
    val day: Long = 1L,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TreatyType(val labelAr: String, val labelEn: String) {
    PEACE("معاهدة سلام", "Peace Treaty"),
    ALLIANCE("تحالف استراتيجي", "Strategic Alliance"),
    TRADE("اتفاقية تجارة", "Trade Deal"),
    MILITARY_AID("دعم عسكري", "Military Aid"),
    FINANCIAL_AID("مساعدة مالية", "Financial Aid"),
    WAR("حرب نشطة", "Active War"),
    PARTITION("تقسيم وغنائم حرب", "War Partition");

    companion object {
        fun fromRaw(raw: String): TreatyType =
            entries.firstOrNull { it.name == raw } ?: TRADE
    }
}

@Keep
@IgnoreExtraProperties
data class Treaty(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nationId: String = "",
    val nationName: String = "",
    val treatyType: String = TreatyType.TRADE.name,
    val terms: String = "",
    val status: String = "ACTIVE",
    val valueAmount: Double = 0.0,
    val day: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class RelationStatus(val labelAr: String, val labelEn: String) {
    ALLY("حليف", "Ally"),
    FRIENDLY("ودّي", "Friendly"),
    NEUTRAL("محايد", "Neutral"),
    TENSE("متوتر", "Tense"),
    WAR("في حرب", "At War"),
}

data class WorldNation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val flagEmoji: String,
    val leaderAr: String,
    val leaderEn: String,
    val regionAr: String,
    val regionEn: String,
    val mapX: Float, // Normalized 0..1 on img_world_map_art
    val mapY: Float,
    val defaultTreasury: Double,
    val defaultGdpGrowth: Double,
    val populationMillions: Double,
    val militaryPower: Int,
    val nuclearCapable: Boolean,
    val defaultRelation: Int, // -100..100
    val defaultStatus: RelationStatus,
    val activeCrisisAr: String?,
    val activeCrisisEn: String?,
)

data class DiplomacyContact(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val titleAr: String,
    val titleEn: String,
    val avatarEmoji: String,
    val role: ContactRole,
    val nationId: String? = null,
)

enum class FactoryType(
    val titleAr: String,
    val titleEn: String,
    val cost: Double,
    val descAr: String,
    val descEn: String,
) {
    CARS("مصنع سيارات", "Car Factory", 18.0, "إنتاج مركبات محلية وتصديرها للخزينة", "Produces vehicles for domestic use & export"),
    WEAPONS("مصنع أسلحة", "Arms Factory", 26.0, "تصنيع أسلحة متطورة ورفع القوة العسكرية", "Manufactures weapons & raises military power"),
    MISSILES("مجمّع صواريخ وقنابل", "Missile & Bomb Complex", 42.0, "ردع استراتيجي وصواريخ بعيدة المدى", "Strategic deterrence & long-range missiles"),
    NUCLEAR("منشأة نووية", "Nuclear Facility", 95.0, "برنامج ردع نووي يؤثر على موازين العالم", "Nuclear deterrence affecting global balance"),
}

enum class TradeGood(
    val titleAr: String,
    val titleEn: String,
    val unitPrice: Double,
    val batchQty: Long,
) {
    CARS("سيارات", "Vehicles", 0.015, 500L),
    WEAPONS("أسلحة", "Weapons", 0.06, 200L),
    MISSILES("صواريخ", "Missiles", 0.35, 25L),
}

enum class ImageResolutionOption(val label: String) {
    SIZE_1K("1K"),
    SIZE_2K("2K"),
    SIZE_4K("4K"),
}

enum class StudioPreset(val labelAr: String, val labelEn: String, val promptSuffix: String) {
    FLAG("علم وطني", "National Flag", "ceremonial sovereign national flag waving in golden sunset light, heraldic emblem, realistic fabric texture, ultra detailed, no text"),
    EMBLEM("شعار رسمي", "State Emblem", "luxury metallic gold and midnight navy official presidential state seal coat of arms emblem on dark slate background, symmetrical, no text"),
    CAPITAL("عاصمة مستقبلية", "Future Capital", "sweeping architectural aerial photograph of a grand modern futuristic capital city skyline at twilight with golden boulevards and illuminated civic plazas, no text"),
    DEFENSE("مفهوم دفاعي", "Defense Concept", "sleek futuristic naval flagship and aerial defense fleet cruising under crisp dawn sky, cinematic photorealistic concept art, no text"),
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}
