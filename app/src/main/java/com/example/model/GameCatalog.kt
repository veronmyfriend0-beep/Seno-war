package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.i18n.AppLanguage

enum class CharacterId { SEDO, MNO }

enum class WeaponCategory(val en: String, val ar: String) {
    ASSAULT_RIFLE("Assault Rifle", "بندقية هجومية"),
    SMG("SMG", "رشاش خفيف"),
    SHOTGUN("Shotgun", "بندقية صيد"),
    SNIPER("Sniper Rifle", "قناصة"),
    PISTOL("Pistol", "مسدس"),
    LMG("Machine Gun", "رشاش ثقيل"),
    MELEE("Melee", "سلاح أبيض"),
    EXPLOSIVE("Explosive", "متفجرات")
}

enum class WeaponRarity(val en: String, val ar: String, val colorHex: Long) {
    COMMON("Common", "عادي", 0xFF9AA8C2),
    RARE("Rare", "نادر", 0xFF3B82F6),
    EPIC("Epic", "ملحمي", 0xFFA855F7),
    LEGENDARY("Legendary", "أسطوري", 0xFFF59E0B)
}

enum class AttachmentType(val en: String, val ar: String) {
    RED_DOT("Red Dot Sight", "منظار نقطة حمراء"),
    SCOPE_4X("4x Tactical Scope", "منظار 4x"),
    EXTENDED_MAG("Extended Mag", "مخزن موسّع"),
    SUPPRESSOR("Suppressor", "كاتم صوت"),
    TACTICAL_GRIP("Tactical Grip", "مقبض تكتيكي")
}

data class WeaponDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val category: WeaponCategory,
    val rarity: WeaponRarity,
    val ammoType: String,
    val ammoBoxKey: String,
    val spriteKey: String = "wpn_$id",
    val sourceFacesLeft: Boolean = true,
    val damage: Int,
    val fireIntervalMs: Long,
    val magSize: Int,
    val reloadMs: Long,
    val projectileSpeed: Float,
    val spreadRad: Float,
    val recoilKick: Float,
    val pellets: Int = 1,
    val critMultiplier: Float = 1.6f,
    val isMelee: Boolean = false,
    val isExplosive: Boolean = false,
    val blastRadius: Float = 0f,
    val defaultAttachments: List<AttachmentType> = emptyList(),
    val accentColor: Color = Color(0xFFF5A623),
    val priceCoins: Int = 0,
    val isStarter: Boolean = false
) {
    fun displayName(lang: AppLanguage) = if (lang == AppLanguage.AR) nameAr else nameEn
}

enum class GameModeId(
    val wireKey: String,
    val en: String,
    val ar: String,
    val descEn: String,
    val descAr: String,
    val defaultMaxPlayers: Int
) {
    DUNGEON_COOP(
        "DUNGEON_COOP",
        "Dungeon Co-op",
        "تعاون الدنجن (10 مراحل)",
        "10 Roguelike stages, hidden treasure rooms, monsters & bosses.",
        "10 مراحل روجلايك، غرف كنوز مخفية، وحوش وزعماء.",
        4
    ),
    BATTLE_ROYALE(
        "BATTLE_ROYALE",
        "Battle Royale",
        "باتل رويال",
        "Scavenge gear inside a shrinking safe zone. Last survivor wins.",
        "اجمع العتاد داخل منطقة آمنة متقلصة. البقاء للأقوى.",
        16
    ),
    TEAM_DEATHMATCH(
        "TEAM_DEATHMATCH",
        "4v4 Team Battle",
        "قتال الفرق 4 ضد 4",
        "Alpha vs Bravo respawn skirmishes to 15 team eliminations.",
        "مواجهات فريق ألفا ضد برافو مع إعادة انتشار.",
        8
    ),
    SOLO_COMBAT(
        "SOLO_COMBAT",
        "Solo Combat",
        "القتال الفردي",
        "Ranked every-operative-for-themselves tactical duel.",
        "مبارزة تكتيكية فردية لتسلق التصنيف.",
        8
    ),
    DUO_SQUAD(
        "DUO_SQUAD",
        "2v2 Duo Squad",
        "ثنائي 2 ضد 2",
        "Coordinate with your partner in fast-paced tactical team clashes.",
        "نسّق مع شريكك في مواجهات ثنائية سريعة.",
        4
    ),
    PVP_ARENA(
        "PVP_ARENA",
        "1v1 PvP Duel",
        "مواجهة ثنائية 1 ضد 1",
        "Direct 1v1 real-time duel between two operatives.",
        "مبارزة مباشرة 1 ضد 1 في الوقت الحقيقي.",
        2
    )
}

