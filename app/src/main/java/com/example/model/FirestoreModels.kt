package com.example.model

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
    val callsign: String = "SEDO_Ops",
    val selectedCharacter: String = "SEDO",
    val characterChosenInitial: Boolean = false,
    val selectedOutfit: String = "sedo_desert_ops",
    val selectedWeaponSkin: String = "desert_gold",
    val xp: Long = 0L,
    val level: Long = 1L,
    val coins: Long = 250L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val dungeonStageUnlocked: Long = 1L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val lastWheelSpinDay: String = "",
    val rankTier: String = "BRONZE",
    val unlockedCosmetics: List<String> = listOf("sedo_desert_ops", "mno_shadow_rose", "desert_gold"),
    val unlockedWeapons: List<String> = GameCatalog.starterWeapons,
    val equippedWeapons: List<String> = GameCatalog.starterWeapons,
    val completedAchievements: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PresenceEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "",
    val online: Boolean = false,
    val status: String = "OFFLINE",
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchHistoryRecord(
    @DocumentId val id: String = "",
    val mode: String = "DUNGEON_COOP",
    val mapId: String = "desert_battlefield",
    val characterId: String = "SEDO",
    val kills: Long = 0L,
    val damageDealt: Long = 0L,
    val coinsEarned: Long = 0L,
    val xpEarned: Long = 0L,
    val outcome: String = "VICTORY",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreTransaction(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemType: String = "",
    val costCoins: Long = 0L,
    val balanceAfter: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionProgress(
    @DocumentId val id: String = "",
    val titleKey: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val rewardCoins: Long = 50L,
    val claimed: Boolean = false,
    val resetPeriod: String = "DAILY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val callsign: String = "",
    val rankTier: String = "BRONZE",
    val status: String = "ADDED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "",
    val selectedCharacter: String = "SEDO",
    val rankTier: String = "BRONZE",
    val level: Long = 1L,
    val kills: Long = 0L,
    val wins: Long = 0L,
    val score: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val roomCode: String = "",
    val mode: String = "BATTLE_ROYALE",
    val mapId: String = "desert_battlefield",
    val status: String = "WAITING",
    val publicRoom: Boolean = true,
    val maxPlayers: Long = 8L,
    val memberUids: List<String> = emptyList(),
    val safeZoneRadius: Double = 1200.0,
    val winnerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val playerUid: String = "",
    val callsign: String = "",
    val characterId: String = "SEDO",
    val outfitId: String = "sedo_desert_ops",
    val weaponSkinId: String = "desert_gold",
    val team: String = "ALPHA",
    val ready: Boolean = false,
    val online: Boolean = true,
    val x: Double = 200.0,
    val y: Double = 420.0,
    val vx: Double = 0.0,
    val vy: Double = 0.0,
    val aimAngle: Double = 0.0,
    val animState: String = "IDLE",
    val facingRight: Boolean = true,
    val hp: Long = 100L,
    val armor: Long = 50L,
    val weaponId: String = "kestrel_ar",
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val alive: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val channel: String = "ROOM",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomEvent(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val eventType: String = "SHOT",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val dx: Double = 0.0,
    val dy: Double = 0.0,
    val weaponId: String = "kestrel_ar",
    val damage: Long = 0L,
    val targetUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val rankTier: String = "BRONZE",
    val channel: String = "GLOBAL",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomVoicePacket(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val speakerUid: String = "",
    val callsign: String = "",
    val team: String = "SOLO",
    val speaking: Boolean = false,
    val micMuted: Boolean = true,
    val seq: Long = 0L,
    val audioB64: String = "",
    val blockedListenerUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebRtcSignal(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val type: String = "OFFER",
    val sdpOrCandidate: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)
