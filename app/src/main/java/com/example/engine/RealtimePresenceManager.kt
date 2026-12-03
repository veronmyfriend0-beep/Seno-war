package com.example.engine

import android.util.Log
import com.example.BuildConfig
import com.example.model.PresenceEntry
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Date

/**
 * Real-time presence manager backed by Firebase Realtime Database (`onDisconnect()`).
 * Automatically marks the player OFFLINE immediately when the app process terminates or
 * connection drops, while gracefully falling back to Firestore presence if RTDB URL is unavailable.
 */
class RealtimePresenceManager {
    private val rtdbRef: DatabaseReference? by lazy {
        runCatching {
            val db: FirebaseDatabase = runCatching {
                val envUrl = runCatching {
                    BuildConfig::class.java.getField("FIREBASE_RTDB_URL").get(null) as? String
                }.getOrNull().orEmpty()
                if (envUrl.isNotBlank()) {
                    Firebase.database(envUrl)
                } else {
                    Firebase.database(DEFAULT_RTDB_URL)
                }
            }.getOrElse {
                Firebase.database
            }
            db.reference
        }.onFailure {
            Log.w(TAG, "Realtime Database unavailable; using Firestore presence fallback", it)
        }.getOrNull()
    }

    private var connectedListener: ValueEventListener? = null
    private var connectedInfoRef: DatabaseReference? = null

    fun bindUserPresence(userId: String, callsign: String, online: Boolean, status: String) {
        val root = rtdbRef ?: return
        val cleanCallsign = callsign.trim().take(24).ifBlank { "SEDO_Ops" }
        val userStatusRef = root.child("presence").child(userId)

        if (!online) {
            runCatching {
                userStatusRef.setValue(
                    mapOf(
                        "userId" to userId,
                        "callsign" to cleanCallsign,
                        "online" to false,
                        "status" to "OFFLINE",
                        "lastSeenAt" to ServerValue.TIMESTAMP
                    )
                )
            }
            return
        }

        val offlinePayload = mapOf(
            "userId" to userId,
            "callsign" to cleanCallsign,
            "online" to false,
            "status" to "OFFLINE",
            "lastSeenAt" to ServerValue.TIMESTAMP
        )
        val onlinePayload = mapOf(
            "userId" to userId,
            "callsign" to cleanCallsign,
            "online" to true,
            "status" to status,
            "lastSeenAt" to ServerValue.TIMESTAMP
        )

        runCatching {
            connectedListener?.let { old -> connectedInfoRef?.removeEventListener(old) }
            val infoRef = root.child(".info/connected")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val isConnected = snapshot.getValue(Boolean::class.java) ?: false
                    if (!isConnected) return
                    userStatusRef.onDisconnect().setValue(offlinePayload)
                    userStatusRef.setValue(onlinePayload)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w(TAG, "RTDB presence listener cancelled: ${error.message}")
                }
            }
            connectedInfoRef = infoRef
            connectedListener = listener
            infoRef.addValueEventListener(listener)
        }
    }

    fun observeRtdbPresenceMap(): Flow<Map<String, PresenceEntry>> = callbackFlow {
        val root = rtdbRef
        if (root == null) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val ref = root.child("presence")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val result = mutableMapOf<String, PresenceEntry>()
                for (child in snapshot.children) {
                    val uid = child.child("userId").getValue(String::class.java)
                        ?: child.key.orEmpty()
                    if (uid.isBlank()) continue
                    val callsign = child.child("callsign").getValue(String::class.java) ?: ""
                    val online = child.child("online").getValue(Boolean::class.java) ?: false
                    val status = child.child("status").getValue(String::class.java) ?: "OFFLINE"
                    val lastSeenMs = child.child("lastSeenAt").getValue(Long::class.java)
                    val ts = lastSeenMs?.let { Timestamp(Date(it)) }
                    result[uid] = PresenceEntry(
                        id = uid,
                        userId = uid,
                        callsign = callsign,
                        online = online,
                        status = status,
                        lastSeenAt = ts
                    )
                }
                trySend(result)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "RTDB presence map cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun release(userId: String?, callsign: String?) {
        runCatching {
            connectedListener?.let { old -> connectedInfoRef?.removeEventListener(old) }
            connectedListener = null
            connectedInfoRef = null
            if (!userId.isNullOrBlank()) {
                rtdbRef?.child("presence")?.child(userId)?.setValue(
                    mapOf(
                        "userId" to userId,
                        "callsign" to (callsign ?: "SEDO_Ops"),
                        "online" to false,
                        "status" to "OFFLINE",
                        "lastSeenAt" to ServerValue.TIMESTAMP
                    )
                )
            }
        }
    }

    companion object {
        private const val TAG = "RealtimePresence"
        private const val DEFAULT_RTDB_URL =
            "https://gen-lang-client-0217476196-default-rtdb.firebaseio.com"
    }
}