data class MapEnvironment(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundColor: Color,
    val platformColor: Color,
    val accentColor: Color,
    val hazardType: String,
    val useDesertBgImage: Boolean = false
) {
    fun displayName(lang: AppLanguage) = if (lang == AppLanguage.AR) nameAr else nameEn
}

data class DungeonStage(
    val stageNumber: Int,
    val titleEn: String,
    val titleAr: String,
    val mapId: String,
    val enemyCount: Int,
    val turretCount: Int,
    val hiddenRooms: Int,
    val bossNameEn: String,
    val bossNameAr: String,
    val bossHp: Int,
    val rewardCoins: Int,
    val rewardXp: Int
)

enum class CosmeticType(val wireKey: String, val en: String, val ar: String) {
    OUTFIT("OUTFIT", "Character Outfit", "زي الشخصية"),
    WEAPON_SKIN("WEAPON_SKIN", "Weapon Skin", "مظهر السلاح"),
    EMOTE("EMOTE", "Victory Emote", "حركة النصر"),
    FRAME("FRAME", "Profile Frame", "إطار الملف")
}

data class StoreItem(
    val id: String,
    val type: CosmeticType,
    val targetCharacter: CharacterId?,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String,
    val priceCoins: Int,
    val accentColor: Color,
    val rarity: WeaponRarity
)

data class DailyRewardDef(
    val day: Int,
    val coins: Int,
    val xp: Int,
    val labelEn: String,
    val labelAr: String
)

object GameCatalog {
    val starterWeapons: List<String> = listOf("kestrel_ar", "dune_pistol", "tactical_blade")

