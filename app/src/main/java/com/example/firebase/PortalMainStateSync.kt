package com.example.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Native Android Firestore real-time synchronizer for the shared cross-device
 * `/portal/mainState` document. Works seamlessly across Android APK devices and
 * the live Vercel web portal without requiring Google Sign-In.
 */
class PortalMainStateSync(
    context: Context,
    databaseId: String
) {
    companion object {
        private const val TAG = "PortalMainStateSync"
        private const val PREFS_NAME = "nykss_cloud_sync_prefs"
        private const val KEY_DEVICE_ID = "device_id"
        private const val MAX_STATE_BYTES = 880_000
    }

    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    private val docRef = firestore.collection("portal").document("mainState")
    private val currentVersion = AtomicLong(0L)
    private val hasInitialSnapshot = AtomicBoolean(false)
    private val isWriting = AtomicBoolean(false)
    @Volatile
    private var lastPushedJson: String = ""

    private val deviceId: String = run {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank() && existing.length <= 72) {
            existing
        } else {
            val fresh = "and_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            prefs.edit().putString(KEY_DEVICE_ID, fresh).apply()
            fresh
        }
    }

    fun observeMainState(
        onRemoteState: (stateJson: String) -> Unit,
        onRemoteEmpty: () -> Unit,
        onError: (message: String) -> Unit
    ): ListenerRegistration {
        return docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "observeMainState snapshot error: ${error.code}", error)
                onError(error.code.name)
                return@addSnapshotListener
            }
            if (snapshot == null || !snapshot.exists()) {
                hasInitialSnapshot.set(true)
                onRemoteEmpty()
                return@addSnapshotListener
            }
            val remoteVer = snapshot.getLong("version") ?: 0L
            updateVersionAtLeast(remoteVer)
            val remoteDevice = snapshot.getString("deviceId") ?: ""
            val stateJson = snapshot.getString("stateJson") ?: ""
            val alreadyInitialized = hasInitialSnapshot.getAndSet(true)
            val isOwnEcho = isWriting.get() ||
                (alreadyInitialized && remoteDevice == deviceId && stateJson == lastPushedJson)

            if (!isOwnEcho && stateJson.length > 1) {
                onRemoteState(stateJson)
            } else if (stateJson.length > 1) {
                // Still confirm live status even on own echo
                onRemoteState("")
            }
        }
    }

    suspend fun fetchLatestFromServer(): String? {
        return try {
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                docRef.get().await()
            }
            hasInitialSnapshot.set(true)
            if (!snap.exists()) return null
            val remoteVer = snap.getLong("version") ?: 0L
            updateVersionAtLeast(remoteVer)
            snap.getString("stateJson")?.takeIf { it.length > 1 }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "fetchLatestFromServer failed", e)
            null
        }
    }

    suspend fun pushMainState(rawJson: String): Result<Unit> {
        if (rawJson.length < 2) return Result.success(Unit)
        return try {
            if (!hasInitialSnapshot.get() || currentVersion.get() == 0L) {
                runCatching {
                    val existing = docRef.get().await()
                    if (existing.exists()) {
                        updateVersionAtLeast(existing.getLong("version") ?: 0L)
                    }
                    hasInitialSnapshot.set(true)
                }
            }

            val safeJson = trimToSafeByteSize(rawJson)
            val nextVersion = (currentVersion.get() + 1L).coerceAtLeast(1L)
            val payload = hashMapOf<String, Any>(
                "stateJson" to safeJson,
                "version" to nextVersion,
                "deviceId" to deviceId,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            isWriting.set(true)
            try {
                docRef.set(payload).await()
                updateVersionAtLeast(nextVersion)
                lastPushedJson = safeJson
                Result.success(Unit)
            } catch (firstErr: Exception) {
                // Retry once on version conflict by fetching latest server version
                val latest = runCatching { docRef.get(Source.SERVER).await() }.getOrNull()
                val remoteVer = latest?.getLong("version") ?: currentVersion.get()
                val retryVer = (maxOf(remoteVer, currentVersion.get()) + 1L).coerceAtLeast(1L)
                val retryPayload = hashMapOf<String, Any>(
                    "stateJson" to safeJson,
                    "version" to retryVer,
                    "deviceId" to deviceId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(retryPayload).await()
                updateVersionAtLeast(retryVer)
                lastPushedJson = safeJson
                Result.success(Unit)
            } finally {
                isWriting.set(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "pushMainState failed", e)
            Result.failure(e)
        }
    }

    private fun updateVersionAtLeast(candidate: Long) {
        while (true) {
            val prev = currentVersion.get()
            if (candidate <= prev) return
            if (currentVersion.compareAndSet(prev, candidate)) return
        }
    }

    private fun utf8Bytes(text: String): Int =
        text.toByteArray(StandardCharsets.UTF_8).size

    private fun trimToSafeByteSize(rawJson: String): String {
        if (utf8Bytes(rawJson) <= MAX_STATE_BYTES) return rawJson
        return try {
            val obj = JSONObject(rawJson)

            val logs = obj.optJSONArray("auditLogs")
            if (logs != null && logs.length() > 150) {
                val trimmed = JSONArray()
                for (i in 0 until 150) trimmed.put(logs.get(i))
                obj.put("auditLogs", trimmed)
            }
            var candidate = obj.toString()
            if (utf8Bytes(candidate) <= MAX_STATE_BYTES) return candidate

            val gallery = obj.optJSONArray("gallery")
            if (gallery != null && gallery.length() > 0) {
                val kept = JSONArray()
                for (i in 0 until gallery.length()) {
                    kept.put(gallery.get(i))
                    obj.put("gallery", kept)
                    if (utf8Bytes(obj.toString()) > MAX_STATE_BYTES) {
                        kept.remove(kept.length() - 1)
                        break
                    }
                }
                obj.put("gallery", kept)
            }
            candidate = obj.toString()
            if (utf8Bytes(candidate) <= MAX_STATE_BYTES) return candidate

            val biodata = obj.optJSONArray("biodata")
            if (biodata != null) {
                for (i in 0 until biodata.length()) {
                    val item = biodata.optJSONObject(i) ?: continue
                    val photo = item.optString("photo", "")
                    if (photo.length > 60_000) {
                        item.put("photo", "")
                    }
                }
            }
            candidate = obj.toString()
            if (utf8Bytes(candidate) <= MAX_STATE_BYTES) return candidate

            val paymentInfo = obj.optJSONObject("paymentInfo")
            if (paymentInfo != null && paymentInfo.optString("qrImage", "").length > 120_000) {
                paymentInfo.put("qrImage", "")
            }
            obj.toString()
        } catch (_: Exception) {
            rawJson.take(MAX_STATE_BYTES / 3)
        }
    }
}
