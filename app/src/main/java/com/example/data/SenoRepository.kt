package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FriendEntry
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.GlobalChatMessage
import com.example.model.LeaderboardEntry
import com.example.model.MatchHistoryRecord
import com.example.model.MissionProgress
import com.example.model.MultiplayerRoom
import com.example.model.PresenceEntry
import com.example.model.RoomEvent
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.RoomVoicePacket
import com.example.model.StoreItem
import com.example.model.StoreTransaction
import com.example.model.UserProfile
import com.example.model.WeaponDef
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class SenoRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private var lastChatTimestampMs = 0L

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun computeRankTier(level: Long, wins: Long): String {
        val pts = level * 100 + wins * 60
        return when {
            pts >= 2200 -> "COMMANDER"
            pts >= 1400 -> "DIAMOND"
            pts >= 900 -> "PLATINUM"
            pts >= 500 -> "GOLD"
            pts >= 250 -> "SILVER"
            else -> "BRONZE"
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryRecord>> =
        db.collection("users").document(userId).collection("match_history")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { it.toObjects(MatchHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeTransactions(userId: String): Flow<List<StoreTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { it.toObjects(StoreTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMissions(userId: String): Flow<List<MissionProgress>> =
        db.collection("users").document(userId).collection("missions")
            .snapshots()
            .map { it.toObjects(MissionProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> =
        db.collection("users").document(userId).collection("friends")
            .snapshots()
            .map { it.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereGreaterThanOrEqualTo("score", 0)
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { it.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observePresenceMap(): Flow<Map<String, PresenceEntry>> =
        db.collection("presence")
            .snapshots()
            .map { snap ->
                snap.toObjects(PresenceEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.userId.ifBlank { it.id } }
            }

    suspend fun updatePresence(userId: String, callsign: String, online: Boolean, status: String) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != userId) return
        val cleanCallsign = callsign.trim().take(24).let { if (it.length < 2) "SEDO_Ops" else it }
        val safeStatus = when {
            !online -> "OFFLINE"
            status in listOf("ONLINE", "IN_MATCH", "OFFLINE") -> status
            else -> "ONLINE"
        }
        try {
            db.collection("presence").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "callsign" to cleanCallsign,
                    "online" to online,
                    "status" to safeStatus,
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "presence/$uid")
        }
    }

    fun observeWaitingRooms(): Flow<List<MultiplayerRoom>> =
        db.collection("rooms")
            .whereEqualTo("status", "WAITING")
            .limit(20)
            .snapshots()
            .map { it.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeRoom(roomId: String): Flow<MultiplayerRoom?> =
        db.collection("rooms").document(roomId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeRoomPlayers(roomId: String): Flow<List<RoomPlayer>> =
        db.collection("rooms").document(roomId).collection("players")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { it.toObjects(RoomPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeRoomVoice(roomId: String): Flow<List<RoomVoicePacket>> =
        db.collection("rooms").document(roomId).collection("voice")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { it.toObjects(RoomVoicePacket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    private fun com.google.firebase.Timestamp?.toNanos(): Long =
        if (this == null) Long.MAX_VALUE else seconds * 1_000_000_000L + nanoseconds

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> =
        db.collection("rooms").document(roomId).collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt.toNanos() }
                    .takeLast(40)
            }

    fun observeRoomEvents(roomId: String): Flow<List<RoomEvent>> =
        db.collection("rooms").document(roomId).collection("events")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt.toNanos() }
                    .takeLast(30)
            }

    fun observeGlobalChat(): Flow<List<GlobalChatMessage>> =
        db.collection("global_chat")
            .whereEqualTo("channel", "GLOBAL")
            .snapshots()
            .map { snap ->
                snap.toObjects(GlobalChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt.toNanos() }
                    .takeLast(40)
            }

    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val cleanCallsign = (displayName?.trim()?.take(20) ?: "SEDO_Ops").let {
                if (it.length < 2) "SEDO_Ops" else it
            }
            if (!snap.exists()) {
                val initialProfile = mapOf(
                    "userId" to uid,
                    "callsign" to cleanCallsign,
                    "selectedCharacter" to "SEDO",
                    "selectedOutfit" to "sedo_desert_ops",
                    "selectedWeaponSkin" to "desert_gold",
                    "xp" to 0L,
                    "level" to 1L,
                    "coins" to 300L,
                    "kills" to 0L,
                    "deaths" to 0L,
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "dungeonStageUnlocked" to 1L,
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "rankTier" to "BRONZE",
                    "unlockedCosmetics" to listOf("sedo_desert_ops", "mno_shadow_rose", "desert_gold"),
                    "unlockedWeapons" to GameCatalog.starterWeapons,
                    "equippedWeapons" to GameCatalog.starterWeapons,
                    "completedAchievements" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(initialProfile).await()

                val lbData = mapOf(
                    "userId" to uid,
                    "callsign" to cleanCallsign,
                    "selectedCharacter" to "SEDO",
                    "rankTier" to "BRONZE",
                    "level" to 1L,
                    "kills" to 0L,
                    "wins" to 0L,
                    "score" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("leaderboard").document(uid).set(lbData).await()
                seedDefaultMissions(uid)
            } else {
                // Backfill weapon arrays for pre-upgrade Firestore profiles
                val needsWeapons = !snap.contains("unlockedWeapons") || !snap.contains("equippedWeapons")
                if (needsWeapons) {
                    userRef.update(
                        mapOf(
                            "unlockedWeapons" to GameCatalog.starterWeapons,
                            "equippedWeapons" to GameCatalog.starterWeapons,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun seedDefaultMissions(uid: String) {
        val missionsRef = db.collection("users").document(uid).collection("missions")
        val existing = missionsRef.get().await()
        if (!existing.isEmpty) return

        val defaults = listOf(
            "daily_eliminations" to Triple("Eliminate 15 Hostiles", 15L, 100L) to "DAILY",
            "daily_dungeon_clear" to Triple("Clear 1 Dungeon Stage", 1L, 120L) to "DAILY",
            "weekly_victories" to Triple("Achieve 5 Combat Wins", 5L, 320L) to "WEEKLY"
        )
        defaults.forEach { (idTriple, period) ->
            val (id, meta) = idTriple
            missionsRef.document(id).set(
                mapOf(
                    "titleKey" to meta.first,
                    "progress" to 0L,
                    "target" to meta.second,
                    "rewardCoins" to meta.third,
                    "claimed" to false,
                    "resetPeriod" to period,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun selectCharacter(userId: String, characterId: String, profile: UserProfile? = null): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(characterId in listOf("SEDO", "MNO"))
            val currentOutfitDef = profile?.selectedOutfit?.let { GameCatalog.itemById(it) }
            val keepCurrent = currentOutfitDef != null &&
                (currentOutfitDef.targetCharacter == null || currentOutfitDef.targetCharacter.name == characterId) &&
                currentOutfitDef.id in (profile?.unlockedCosmetics ?: emptyList())
            val nextOutfit = if (keepCurrent) profile!!.selectedOutfit else {
                if (characterId == "SEDO") "sedo_desert_ops" else "mno_shadow_rose"
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedCharacter" to characterId,
                    "selectedOutfit" to nextOutfit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "selectedCharacter" to characterId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCallsign(userId: String, newCallsign: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clean = newCallsign.trim().take(24)
            require(clean.length in 2..24) { "Callsign must be 2..24 characters" }
            db.collection("users").document(uid).update(
                mapOf("callsign" to clean, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf("callsign" to clean, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(userId: String, profile: UserProfile): Result<Int> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val today = todayDateKey()
            if (profile.lastDailyClaimDay == today) {
                return Result.failure(IllegalStateException("Already claimed today"))
            }
            val nextDay = ((profile.dailyStreak % 7L) + 1L).toInt()
            val reward = GameCatalog.dailyRewards.first { it.day == nextDay }
            val newCoins = (profile.coins + reward.coins).coerceAtMost(10_000_000L)
            val newXp = profile.xp + reward.xp
            val newLevel = (1L + newXp / 250L).coerceAtMost(500L)
            val newRank = computeRankTier(newLevel, profile.wins)

            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "rankTier" to newRank,
                    "dailyStreak" to nextDay.toLong(),
                    "lastDailyClaimDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).collection("transactions").document().set(
                mapOf(
                    "itemId" to "daily_day_$nextDay",
                    "itemType" to "DAILY_REWARD",
                    "costCoins" to 0L,
                    "balanceAfter" to newCoins,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reward.coins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseOrEquipStoreItem(userId: String, profile: UserProfile, item: StoreItem): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val owned = item.id in profile.unlockedCosmetics
            val updatedUnlocked = if (owned) profile.unlockedCosmetics else {
                if (profile.coins < item.priceCoins) {
                    return Result.failure(IllegalStateException("Insufficient coins"))
                }
                (profile.unlockedCosmetics + item.id).take(50)
            }
            val newBalance = if (owned) profile.coins else (profile.coins - item.priceCoins)

            val updates = mutableMapOf<String, Any>(
                "coins" to newBalance,
                "unlockedCosmetics" to updatedUnlocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when (item.type.wireKey) {
                "OUTFIT" -> {
                    item.targetCharacter?.let { updates["selectedCharacter"] = it.name }
                    updates["selectedOutfit"] = item.id
                }
                "WEAPON_SKIN" -> updates["selectedWeaponSkin"] = item.id
            }
            db.collection("users").document(uid).update(updates).await()

            if (!owned) {
                db.collection("users").document(uid).collection("transactions").document().set(
                    mapOf(
                        "itemId" to item.id,
                        "itemType" to item.type.wireKey,
                        "costCoins" to item.priceCoins.toLong(),
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun equipOwnedCosmetic(userId: String, profile: UserProfile, item: StoreItem): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (item.id !in profile.unlockedCosmetics) {
                return Result.failure(IllegalStateException("Item is locked — purchase in Store first"))
            }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            when (item.type.wireKey) {
                "OUTFIT" -> {
                    item.targetCharacter?.let { updates["selectedCharacter"] = it.name }
                    updates["selectedOutfit"] = item.id
                }
                "WEAPON_SKIN" -> updates["selectedWeaponSkin"] = item.id
                else -> return Result.success(Unit)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseOrEquipWeapon(userId: String, profile: UserProfile, weapon: WeaponDef): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ownedSet = (profile.unlockedWeapons + GameCatalog.starterWeapons).toSet()
            val alreadyOwned = weapon.id in ownedSet
            val updatedUnlocked = if (alreadyOwned) ownedSet.toList().take(30) else {
                if (profile.coins < weapon.priceCoins) {
                    return Result.failure(IllegalStateException("Insufficient coins"))
                }
                (ownedSet + weapon.id).toList().take(30)
            }
            val newBalance = if (alreadyOwned) profile.coins else (profile.coins - weapon.priceCoins)
            val nextEquipped = (listOf(weapon.id) + profile.equippedWeapons.filter { it != weapon.id && it in updatedUnlocked })
                .distinct()
                .take(3)
                .ifEmpty { GameCatalog.starterWeapons }

            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newBalance,
                    "unlockedWeapons" to updatedUnlocked,
                    "equippedWeapons" to nextEquipped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (!alreadyOwned) {
                db.collection("users").document(uid).collection("transactions").document().set(
                    mapOf(
                        "itemId" to weapon.id,
                        "itemType" to "WEAPON",
                        "costCoins" to weapon.priceCoins.toLong(),
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWardrobeSelection(
        userId: String,
        profile: UserProfile,
        characterId: String,
        outfitId: String,
        weaponSkinId: String,
        equippedWeapons: List<String>
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(characterId in listOf("SEDO", "MNO"))
            val ownedCosmetics = profile.unlockedCosmetics.toSet()
            val ownedWeapons = (profile.unlockedWeapons + GameCatalog.starterWeapons).toSet()
            if (outfitId !in ownedCosmetics) {
                return Result.failure(IllegalStateException("Selected outfit is not owned"))
            }
            if (weaponSkinId !in ownedCosmetics) {
                return Result.failure(IllegalStateException("Selected weapon skin is not owned"))
            }
            val sanitizedWeapons = equippedWeapons.filter { it in ownedWeapons }.distinct().take(3)
            if (sanitizedWeapons.isEmpty()) {
                return Result.failure(IllegalStateException("At least one owned weapon is required"))
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedCharacter" to characterId,
                    "selectedOutfit" to outfitId,
                    "selectedWeaponSkin" to weaponSkinId,
                    "equippedWeapons" to sanitizedWeapons,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "selectedCharacter" to characterId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchOutcome(
        userId: String,
        profile: UserProfile,
        mode: String,
        mapId: String,
        characterId: String,
        kills: Int,
        deaths: Int,
        damageDealt: Int,
        coinsEarned: Int,
        xpEarned: Int,
        outcome: String,
        durationSeconds: Int,
        clearedDungeonStage: Int?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val won = outcome == "VICTORY" || outcome == "EXTRACTED"
            val newXp = profile.xp + xpEarned
            val newLevel = (1L + newXp / 250L).coerceAtMost(500L)
            val newCoins = (profile.coins + coinsEarned).coerceAtMost(10_000_000L)
            val newKills = profile.kills + kills
            val newDeaths = profile.deaths + deaths
            val newWins = profile.wins + if (won) 1L else 0L
            val newMatches = profile.matchesPlayed + 1L
            val newRank = computeRankTier(newLevel, newWins)
            val nextDungeonStage = if (clearedDungeonStage != null && won) {
                maxOf(profile.dungeonStageUnlocked, (clearedDungeonStage + 1L).coerceAtMost(10L))
            } else {
                profile.dungeonStageUnlocked
            }

            val achievements = profile.completedAchievements.toMutableSet()
            if (newKills >= 10) achievements.add("first_10_kills")
            if (newWins >= 1) achievements.add("first_victory")
            if (nextDungeonStage >= 5) achievements.add("dungeon_explorer")
            if (nextDungeonStage >= 10 && won && clearedDungeonStage == 10) achievements.add("caldera_conqueror")

            db.collection("users").document(uid).update(
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "coins" to newCoins,
                    "kills" to newKills,
                    "deaths" to newDeaths,
                    "wins" to newWins,
                    "matchesPlayed" to newMatches,
                    "dungeonStageUnlocked" to nextDungeonStage,
                    "rankTier" to newRank,
                    "completedAchievements" to achievements.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).collection("match_history").document().set(
                mapOf(
                    "mode" to mode,
                    "mapId" to mapId,
                    "characterId" to characterId,
                    "kills" to kills.toLong(),
                    "damageDealt" to damageDealt.toLong(),
                    "coinsEarned" to coinsEarned.toLong(),
                    "xpEarned" to xpEarned.toLong(),
                    "outcome" to outcome,
                    "durationSeconds" to durationSeconds.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val score = newKills * 25L + newWins * 150L + newLevel * 50L
            db.collection("leaderboard").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "callsign" to profile.callsign,
                    "selectedCharacter" to characterId,
                    "rankTier" to newRank,
                    "level" to newLevel,
                    "kills" to newKills,
                    "wins" to newWins,
                    "score" to score,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Increment active mission progress safely
            val missionsSnap = db.collection("users").document(uid).collection("missions").get().await()
            for (doc in missionsSnap.documents) {
                val claimed = doc.getBoolean("claimed") ?: false
                if (claimed) continue
                val currentProg = doc.getLong("progress") ?: 0L
                val target = doc.getLong("target") ?: 1L
                val delta = when (doc.id) {
                    "daily_eliminations" -> kills.toLong()
                    "daily_dungeon_clear" -> if (clearedDungeonStage != null && won) 1L else 0L
                    "weekly_victories" -> if (won) 1L else 0L
                    else -> 0L
                }
                if (delta > 0L) {
                    doc.reference.update(
                        mapOf(
                            "progress" to (currentProg + delta).coerceAtMost(target),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimMissionReward(userId: String, profile: UserProfile, mission: MissionProgress): Result<Unit> {
        val docPath = "users/$userId/missions/${mission.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(!mission.claimed && mission.progress >= mission.target)
            val newCoins = (profile.coins + mission.rewardCoins).coerceAtMost(10_000_000L)

            db.collection("users").document(uid).collection("missions").document(mission.id).update(
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addFriend(userId: String, friendUidOrName: String): Result<Unit> {
        val docPath = "users/$userId/friends"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clean = friendUidOrName.trim().take(24)
            require(clean.length >= 2) { "Enter at least 2 characters" }
            val safeId = clean.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "friend_${System.currentTimeMillis()}" }
            db.collection("users").document(uid).collection("friends").document(safeId).set(
                mapOf(
                    "friendUid" to safeId,
                    "callsign" to clean,
                    "rankTier" to "SILVER",
                    "status" to "ADDED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(userId: String, friendDocId: String): Result<Unit> {
        val docPath = "users/$userId/friends/$friendDocId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("friends").document(friendDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendGlobalChat(profile: UserProfile, text: String): Result<Unit> {
        val docPath = "global_chat"
        return try {
            val uid = requireUserId()
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastChatTimestampMs < 1200L) {
                return Result.failure(IllegalStateException("Slow down — spam protection active"))
            }
            val clean = text.trim().take(240)
            require(clean.isNotEmpty()) { "Message cannot be empty" }
            lastChatTimestampMs = nowMs
            db.collection("global_chat").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to profile.callsign,
                    "rankTier" to profile.rankTier,
                    "channel" to "GLOBAL",
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- MULTIPLAYER ROOMS ---

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    suspend fun createRoom(
        profile: UserProfile,
        mode: GameModeId,
        mapId: String,
        publicRoom: Boolean
    ): Result<String> {
        val roomRef = db.collection("rooms").document()
        return try {
            val uid = requireUserId()
            val roomId = roomRef.id
            val code = generateRoomCode()
            roomRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to profile.callsign,
                    "roomCode" to code,
                    "mode" to mode.wireKey,
                    "mapId" to mapId,
                    "status" to "WAITING",
                    "publicRoom" to publicRoom,
                    "maxPlayers" to mode.defaultMaxPlayers.toLong().coerceIn(2L, 16L),
                    "memberUids" to listOf(uid),
                    "safeZoneRadius" to 1200.0,
                    "winnerId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val initialTeam = when (mode) {
                GameModeId.BATTLE_ROYALE, GameModeId.SOLO_COMBAT, GameModeId.PVP_ARENA -> "SOLO"
                else -> "ALPHA"
            }
            joinRoomPlayerDoc(roomId, uid, profile, initialTeam, spawnX = 280.0)
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(profile: UserProfile, code: String): Result<String> {
        val cleanCode = code.trim().uppercase(Locale.US)
        return try {
            val uid = requireUserId()
            require(cleanCode.length in 4..10)
            val snap = db.collection("rooms")
                .whereEqualTo("status", "WAITING")
                .limit(100)
                .get()
                .await()
            val match = snap.documents
                .mapNotNull { doc ->
                    doc.toObject(MultiplayerRoom::class.java)?.let { doc.id to it }
                }
                .firstOrNull { (_, room) -> room.roomCode.equals(cleanCode, ignoreCase = true) }
                ?: return Result.failure(IllegalStateException("Room not found or already started"))
            joinExistingRoom(uid, profile, match.first, match.second)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "rooms")
            Result.failure(e)
        }
    }

    suspend fun findOrCreateQuickMatchRoom(
        profile: UserProfile,
        mode: GameModeId,
        mapId: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val snap = db.collection("rooms")
                .whereEqualTo("status", "WAITING")
                .limit(30)
                .get()
                .await()
            val candidate = snap.documents
                .mapNotNull { doc -> doc.toObject(MultiplayerRoom::class.java)?.let { doc.id to it } }
                .firstOrNull { (_, r) ->
                    r.publicRoom &&
                        r.mode == mode.wireKey &&
                        r.memberUids.size < r.maxPlayers &&
                        uid !in r.memberUids
                }
            if (candidate != null) {
                joinExistingRoom(uid, profile, candidate.first, candidate.second)
            } else {
                createRoom(profile, mode, mapId, publicRoom = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "rooms")
            Result.failure(e)
        }
    }

    suspend fun joinExistingRoom(uid: String, profile: UserProfile, roomId: String, room: MultiplayerRoom): Result<String> {
        return try {
            val slotIndex = if (uid in room.memberUids) room.memberUids.indexOf(uid) else room.memberUids.size
            if (uid !in room.memberUids) {
                if (room.memberUids.size >= room.maxPlayers) {
                    return Result.failure(IllegalStateException("Room is full"))
                }
                db.collection("rooms").document(roomId).update(
                    mapOf(
                        "memberUids" to room.memberUids + uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val (team, spawnX) = when (room.mode) {
                "DUNGEON_COOP" -> "ALPHA" to (280.0 + slotIndex * 90.0)
                "TEAM_DEATHMATCH", "DUO_SQUAD" -> {
                    if (slotIndex % 2 == 0) "ALPHA" to (320.0 + (slotIndex / 2) * 90.0)
                    else "BRAVO" to (4180.0 - (slotIndex / 2) * 90.0)
                }
                else -> {
                    val ffaSpots = listOf(320.0, 4180.0, 2240.0, 1220.0, 3260.0, 740.0, 3680.0, 1740.0)
                    "SOLO" to ffaSpots[slotIndex % ffaSpots.size]
                }
            }
            joinRoomPlayerDoc(roomId, uid, profile, team, spawnX)
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    private suspend fun joinRoomPlayerDoc(roomId: String, uid: String, profile: UserProfile, team: String, spawnX: Double) {
        val primaryWeapon = profile.equippedWeapons.firstOrNull() ?: "kestrel_ar"
        db.collection("rooms").document(roomId).collection("players").document(uid).set(
            mapOf(
                "roomId" to roomId,
                "playerUid" to uid,
                "callsign" to profile.callsign,
                "characterId" to profile.selectedCharacter,
                "outfitId" to profile.selectedOutfit,
                "weaponSkinId" to profile.selectedWeaponSkin,
                "team" to team,
                "ready" to false,
                "online" to true,
                "x" to spawnX,
                "y" to 760.0,
                "vx" to 0.0,
                "vy" to 0.0,
                "aimAngle" to if (spawnX > 2200.0) 3.14159 else 0.0,
                "animState" to "IDLE",
                "facingRight" to (spawnX <= 2200.0),
                "hp" to 100L,
                "armor" to 50L,
                "weaponId" to primaryWeapon,
                "kills" to 0L,
                "deaths" to 0L,
                "alive" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun leaveRoom(room: MultiplayerRoom): Result<Unit> {
        val docPath = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            runCatching {
                db.collection("rooms").document(room.id).collection("players").document(uid).delete().await()
            }
            runCatching {
                db.collection("rooms").document(room.id).collection("voice").document(uid).delete().await()
            }
            if (room.hostId == uid) {
                if (room.status == "WAITING" || room.memberUids.size <= 1) {
                    db.collection("rooms").document(room.id).delete().await()
                } else {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "status" to "FINISHED",
                            "memberUids" to room.memberUids.filter { it != uid },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (uid in room.memberUids) {
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "memberUids" to room.memberUids.filter { it != uid },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePlayerReady(roomId: String, currentReady: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(roomId).collection("players").document(uid).update(
                mapOf("ready" to !currentReady, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId/players")
            Result.failure(e)
        }
    }

    suspend fun kickPlayer(room: MultiplayerRoom, targetUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(room.hostId == uid)
            db.collection("rooms").document(room.id).collection("players").document(targetUid).delete().await()
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "memberUids" to room.memberUids.filter { it != targetUid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(room: MultiplayerRoom): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(room.hostId == uid)
            db.collection("rooms").document(room.id).update(
                mapOf("status" to "IN_PROGRESS", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun finishOnlineRoom(roomId: String, winnerId: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to "FINISHED",
                    "winnerId" to winnerId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
        }
    }

    suspend fun sendRoomMessage(roomId: String, senderName: String, channel: String, text: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(240)
            require(clean.isNotEmpty())
            db.collection("rooms").document(roomId).collection("messages").document().set(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to senderName,
                    "channel" to channel,
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomId/messages")
            Result.failure(e)
        }
    }

    suspend fun syncLocalPlayerInRoom(
        roomId: String,
        outfitId: String,
        weaponSkinId: String,
        online: Boolean,
        x: Double,
        y: Double,
        vx: Double,
        vy: Double,
        aimAngle: Double,
        animState: String,
        facingRight: Boolean,
        hp: Long,
        armor: Long,
        weaponId: String,
        kills: Long,
        deaths: Long,
        alive: Boolean
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("rooms").document(roomId).collection("players").document(uid).update(
                mapOf(
                    "outfitId" to outfitId.take(64),
                    "weaponSkinId" to weaponSkinId.take(64),
                    "online" to online,
                    "x" to x.coerceIn(-500.0, 19000.0),
                    "y" to y.coerceIn(-500.0, 4500.0),
                    "vx" to vx.coerceIn(-2500.0, 2500.0),
                    "vy" to vy.coerceIn(-2500.0, 2500.0),
                    "aimAngle" to aimAngle.coerceIn(-6.29, 6.29),
                    "animState" to animState.take(24),
                    "facingRight" to facingRight,
                    "hp" to hp.coerceIn(0L, 200L),
                    "armor" to armor.coerceIn(0L, 100L),
                    "weaponId" to weaponId.take(32),
                    "kills" to kills.coerceIn(0L, 500L),
                    "deaths" to deaths.coerceIn(0L, 500L),
                    "alive" to alive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId/players/$uid")
        }
    }

    suspend fun broadcastRoomEvent(
        roomId: String,
        eventType: String,
        x: Double,
        y: Double,
        dx: Double,
        dy: Double,
        weaponId: String,
        damage: Long,
        targetUid: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("rooms").document(roomId).collection("events").document().set(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "eventType" to eventType,
                    "x" to x,
                    "y" to y,
                    "dx" to dx,
                    "dy" to dy,
                    "weaponId" to weaponId,
                    "damage" to damage,
                    "targetUid" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomId/events")
        }
    }

    suspend fun publishVoicePacket(
        roomId: String,
        callsign: String,
        team: String,
        speaking: Boolean,
        micMuted: Boolean,
        seq: Long,
        audioB64: String,
        blockedListenerUids: List<String>
    ) {
        val uid = auth.currentUser?.uid ?: return
        val cleanCallsign = callsign.trim().take(24).let { if (it.length < 2) "SEDO_Ops" else it }
        val cleanTeam = if (team in listOf("ALPHA", "BRAVO", "SOLO")) team else "SOLO"
        val cleanAudio = if (micMuted || !speaking) "" else audioB64.take(12000)
        val cleanBlocked = blockedListenerUids.distinct().take(16)
        try {
            db.collection("rooms").document(roomId).collection("voice").document(uid).set(
                mapOf(
                    "roomId" to roomId,
                    "speakerUid" to uid,
                    "callsign" to cleanCallsign,
                    "team" to cleanTeam,
                    "speaking" to (speaking && !micMuted),
                    "micMuted" to micMuted,
                    "seq" to seq.coerceIn(0L, 1_000_000_000L),
                    "audioB64" to cleanAudio,
                    "blockedListenerUids" to cleanBlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/$roomId/voice/$uid")
        }
    }

    suspend fun clearVoicePacket(roomId: String) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("rooms").document(roomId).collection("voice").document(uid).delete().await()
        }
    }
}