    val weapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "kestrel_ar",
            nameEn = "M416 Gold",
            nameAr = "M416 الذهبية",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = WeaponRarity.RARE,
            ammoType = "5.56mm",
            ammoBoxKey = "ammo_556",
            damage = 22,
            fireIntervalMs = 115L,
            magSize = 30,
            reloadMs = 1350L,
            projectileSpeed = 1280f,
            spreadRad = 0.045f,
            recoilKick = 4.5f,
            defaultAttachments = listOf(AttachmentType.RED_DOT, AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFFF5A623),
            priceCoins = 0,
            isStarter = true
        ),
        WeaponDef(
            id = "dune_pistol",
            nameEn = "Dune-9 Gold",
            nameAr = "ديون-9 الذهبي",
            category = WeaponCategory.PISTOL,
            rarity = WeaponRarity.COMMON,
            ammoType = "9mm",
            ammoBoxKey = "ammo_9mm",
            damage = 19,
            fireIntervalMs = 210L,
            magSize = 15,
            reloadMs = 850L,
            projectileSpeed = 1050f,
            spreadRad = 0.03f,
            recoilKick = 3f,
            accentColor = Color(0xFFEAB308),
            priceCoins = 0,
            isStarter = true
        ),
        WeaponDef(
            id = "tactical_blade",
            nameEn = "Ember Blade",
            nameAr = "نصل اللهب القتالي",
            category = WeaponCategory.MELEE,
            rarity = WeaponRarity.RARE,
            ammoType = "Edge",
            ammoBoxKey = "ammo_melee",
            damage = 48,
            fireIntervalMs = 340L,
            magSize = 999,
            reloadMs = 100L,
            projectileSpeed = 480f,
            spreadRad = 0f,
            recoilKick = 1f,
            isMelee = true,
            accentColor = Color(0xFFFF6B35),
            priceCoins = 0,
            isStarter = true
        ),
        WeaponDef(
            id = "akm_rifle",
            nameEn = "AKM-47 Classic",
            nameAr = "AKM-47 الكلاسيكية",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = WeaponRarity.RARE,
            ammoType = "7.62mm",
            ammoBoxKey = "ammo_762",
            damage = 28,
            fireIntervalMs = 135L,
            magSize = 30,
            reloadMs = 1500L,
            projectileSpeed = 1220f,
            spreadRad = 0.058f,
            recoilKick = 6.2f,
            defaultAttachments = listOf(AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFFD97706),
            priceCoins = 190
        ),
        WeaponDef(
            id = "scar_cyan",
            nameEn = "SCAR Cyber-L",
            nameAr = "SCAR السايبر الأزرق",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = WeaponRarity.EPIC,
            ammoType = "5.56mm",
            ammoBoxKey = "ammo_556",
            damage = 24,
            fireIntervalMs = 108L,
            magSize = 32,
            reloadMs = 1300L,
            projectileSpeed = 1320f,
            spreadRad = 0.038f,
            recoilKick = 4.0f,
            defaultAttachments = listOf(AttachmentType.SUPPRESSOR, AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFF00D2D3),
            priceCoins = 260
        ),
        WeaponDef(
            id = "famas_crimson",
            nameEn = "FAMAS Crimson",
            nameAr = "فاماس القرمزية",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = WeaponRarity.EPIC,
            ammoType = "5.56mm",
            ammoBoxKey = "ammo_556",
            damage = 21,
            fireIntervalMs = 92L,
            magSize = 30,
            reloadMs = 1250L,
            projectileSpeed = 1300f,
            spreadRad = 0.048f,
            recoilKick = 4.4f,
            defaultAttachments = listOf(AttachmentType.RED_DOT, AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFFEF4444),
            priceCoins = 290
        ),
        WeaponDef(
            id = "viper_smg",
            nameEn = "Viper Neon Uzi",
            nameAr = "فايبر النيون",
            category = WeaponCategory.SMG,
            rarity = WeaponRarity.COMMON,
            ammoType = "9mm",
            ammoBoxKey = "ammo_9mm",
            damage = 14,
            fireIntervalMs = 72L,
            magSize = 36,
            reloadMs = 1100L,
            projectileSpeed = 1120f,
            spreadRad = 0.07f,
            recoilKick = 2.8f,
            defaultAttachments = listOf(AttachmentType.SUPPRESSOR, AttachmentType.EXTENDED_MAG),
            accentColor = Color(0xFF00D2D3),
            priceCoins = 160
        ),
        WeaponDef(
            id = "mp5_gold",
            nameEn = "MP5 Gold Ops",
            nameAr = "MP5 الذهبية",
            category = WeaponCategory.SMG,
            rarity = WeaponRarity.RARE,
            ammoType = "9mm",
            ammoBoxKey = "ammo_9mm",
            damage = 17,
            fireIntervalMs = 85L,
            magSize = 35,
            reloadMs = 1150L,
            projectileSpeed = 1160f,
            spreadRad = 0.052f,
            recoilKick = 3.1f,
            defaultAttachments = listOf(AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFFF59E0B),
            priceCoins = 210
        ),
        WeaponDef(
            id = "ump_arctic",
            nameEn = "UMP-45 Arctic",
            nameAr = "UMP-45 القطبي",
            category = WeaponCategory.SMG,
            rarity = WeaponRarity.RARE,
            ammoType = ".300/.45",
            ammoBoxKey = "ammo_300",
            damage = 20,
            fireIntervalMs = 98L,
            magSize = 28,
            reloadMs = 1200L,
            projectileSpeed = 1180f,
            spreadRad = 0.048f,
            recoilKick = 3.6f,
            defaultAttachments = listOf(AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFF94A3B8),
            priceCoins = 220
        ),
        WeaponDef(
            id = "p90_gold",
            nameEn = "P90 Royal PDW",
            nameAr = "P90 الملكي",
            category = WeaponCategory.SMG,
            rarity = WeaponRarity.EPIC,
            ammoType = "9mm",
            ammoBoxKey = "ammo_9mm",
            damage = 16,
            fireIntervalMs = 76L,
            magSize = 50,
            reloadMs = 1400L,
            projectileSpeed = 1200f,
            spreadRad = 0.055f,
            recoilKick = 3.0f,
            defaultAttachments = listOf(AttachmentType.EXTENDED_MAG, AttachmentType.RED_DOT),
            accentColor = Color(0xFFFBBF24),
            priceCoins = 270
        ),
        WeaponDef(
            id = "revolver_crimson",
            nameEn = "Crimson .45 Magnum",
            nameAr = "ماغنوم .45 القرمزي",
            category = WeaponCategory.PISTOL,
            rarity = WeaponRarity.RARE,
            ammoType = ".300/.45",
            ammoBoxKey = "ammo_300",
            damage = 38,
            fireIntervalMs = 360L,
            magSize = 6,
            reloadMs = 1150L,
            projectileSpeed = 1340f,
            spreadRad = 0.02f,
            recoilKick = 7.5f,
            critMultiplier = 1.85f,
            accentColor = Color(0xFFDC2626),
            priceCoins = 130
        ),
        WeaponDef(
            id = "sandstorm_sg",
            nameEn = "S1897 Sandstorm",
            nameAr = "شوتجن عاصفة الرمال",
            category = WeaponCategory.SHOTGUN,
            rarity = WeaponRarity.EPIC,
            ammoType = "12G",
            ammoBoxKey = "ammo_12g",
            damage = 14,
            fireIntervalMs = 620L,
            magSize = 8,
            reloadMs = 1750L,
            projectileSpeed = 980f,
            spreadRad = 0.22f,
            recoilKick = 11f,
            pellets = 6,
            defaultAttachments = listOf(AttachmentType.TACTICAL_GRIP),
            accentColor = Color(0xFFFF6B35),
            priceCoins = 240
        ),
        WeaponDef(
            id = "titan_lmg",
            nameEn = "Titan Mk14 Suppressed",
            nameAr = "تايتان Mk14 كاتم",
            category = WeaponCategory.LMG,
            rarity = WeaponRarity.EPIC,
            ammoType = "7.62mm",
            ammoBoxKey = "ammo_762",
            damage = 31,
            fireIntervalMs = 130L,
            magSize = 40,
            reloadMs = 1950L,
            projectileSpeed = 1380f,
            spreadRad = 0.04f,
            recoilKick = 6.2f,
            defaultAttachments = listOf(AttachmentType.SUPPRESSOR, AttachmentType.EXTENDED_MAG),
            accentColor = Color(0xFF3B82F6),
            priceCoins = 340
        ),
        WeaponDef(
            id = "horizon_sr",
            nameEn = "AWM Crimson Sniper",
            nameAr = "قناصة AWM القرمزية",
            category = WeaponCategory.SNIPER,
            rarity = WeaponRarity.LEGENDARY,
            ammoType = ".300/.45",
            ammoBoxKey = "ammo_300",
            damage = 82,
            fireIntervalMs = 950L,
            magSize = 6,
            reloadMs = 1900L,
            projectileSpeed = 1850f,
            spreadRad = 0.006f,
            recoilKick = 14f,
            critMultiplier = 2.0f,
            defaultAttachments = listOf(AttachmentType.SCOPE_4X, AttachmentType.SUPPRESSOR),
            accentColor = Color(0xFFEF4444),
            priceCoins = 420
        ),
        WeaponDef(
            id = "bolt_galaxy_sr",
            nameEn = "Nebula Bolt Sniper",
            nameAr = "قناصة السديم البنفسجية",
            category = WeaponCategory.SNIPER,
            rarity = WeaponRarity.LEGENDARY,
            ammoType = ".300/.45",
            ammoBoxKey = "ammo_300",
            damage = 88,
            fireIntervalMs = 1020L,
            magSize = 5,
            reloadMs = 1950L,
            projectileSpeed = 1920f,
            spreadRad = 0.005f,
            recoilKick = 14.5f,
            critMultiplier = 2.1f,
            defaultAttachments = listOf(AttachmentType.SCOPE_4X),
            accentColor = Color(0xFFA855F7),
            priceCoins = 460
        ),
        WeaponDef(
            id = "frag_launcher",
            nameEn = "Pyro RPG-40",
            nameAr = "قاذف الصواريخ RPG-40",
            category = WeaponCategory.EXPLOSIVE,
            rarity = WeaponRarity.LEGENDARY,
            ammoType = "40mm RPG",
            ammoBoxKey = "ammo_rpg",
            damage = 94,
            fireIntervalMs = 1100L,
            magSize = 4,
            reloadMs = 2100L,
            projectileSpeed = 780f,
            spreadRad = 0.02f,
            recoilKick = 12f,
            isExplosive = true,
            blastRadius = 165f,
            accentColor = Color(0xFFFF4757),
            priceCoins = 520
        ),
        WeaponDef(
            id = "knife_stealth",
            nameEn = "Stealth Bayonet",
            nameAr = "حربة التخفي",
            category = WeaponCategory.MELEE,
            rarity = WeaponRarity.RARE,
            ammoType = "Edge",
            ammoBoxKey = "ammo_melee",
            damage = 54,
            fireIntervalMs = 310L,
            magSize = 999,
            reloadMs = 100L,
            projectileSpeed = 480f,
            spreadRad = 0f,
            recoilKick = 1f,
            isMelee = true,
            accentColor = Color(0xFF94A3B8),
            priceCoins = 110
        ),
        WeaponDef(
            id = "pan_dragon",
            nameEn = "Golden Dragon Pan",
            nameAr = "مقلاة التنين الذهبية",
            category = WeaponCategory.MELEE,
            rarity = WeaponRarity.EPIC,
            ammoType = "Edge",
            ammoBoxKey = "ammo_melee",
            damage = 64,
            fireIntervalMs = 390L,
            magSize = 999,
            reloadMs = 100L,
            projectileSpeed = 480f,
            spreadRad = 0f,
            recoilKick = 2f,
            isMelee = true,
            accentColor = Color(0xFFF5A623),
            priceCoins = 150
        ),
        WeaponDef(
            id = "bat_dragon",
            nameEn = "Dragon War Bat",
            nameAr = "مضرب التنين القتالي",
            category = WeaponCategory.MELEE,
            rarity = WeaponRarity.RARE,
            ammoType = "Edge",
            ammoBoxKey = "ammo_melee",
            damage = 58,
            fireIntervalMs = 360L,
            magSize = 999,
            reloadMs = 100L,
            projectileSpeed = 480f,
            spreadRad = 0f,
            recoilKick = 2f,
            isMelee = true,
            accentColor = Color(0xFFDC2626),
            priceCoins = 140
        )
    )

    val maps: List<MapEnvironment> = listOf(
        MapEnvironment(
            id = "desert_battlefield",
            nameEn = "Desert Battlefield",
            nameAr = "ساحة الصحراء",
            skyTop = Color(0xFF1D4E89),
            skyBottom = Color(0xFF7EC8E3),
            groundColor = Color(0xFFC88A4B),
            platformColor = Color(0xFFD6A868),
            accentColor = Color(0xFFF5A623),
            hazardType = "Dune Mines",
            useDesertBgImage = true
        ),
        MapEnvironment(
            id = "abandoned_base",
            nameEn = "Abandoned Military Base",
            nameAr = "القاعدة العسكرية المهجورة",
            skyTop = Color(0xFF1E293B),
            skyBottom = Color(0xFF475569),
            groundColor = Color(0xFF334155),
            platformColor = Color(0xFF4B5563),
            accentColor = Color(0xFFEAB308),
            hazardType = "Laser Grid"
        ),
        MapEnvironment(
            id = "dense_forest",
            nameEn = "Dense Forest",
            nameAr = "الغابة الكثيفة",
            skyTop = Color(0xFF0F2922),
            skyBottom = Color(0xFF2E6F5E),
            groundColor = Color(0xFF1E4620),
            platformColor = Color(0xFF4A6B3E),
            accentColor = Color(0xFF2ED573),
            hazardType = "Thorn Traps"
        ),
        MapEnvironment(
            id = "industrial_city",
            nameEn = "Industrial City",
            nameAr = "المدينة الصناعية",
            skyTop = Color(0xFF1A1F2C),
            skyBottom = Color(0xFF3D4856),
            groundColor = Color(0xFF2B303A),
            platformColor = Color(0xFF525B6B),
            accentColor = Color(0xFFFF6B35),
            hazardType = "Steam Vents"
        ),
        MapEnvironment(
            id = "snow_zone",
            nameEn = "Snow-Covered Military Zone",
            nameAr = "المنطقة العسكرية الثلجية",
            skyTop = Color(0xFF1B3B5A),
            skyBottom = Color(0xFF8ECAE6),
            groundColor = Color(0xFFD8E9F0),
            platformColor = Color(0xFF9DB4C0),
            accentColor = Color(0xFF00D2D3),
            hazardType = "Frostbite"
        ),
        MapEnvironment(
            id = "underground_bunker",
            nameEn = "Underground Bunker",
            nameAr = "المخبأ تحت الأرض",
            skyTop = Color(0xFF090C12),
            skyBottom = Color(0xFF1B2230),
            groundColor = Color(0xFF262E3D),
            platformColor = Color(0xFF3B4659),
            accentColor = Color(0xFF00D2D3),
            hazardType = "Shock Coils"
        ),
        MapEnvironment(
            id = "ancient_dungeon",
            nameEn = "Ancient Dungeon",
            nameAr = "الدنجن العتيق",
            skyTop = Color(0xFF140E1C),
            skyBottom = Color(0xFF2E1F3D),
            groundColor = Color(0xFF3E3247),
            platformColor = Color(0xFF6B5B7B),
            accentColor = Color(0xFFA855F7),
            hazardType = "Cursed Spikes"
        ),
        MapEnvironment(
            id = "ruined_castle",
            nameEn = "Ruined Castle",
            nameAr = "القلعة المدمرة",
            skyTop = Color(0xFF1C2541),
            skyBottom = Color(0xFF3A506B),
            groundColor = Color(0xFF495057),
            platformColor = Color(0xFF6C757D),
            accentColor = Color(0xFFF5A623),
            hazardType = "Collapsing Masonry"
        ),
        MapEnvironment(
            id = "underground_lab",
            nameEn = "Underground Laboratory",
            nameAr = "المختبر السري",
            skyTop = Color(0xFF07191A),
            skyBottom = Color(0xFF113F42),
            groundColor = Color(0xFF18363B),
            platformColor = Color(0xFF2B6066),
            accentColor = Color(0xFF2ED573),
            hazardType = "Bio Acid"
        ),
        MapEnvironment(
            id = "volcanic_arena",
            nameEn = "Volcanic Combat Arena",
            nameAr = "ساحة البركان",
            skyTop = Color(0xFF1E0808),
            skyBottom = Color(0xFF5C1A12),
            groundColor = Color(0xFF2B1B17),
            platformColor = Color(0xFF5D3A2E),
            accentColor = Color(0xFFFF4757),
            hazardType = "Magma Surge"
        )
    )

    val dungeonStages: List<DungeonStage> = listOf(
        DungeonStage(1, "Outer Dunes Gate", "بوابة الكثبان الخارجية", "desert_battlefield", 6, 1, 1, "Sand Warden", "حارس الرمال", 260, 90, 120),
        DungeonStage(2, "Bunker Perimeter", "محيط القاعدة المهجورة", "abandoned_base", 8, 2, 1, "Iron Sentry", "الحارس الحديدي", 320, 110, 150),
        DungeonStage(3, "Emerald Ambush", "كمين الغابة الكثيفة", "dense_forest", 9, 2, 2, "Canopy Stalker", "صياد الظلال", 380, 130, 180),
        DungeonStage(4, "Foundry Core", "قلب المصنع الصناعي", "industrial_city", 11, 3, 2, "Smelter Mech", "عملاق الصهر", 450, 160, 220),
        DungeonStage(5, "Glacier Command", "قيادة الجليد", "snow_zone", 12, 3, 2, "Frost Goliath", "جالوت الصقيع", 520, 190, 260),
        DungeonStage(6, "Vault Sector 0", "قطاع المخبأ صفر", "underground_bunker", 14, 4, 2, "Cipher Turret Alpha", "البرج المشفر", 600, 220, 300),
        DungeonStage(7, "Sunken Catacombs", "سراديب الدنجن العتيق", "ancient_dungeon", 15, 4, 3, "Relic Guardian", "حامي الآثار", 680, 260, 350),
        DungeonStage(8, "Broken Keep", "الحصن المنهار", "ruined_castle", 17, 5, 3, "Dread Knight", "فارس الرعب", 760, 300, 400),
        DungeonStage(9, "Bio-Reactor Wing", "جناح المختبر السري", "underground_lab", 18, 5, 3, "Mutant Alpha", "المتحور ألفا", 860, 350, 460),
        DungeonStage(10, "Caldera Throne", "عرش البركان الأخير", "volcanic_arena", 22, 6, 4, "Obsidian Overlord", "سيد الأوبسيديان", 1100, 500, 650)
    )

    val storeItems: List<StoreItem> = listOf(
        StoreItem("sedo_desert_ops", CosmeticType.OUTFIT, CharacterId.SEDO, "Desert Ops Camo", "تمويه عمليات الصحراء", "Standard tactical desert uniform.", "الزي التكتيكي الصحراوي القياسي.", 0, Color(0xFFD6A868), WeaponRarity.COMMON),
        StoreItem("sedo_crimson_ops", CosmeticType.OUTFIT, CharacterId.SEDO, "Red Military Uniform", "الزي العسكري الأحمر", "Elite crimson military armor & gold chevrons.", "زي عسكري قرمزي احترافي بشارات ذهبية.", 200, Color(0xFFDC2626), WeaponRarity.EPIC),
        StoreItem("outfit_red_shirt", CosmeticType.OUTFIT, null, "Red Combat Shirt", "قميص أحمر تكتيكي", "Crisp tactical crimson button combat shirt.", "قميص أحمر عصري بتصميم قتالي.", 140, Color(0xFFEF4444), WeaponRarity.RARE),
        StoreItem("outfit_red_pajama", CosmeticType.OUTFIT, null, "Red Pajama Set", "بنطال وقميص نوم أحمر", "Coordinated red shirt & matching red pajama pants.", "طقم بنطال نوم أحمر متناسق مع قميص أحمر.", 170, Color(0xFFE11D48), WeaponRarity.RARE),
        StoreItem("sedo_stealth_black", CosmeticType.OUTFIT, CharacterId.SEDO, "Night Shadow Ops", "عمليات الظل الليلي", "Matte obsidian tactical gear.", "عتاد تكتيكي أسود ليلي.", 180, Color(0xFF4B5563), WeaponRarity.RARE),
        StoreItem("sedo_arctic_wolf", CosmeticType.OUTFIT, CharacterId.SEDO, "Arctic Vanguard", "طليعة القطب", "Frost-camo winter armor accent.", "مظهر تكتيكي ثلجي للعمليات.", 260, Color(0xFF00D2D3), WeaponRarity.EPIC),
        StoreItem("sedo_crimson_guard", CosmeticType.OUTFIT, CharacterId.SEDO, "Crimson Commander", "القائد القرمزي", "Elite ruby-gold combat trim.", "حلة القائد القرمزي الذهبية.", 420, Color(0xFFFF4757), WeaponRarity.LEGENDARY),
        StoreItem("mno_shadow_rose", CosmeticType.OUTFIT, CharacterId.MNO, "Classic Crimson Rose", "الوردة الكلاسيكية", "MNO's signature white & obsidian ensemble.", "الزي الأبيض والأسود المميز لمنو.", 0, Color(0xFFF43F5E), WeaponRarity.COMMON),
        StoreItem("mno_crimson_ops", CosmeticType.OUTFIT, CharacterId.MNO, "MNO Red Military", "زي منو العسكري الأحمر", "Tactical crimson regiment uniform with gold trim.", "زي عسكري أحمر احترافي لمنو.", 210, Color(0xFFDC2626), WeaponRarity.EPIC),
        StoreItem("mno_emerald_sage", CosmeticType.OUTFIT, CharacterId.MNO, "Emerald Tactician", "حكيمة الزمرد", "Verdant emerald trim & visor glow.", "لمسات زمردية وتألق تكتيكي.", 220, Color(0xFF2ED573), WeaponRarity.RARE),
        StoreItem("mno_cyber_valkyrie", CosmeticType.OUTFIT, CharacterId.MNO, "Cyber Sentinel", "الحارسة السيبرانية", "Neon cyan tactical aura.", "هالة سيبرانية زرقاء متوهجة.", 340, Color(0xFF3B82F6), WeaponRarity.EPIC),
        StoreItem("mno_royal_ivory", CosmeticType.OUTFIT, CharacterId.MNO, "Royal Gold Aura", "الهالة الملكية الذهبية", "Imperial gilded victory trim.", "زخرفة ملكية ذهبية للنصر.", 480, Color(0xFFF5A623), WeaponRarity.LEGENDARY),
        StoreItem("desert_gold", CosmeticType.WEAPON_SKIN, null, "Seno Gold Trim", "طلاء سينو الذهبي", "Brushed desert gold alloy.", "سبيكة ذهب صحراوي مصقول.", 0, Color(0xFFF5A623), WeaponRarity.COMMON),
        StoreItem("obsidian_carbon", CosmeticType.WEAPON_SKIN, null, "Obsidian Carbon", "كربون الأوبسيديان", "Stealth matte carbon fiber.", "ألياف كربونية داكنة.", 150, Color(0xFF64748B), WeaponRarity.RARE),
        StoreItem("crimson_dragon", CosmeticType.WEAPON_SKIN, null, "Crimson Dragon", "التنين القرمزي", "Ember-forged barrel finish.", "طلاء ناري قرمزي.", 280, Color(0xFFFF4757), WeaponRarity.EPIC),
        StoreItem("arctic_ice", CosmeticType.WEAPON_SKIN, null, "Cryo Frost", "صقيع الكريو", "Crystalline glacial weapon finish.", "طلاء جليدي متبلور.", 360, Color(0xFF00D2D3), WeaponRarity.LEGENDARY),
        StoreItem("emote_salute", CosmeticType.EMOTE, null, "Tactical Salute", "تحية تكتيكية", "Victory celebration salute.", "تحية النصر التكتيكية.", 120, Color(0xFF2ED573), WeaponRarity.RARE),
        StoreItem("frame_commander", CosmeticType.FRAME, null, "Gold Crown Frame", "إطار التاج الذهبي", "Ornate commander profile border.", "إطار القائد الذهبي الفاخر.", 300, Color(0xFFF5A623), WeaponRarity.EPIC)
    )

    val dailyRewards: List<DailyRewardDef> = listOf(
        DailyRewardDef(1, 75, 50, "75 Coins", "75 عملة"),
        DailyRewardDef(2, 100, 80, "100 Coins", "100 عملة"),
        DailyRewardDef(3, 140, 100, "140 Coins", "140 عملة"),
        DailyRewardDef(4, 180, 130, "180 Coins", "180 عملة"),
        DailyRewardDef(5, 220, 160, "220 Coins", "220 عملة"),
        DailyRewardDef(6, 280, 200, "280 Coins", "280 عملة"),
        DailyRewardDef(7, 450, 350, "450 Jackpot!", "جائزة كبرى 450!")
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun mapById(id: String): MapEnvironment = maps.firstOrNull { it.id == id } ?: maps.first()
    fun stageByNumber(num: Int): DungeonStage = dungeonStages.firstOrNull { it.stageNumber == num } ?: dungeonStages.first()
    fun itemById(id: String): StoreItem? = storeItems.firstOrNull { it.id == id }
}
