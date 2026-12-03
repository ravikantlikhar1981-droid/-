package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class PortalRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "ravikant.likhar1981@gmail.com"
        private const val TAG = "PortalRepository"
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore operation attempted without authenticated user")

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        val current = user ?: return false
        return current.isEmailVerified &&
            current.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = firestore.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val createData = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(160),
                    "displayName" to (user.displayName ?: "समिति सदस्य").take(120),
                    "role" to "member",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData).await()
            } else {
                val updateData = mapOf(
                    "email" to (user.email ?: "").take(160),
                    "displayName" to (user.displayName ?: "समिति सदस्य").take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ==================== REAL-TIME SNAPSHOT FLOWS ====================

    fun observePortalConfig(): Flow<PortalConfigDoc?> =
        firestore.collection("portal_config")
            .document("main")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null else parsePortalConfig(snap)
            }

    fun observeNotices(): Flow<List<NoticeDoc>> =
        firestore.collection("notices")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    doc.toObject(NoticeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }

    fun observeCommittee(): Flow<List<CommitteeMemberDoc>> =
        firestore.collection("committee")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.map { doc -> parseCommitteeMember(doc) }
                    .sortedBy { it.sortOrder }
            }

    fun observeCustomTabs(): Flow<List<CustomTabDoc>> =
        firestore.collection("custom_tabs")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.map { doc -> parseCustomTab(doc) }
            }

    fun observeGallery(): Flow<List<GalleryPhotoDoc>> =
        firestore.collection("gallery")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.map { doc -> parseGalleryPhoto(doc) }
            }

    fun observeMembers(uid: String, isAdmin: Boolean): Flow<List<MemberRecordDoc>> {
        val query = if (isAdmin) {
            firestore.collection("members")
        } else {
            firestore.collection("members").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.map { doc -> parseMember(doc) }
        }
    }

    fun observeTransactions(uid: String, isAdmin: Boolean): Flow<List<TransactionRecordDoc>> {
        val query = if (isAdmin) {
            firestore.collection("transactions")
        } else {
            firestore.collection("transactions").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.map { doc -> parseTransaction(doc) }
        }
    }

    fun observeStudents(uid: String, isAdmin: Boolean): Flow<List<StudentRecordDoc>> {
        val query = if (isAdmin) {
            firestore.collection("students")
        } else {
            firestore.collection("students").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.mapNotNull { doc ->
                doc.toObject(StudentRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }
    }

    fun observeBiodata(uid: String, isAdmin: Boolean): Flow<List<BiodataRecordDoc>> {
        val query = if (isAdmin) {
            firestore.collection("biodata")
        } else {
            firestore.collection("biodata").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.map { doc -> parseBiodata(doc) }
        }
    }

    fun observePasswordResetRequests(uid: String, isAdmin: Boolean): Flow<List<PasswordResetRequestDoc>> {
        val query = if (isAdmin) {
            firestore.collection("passwordResetRequests")
        } else {
            firestore.collection("passwordResetRequests").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.mapNotNull { doc ->
                doc.toObject(
                    PasswordResetRequestDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        }
    }

    suspend fun createPasswordResetRequest(jsonPayload: String): Result<Unit> {
        val uid = requireUserId()
        val obj = try {
            JSONObject(jsonPayload)
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = sanitizeDocId(obj.optString("id", "pr_${System.currentTimeMillis()}"), "pr")
        val path = "passwordResetRequests/$docId"
        return try {
            val req = PasswordResetRequestDoc(
                id = docId,
                userId = uid,
                targetMemberId = obj.optString("targetMemberId", ""),
                identifier = obj.optString("identifier", "request"),
                name = obj.optString("name", "सदस्य अनुरोध"),
                loginId = obj.optString("loginId", ""),
                role = obj.optString("role", "member"),
                mobile = obj.optString("mobile", ""),
                email = obj.optString("email", ""),
                requestedAt = obj.optString("requestedAt", ""),
                status = "pending",
                resolvedBy = "",
                resolvedAt = ""
            )
            firestore.collection("passwordResetRequests")
                .document(docId)
                .set(req.toCreateMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolvePasswordResetRequest(
        requestId: String,
        resolvedBy: String,
        resolvedAt: String
    ): Result<Unit> {
        requireUserId()
        val docId = sanitizeDocId(requestId, "pr")
        val path = "passwordResetRequests/$docId"
        return try {
            firestore.collection("passwordResetRequests")
                .document(docId)
                .update(PasswordResetRequestDoc.toResolveUpdateMap(resolvedBy, resolvedAt))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAuditLogs(uid: String, isAdmin: Boolean): Flow<List<AuditLogDoc>> {
        val query = if (isAdmin) {
            firestore.collection("auditLogs")
        } else {
            firestore.collection("auditLogs").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.mapNotNull { doc ->
                doc.toObject(
                    AuditLogDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        }
    }

    fun observePendingMemberFees(uid: String, isAdmin: Boolean): Flow<List<PendingMemberFeeDoc>> {
        val query = if (isAdmin) {
            firestore.collection("pendingMemberFees")
        } else {
            firestore.collection("pendingMemberFees").whereEqualTo("userId", uid)
        }
        return query.snapshots().map { querySnap ->
            querySnap.documents.map { doc -> parsePendingMemberFee(doc) }
        }
    }

    suspend fun createAuditLog(jsonPayload: String): Result<Unit> {
        val uid = requireUserId()
        val obj = try {
            JSONObject(jsonPayload)
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = sanitizeDocId(obj.optString("id", "al_${System.currentTimeMillis()}"), "al")
        val path = "auditLogs/$docId"
        return try {
            val entry = AuditLogDoc(
                id = docId,
                userId = uid,
                actorName = obj.optString("actorName", "समिति पदाधिकारी"),
                actorRole = obj.optString("actorRole", "admin"),
                actorRoleLabel = obj.optString("actorRoleLabel", "एडमिन"),
                actionType = obj.optString("actionType", "activity"),
                summary = obj.optString("summary", "गतिविधि दर्ज हुई"),
                timestampIso = obj.optString("timestampIso", "")
            )
            firestore.collection("auditLogs")
                .document(docId)
                .set(entry.toCreateMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== STRUCTURED NATIVE CLOUD WRITES ====================

    suspend fun syncWebPortalState(
        webJson: String,
        currentCloud: PortalCloudState,
        isAdmin: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val root = JSONObject(webJson)

            if (isAdmin) {
                syncConfigIfChanged(root, currentCloud.config, uid)
                syncNoticesDiff(root.optJSONArray("notices"), currentCloud.notices, uid)
                syncCommitteeDiff(root.optJSONArray("committee"), currentCloud.committee, uid)
                syncCustomTabsDiff(root.optJSONArray("customTabs"), currentCloud.customTabs, uid)
                syncGalleryDiff(root.optJSONArray("gallery"), currentCloud.gallery, uid)
            }

            syncMembersDiff(root.optJSONArray("users"), currentCloud.members, uid, isAdmin)
            syncTransactionsDiff(root.optJSONArray("transactions"), currentCloud.transactions, uid, isAdmin)
            syncStudentsDiff(root.optJSONArray("students"), currentCloud.students, uid, isAdmin)
            syncBiodataDiff(root.optJSONArray("biodata"), currentCloud.biodata, uid, isAdmin)
            syncPendingMemberFeesDiff(root.optJSONArray("pendingMemberFees"), currentCloud.pendingMemberFees, uid, isAdmin)

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "portal_sync")
            Result.failure(e)
        }
    }

    private suspend fun syncConfigIfChanged(
        root: JSONObject,
        existingConfig: PortalConfigDoc?,
        uid: String
    ) {
        val paymentObj = root.optJSONObject("paymentInfo")
        val openingObj = root.optJSONObject("openingBalances")
        val feeWinObj = root.optJSONObject("feeCollectionWindow")
        val matWin = root.optJSONObject("matrimonyWindow")
        val memWin = root.optJSONObject("membershipWindow")
        val stuWin = root.optJSONObject("studentWindow")
        val snCfg = root.optJSONObject("snConfig")

        val incoming = PortalConfigDoc(
            id = "main",
            configId = "main",
            officeAddress = root.optString("officeAddress", existingConfig?.officeAddress ?: ""),
            nextMemberSeq = root.optInt("nextMemberSeq", existingConfig?.nextMemberSeq ?: 1004).coerceIn(1, 9999999),
            nextMatrimonySeq = root.optInt("nextMatrimonySeq", existingConfig?.nextMatrimonySeq ?: 103).coerceIn(1, 9999999),
            matrimonyOpen = matWin?.optBoolean("isOpen", true) ?: (existingConfig?.matrimonyOpen ?: true),
            membershipOpen = memWin?.optBoolean("isOpen", true) ?: (existingConfig?.membershipOpen ?: true),
            studentOpen = stuWin?.optBoolean("isOpen", true) ?: (existingConfig?.studentOpen ?: true),
            studentSession = stuWin?.optString("session", "2026-27") ?: (existingConfig?.studentSession ?: "2026-27"),
            studentDeadline = stuWin?.optString("deadline", "2026-12-31") ?: (existingConfig?.studentDeadline ?: "2026-12-31"),
            studentNote = stuWin?.optString("note", "") ?: (existingConfig?.studentNote ?: ""),
            lastOfflineSn = snCfg?.optInt("lastOfflineSn", 189)?.coerceIn(0, 999999) ?: (existingConfig?.lastOfflineSn ?: 189),
            allowOldMemberSn = snCfg?.optBoolean("allowOldMemberSn", true) ?: (existingConfig?.allowOldMemberSn ?: true),
            paymentInfo = jsonObjectToMap(paymentObj),
            openingBalances = jsonObjectToMap(openingObj),
            feeCollectionWindow = if (feeWinObj != null) jsonObjectToMap(feeWinObj) else (existingConfig?.feeCollectionWindow ?: emptyMap()),
            updatedBy = uid
        )

        val changed = existingConfig == null ||
            existingConfig.officeAddress != incoming.officeAddress ||
            existingConfig.nextMemberSeq != incoming.nextMemberSeq ||
            existingConfig.nextMatrimonySeq != incoming.nextMatrimonySeq ||
            existingConfig.matrimonyOpen != incoming.matrimonyOpen ||
            existingConfig.membershipOpen != incoming.membershipOpen ||
            existingConfig.studentOpen != incoming.studentOpen ||
            existingConfig.studentSession != incoming.studentSession ||
            existingConfig.studentDeadline != incoming.studentDeadline ||
            existingConfig.studentNote != incoming.studentNote ||
            existingConfig.lastOfflineSn != incoming.lastOfflineSn ||
            existingConfig.allowOldMemberSn != incoming.allowOldMemberSn ||
            sanitizePaymentInfo(existingConfig.paymentInfo) != sanitizePaymentInfo(incoming.paymentInfo) ||
            sanitizeOpeningBalances(existingConfig.openingBalances) != sanitizeOpeningBalances(incoming.openingBalances) ||
            sanitizeFeeCollectionWindow(existingConfig.feeCollectionWindow) != sanitizeFeeCollectionWindow(incoming.feeCollectionWindow)

        if (!changed) return

        val docRef = firestore.collection("portal_config").document("main")
        try {
            if (existingConfig == null) {
                docRef.set(incoming.toCreateMap(uid)).await()
            } else {
                docRef.update(incoming.toUpdateMap(uid)).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingConfig == null) OperationType.CREATE else OperationType.UPDATE, "portal_config/main")
            throw e
        }
    }

    private suspend fun syncNoticesDiff(
        array: JSONArray?,
        existingList: List<NoticeDoc>,
        uid: String
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "n_${i + 1}"), "n")
            seenIds.add(docId)
            val incoming = NoticeDoc(
                id = docId,
                visibility = "community",
                title = obj.optString("title", "सूचना"),
                tag = obj.optString("tag", ""),
                date = obj.optString("date", ""),
                venue = obj.optString("venue", ""),
                body = obj.optString("body", ""),
                createdBy = uid
            )
            val prev = existingById[docId]
            val docRef = firestore.collection("notices").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(uid)).await()
            } else if (
                prev.title != incoming.title ||
                prev.tag != incoming.tag ||
                prev.date != incoming.date ||
                prev.venue != incoming.venue ||
                prev.body != incoming.body
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds }.forEach { removed ->
            firestore.collection("notices").document(removed.id).delete().await()
        }
    }

    private suspend fun syncCommitteeDiff(
        array: JSONArray?,
        existingList: List<CommitteeMemberDoc>,
        uid: String
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val rawId = obj.optString("id", "").ifBlank { "cm_${i + 1}" }
            val docId = sanitizeDocId(rawId, "cm")
            seenIds.add(docId)
            val incoming = CommitteeMemberDoc(
                id = docId,
                visibility = "community",
                name = obj.optString("name", "पदाधिकारी"),
                post = obj.optString("post", "सदस्य"),
                mobile = obj.optString("mobile", ""),
                area = obj.optString("area", ""),
                sortOrder = i,
                createdBy = uid
            )
            val prev = existingById[docId]
            val docRef = firestore.collection("committee").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(uid)).await()
            } else if (
                prev.name != incoming.name ||
                prev.post != incoming.post ||
                prev.mobile != incoming.mobile ||
                prev.area != incoming.area ||
                prev.sortOrder != incoming.sortOrder
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds }.forEach { removed ->
            firestore.collection("committee").document(removed.id).delete().await()
        }
    }

    private suspend fun syncCustomTabsDiff(
        array: JSONArray?,
        existingList: List<CustomTabDoc>,
        uid: String
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "ct_${i + 1}"), "ct")
            seenIds.add(docId)
            val entriesArr = obj.optJSONArray("entries")
            val entries = mutableListOf<Map<String, Any?>>()
            if (entriesArr != null) {
                for (j in 0 until entriesArr.length().coerceAtMost(50)) {
                    val eObj = entriesArr.optJSONObject(j) ?: continue
                    entries.add(
                        mapOf(
                            "id" to eObj.optString("id", "e_${j + 1}"),
                            "title" to eObj.optString("title", ""),
                            "date" to eObj.optString("date", "")
                        )
                    )
                }
            }
            val incoming = CustomTabDoc(
                id = docId,
                visibility = "community",
                title = obj.optString("title", "सूचना टैब"),
                subtitle = obj.optString("subtitle", ""),
                color = obj.optString("color", "purple"),
                description = obj.optString("description", ""),
                entries = entries,
                createdBy = uid
            )
            val prev = existingById[docId]
            val docRef = firestore.collection("custom_tabs").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(uid)).await()
            } else if (
                prev.title != incoming.title ||
                prev.subtitle != incoming.subtitle ||
                prev.color != incoming.color ||
                prev.description != incoming.description ||
                prev.entries != incoming.entries
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds }.forEach { removed ->
            firestore.collection("custom_tabs").document(removed.id).delete().await()
        }
    }

    private suspend fun syncGalleryDiff(
        array: JSONArray?,
        existingList: List<GalleryPhotoDoc>,
        uid: String
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val imageData = obj.optString("imageData", "").trim()
            if (imageData.isEmpty() || imageData.length > 250000) continue
            val docId = sanitizeDocId(obj.optString("id", "gal_${i + 1}"), "gal")
            seenIds.add(docId)
            val incoming = GalleryPhotoDoc(
                id = docId,
                visibility = "community",
                imageData = imageData,
                caption = obj.optString("caption", ""),
                date = obj.optString("date", ""),
                uploadedBy = obj.optString("uploadedBy", ""),
                createdBy = uid
            )
            val prev = existingById[docId]
            val docRef = firestore.collection("gallery").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(uid)).await()
            } else if (
                prev.imageData != incoming.imageData ||
                prev.caption != incoming.caption ||
                prev.date != incoming.date ||
                prev.uploadedBy != incoming.uploadedBy
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds }.forEach { removed ->
            firestore.collection("gallery").document(removed.id).delete().await()
        }
    }

    private suspend fun syncMembersDiff(
        array: JSONArray?,
        existingList: List<MemberRecordDoc>,
        uid: String,
        isAdmin: Boolean
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()
        val coreKeys = setOf("id", "userId", "loginId", "sn", "name", "mobile", "email", "address", "role", "joined", "createdAt", "updatedAt")

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "u_${i + 1}"), "u")
            val ownerUid = obj.optString("userId", "").ifBlank { uid }
            if (!isAdmin && ownerUid != uid) continue
            seenIds.add(docId)

            val extraMap = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k !in coreKeys && k != "password") {
                    val v = obj.opt(k)
                    if (v != null && v != JSONObject.NULL) {
                        extraMap[k] = v
                    }
                }
            }

            val incoming = MemberRecordDoc(
                id = docId,
                userId = ownerUid,
                loginId = obj.optString("loginId", "NYKSS-${i + 1}"),
                sn = obj.optString("sn", ""),
                name = obj.optString("name", "सदस्य"),
                mobile = obj.optString("mobile", ""),
                email = obj.optString("email", ""),
                address = obj.optString("address", ""),
                role = obj.optString("role", "member"),
                joined = obj.optString("joined", ""),
                extra = extraMap
            )

            val prev = existingById[docId]
            val docRef = firestore.collection("members").document(docId)
            if (prev == null) {
                if (isAdmin || incoming.role == "member") {
                    docRef.set(incoming.toCreateMap(if (isAdmin) ownerUid else uid, isAdmin)).await()
                }
            } else if (
                prev.loginId != incoming.loginId ||
                prev.sn != incoming.sn ||
                prev.name != incoming.name ||
                prev.mobile != incoming.mobile ||
                prev.email != incoming.email ||
                prev.address != incoming.address ||
                prev.role != incoming.role ||
                prev.joined != incoming.joined ||
                prev.extra != incoming.extra
            ) {
                docRef.update(incoming.toUpdateMap(isAdmin)).await()
            }
        }

        if (isAdmin) {
            existingList.filter { it.id !in seenIds }.forEach { removed ->
                firestore.collection("members").document(removed.id).delete().await()
            }
        }
    }

    private suspend fun syncTransactionsDiff(
        array: JSONArray?,
        existingList: List<TransactionRecordDoc>,
        uid: String,
        isAdmin: Boolean
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "t_${i + 1}"), "t")
            val ownerUid = obj.optString("cloudOwnerUid", "").ifBlank { uid }
            if (!isAdmin && ownerUid != uid) continue
            seenIds.add(docId)

            val incoming = TransactionRecordDoc(
                id = docId,
                userId = ownerUid,
                receiptNo = obj.optString("receiptNo", "NYKSS-REC-${i + 1}"),
                type = obj.optString("type", "income"),
                txCategory = obj.optString("txCategory", "other"),
                amount = obj.optDouble("amount", 0.0),
                person = obj.optString("person", "सदस्य"),
                purpose = obj.optString("purpose", "सहयोग राशि"),
                mode = obj.optString("mode", "UPI"),
                utr = obj.optString("utr", ""),
                verified = obj.optBoolean("verified", false),
                date = obj.optString("date", ""),
                memberRefId = obj.optString("userId", "")
            )

            val prev = existingById[docId]
            val docRef = firestore.collection("transactions").document(docId)
            if (prev == null) {
                if (isAdmin || (!incoming.verified && incoming.type == "income")) {
                    docRef.set(incoming.toCreateMap(if (isAdmin) ownerUid else uid, isAdmin)).await()
                }
            } else if (isAdmin && (
                prev.receiptNo != incoming.receiptNo ||
                prev.type != incoming.type ||
                prev.txCategory != incoming.txCategory ||
                prev.amount != incoming.amount ||
                prev.person != incoming.person ||
                prev.purpose != incoming.purpose ||
                prev.mode != incoming.mode ||
                prev.utr != incoming.utr ||
                prev.verified != incoming.verified ||
                prev.date != incoming.date ||
                prev.memberRefId != incoming.memberRefId
            )) {
                docRef.update(incoming.toAdminUpdateMap()).await()
            }
        }

        if (isAdmin) {
            existingList.filter { it.id !in seenIds }.forEach { removed ->
                firestore.collection("transactions").document(removed.id).delete().await()
            }
        }
    }

    private suspend fun syncStudentsDiff(
        array: JSONArray?,
        existingList: List<StudentRecordDoc>,
        uid: String,
        isAdmin: Boolean
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "s_${i + 1}"), "s")
            val ownerUid = obj.optString("cloudOwnerUid", "").ifBlank { uid }
            if (!isAdmin && ownerUid != uid) continue
            seenIds.add(docId)

            val incoming = StudentRecordDoc(
                id = docId,
                userId = ownerUid,
                regNo = obj.optString("regNo", "STU-2026-${i + 1}"),
                session = obj.optString("session", "2026-27"),
                name = obj.optString("name", "विद्यार्थी"),
                father = obj.optString("father", ""),
                mother = obj.optString("mother", ""),
                dob = obj.optString("dob", ""),
                gender = obj.optString("gender", ""),
                studentClass = obj.optString("studentClass", ""),
                percent = obj.optString("percent", ""),
                school = obj.optString("school", ""),
                mobile = obj.optString("mobile", ""),
                address = obj.optString("address", ""),
                date = obj.optString("date", "")
            )

            val prev = existingById[docId]
            val docRef = firestore.collection("students").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(if (isAdmin) ownerUid else uid)).await()
            } else if (
                prev.regNo != incoming.regNo ||
                prev.session != incoming.session ||
                prev.name != incoming.name ||
                prev.father != incoming.father ||
                prev.mother != incoming.mother ||
                prev.dob != incoming.dob ||
                prev.gender != incoming.gender ||
                prev.studentClass != incoming.studentClass ||
                prev.percent != incoming.percent ||
                prev.school != incoming.school ||
                prev.mobile != incoming.mobile ||
                prev.address != incoming.address ||
                prev.date != incoming.date
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds && (isAdmin || it.userId == uid) }.forEach { removed ->
            firestore.collection("students").document(removed.id).delete().await()
        }
    }

    private suspend fun syncBiodataDiff(
        array: JSONArray?,
        existingList: List<BiodataRecordDoc>,
        uid: String,
        isAdmin: Boolean
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()
        val coreKeys = setOf(
            "id", "cloudOwnerUid", "userId", "profileCode", "type", "maritalStatus",
            "name", "dob", "age", "gotra", "mamaGotra", "education", "job",
            "income", "city", "verificationStatus", "createdAt", "updatedAt"
        )

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "b_${i + 1}"), "b")
            val ownerUid = obj.optString("cloudOwnerUid", "").ifBlank { uid }
            if (!isAdmin && ownerUid != uid) continue
            seenIds.add(docId)

            val detailsMap = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k !in coreKeys) {
                    val v = obj.opt(k)
                    if (v != null && v != JSONObject.NULL) {
                        detailsMap[k] = v
                    }
                }
            }

            val incoming = BiodataRecordDoc(
                id = docId,
                userId = ownerUid,
                profileCode = obj.optString("profileCode", "MAT-${101 + i}"),
                type = obj.optString("type", "वर"),
                maritalStatus = obj.optString("maritalStatus", ""),
                name = obj.optString("name", "प्रोफ़ाइल"),
                dob = obj.optString("dob", ""),
                age = obj.optString("age", ""),
                gotra = obj.optString("gotra", ""),
                mamaGotra = obj.optString("mamaGotra", ""),
                education = obj.optString("education", ""),
                job = obj.optString("job", ""),
                income = obj.optString("income", ""),
                city = obj.optString("city", ""),
                verificationStatus = obj.optString("verificationStatus", "pending"),
                details = detailsMap
            )

            val prev = existingById[docId]
            val docRef = firestore.collection("biodata").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(if (isAdmin) ownerUid else uid, isAdmin)).await()
            } else if (
                prev.profileCode != incoming.profileCode ||
                prev.type != incoming.type ||
                prev.maritalStatus != incoming.maritalStatus ||
                prev.name != incoming.name ||
                prev.dob != incoming.dob ||
                prev.age != incoming.age ||
                prev.gotra != incoming.gotra ||
                prev.mamaGotra != incoming.mamaGotra ||
                prev.education != incoming.education ||
                prev.job != incoming.job ||
                prev.income != incoming.income ||
                prev.city != incoming.city ||
                prev.verificationStatus != incoming.verificationStatus ||
                prev.details != incoming.details
            ) {
                docRef.update(incoming.toUpdateMap(isAdmin)).await()
            }
        }

        existingList.filter { it.id !in seenIds && (isAdmin || it.userId == uid) }.forEach { removed ->
            firestore.collection("biodata").document(removed.id).delete().await()
        }
    }

    private suspend fun syncPendingMemberFeesDiff(
        array: JSONArray?,
        existingList: List<PendingMemberFeeDoc>,
        uid: String,
        isAdmin: Boolean
    ) {
        if (array == null) return
        val existingById = existingList.associateBy { it.id }
        val seenIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val docId = sanitizeDocId(obj.optString("id", "pf_${i + 1}"), "pf")
            val ownerUid = obj.optString("cloudOwnerUid", "").ifBlank { uid }
            if (!isAdmin && ownerUid != uid) continue
            seenIds.add(docId)

            val incoming = PendingMemberFeeDoc(
                id = docId,
                userId = ownerUid,
                memberId = obj.optString("memberId", "").ifBlank { ownerUid },
                memberSn = obj.optString("memberSn", ""),
                memberName = obj.optString("memberName", "सदस्य"),
                memberLoginId = obj.optString("memberLoginId", ""),
                feeType = obj.optString("feeType", "वार्षिक सदस्यता शुल्क"),
                txCategory = obj.optString("txCategory", "membership"),
                amount = obj.optDouble("amount", 500.0).coerceIn(1.0, 10000000.0),
                mode = obj.optString("mode", "UPI"),
                utr = obj.optString("utr", ""),
                submittedAt = obj.optString("submittedAt", ""),
                windowOpenedAt = obj.optString("windowOpenedAt", ""),
                status = obj.optString("status", "pending")
            )

            val prev = existingById[docId]
            val docRef = firestore.collection("pendingMemberFees").document(docId)
            if (prev == null) {
                docRef.set(incoming.toCreateMap(if (isAdmin) ownerUid else uid, isAdmin)).await()
            } else if (
                isAdmin && (
                    prev.feeType != incoming.feeType ||
                    prev.txCategory != incoming.txCategory ||
                    prev.amount != incoming.amount ||
                    prev.mode != incoming.mode ||
                    prev.utr != incoming.utr ||
                    prev.status != incoming.status
                )
            ) {
                docRef.update(incoming.toUpdateMap()).await()
            }
        }

        existingList.filter { it.id !in seenIds && (isAdmin || it.userId == uid) }.forEach { removed ->
            firestore.collection("pendingMemberFees").document(removed.id).delete().await()
        }
    }

    // ==================== SAFE DOCUMENT PARSERS ====================

    private fun parsePortalConfig(doc: DocumentSnapshot): PortalConfigDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val paymentInfo = data["paymentInfo"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val openingBalances = data["openingBalances"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val feeCollectionWindow = data["feeCollectionWindow"] as? Map<String, Any?> ?: emptyMap()

        return PortalConfigDoc(
            id = doc.id,
            configId = data["configId"] as? String ?: "main",
            officeAddress = data["officeAddress"] as? String ?: "",
            nextMemberSeq = (data["nextMemberSeq"] as? Number)?.toInt() ?: 1004,
            nextMatrimonySeq = (data["nextMatrimonySeq"] as? Number)?.toInt() ?: 103,
            matrimonyOpen = data["matrimonyOpen"] as? Boolean ?: true,
            membershipOpen = data["membershipOpen"] as? Boolean ?: true,
            studentOpen = data["studentOpen"] as? Boolean ?: true,
            studentSession = data["studentSession"] as? String ?: "2026-27",
            studentDeadline = data["studentDeadline"] as? String ?: "2026-12-31",
            studentNote = data["studentNote"] as? String ?: "",
            lastOfflineSn = (data["lastOfflineSn"] as? Number)?.toInt() ?: 189,
            allowOldMemberSn = data["allowOldMemberSn"] as? Boolean ?: true,
            paymentInfo = paymentInfo,
            openingBalances = openingBalances,
            feeCollectionWindow = feeCollectionWindow,
            updatedBy = data["updatedBy"] as? String ?: ""
        )
    }

    private fun parseCommitteeMember(doc: DocumentSnapshot): CommitteeMemberDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        return CommitteeMemberDoc(
            id = doc.id,
            visibility = data["visibility"] as? String ?: "community",
            name = data["name"] as? String ?: "",
            post = data["post"] as? String ?: "",
            mobile = data["mobile"] as? String ?: "",
            area = data["area"] as? String ?: "",
            sortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0,
            createdBy = data["createdBy"] as? String ?: ""
        )
    }

    private fun parseCustomTab(doc: DocumentSnapshot): CustomTabDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val rawEntries = data["entries"] as? List<Map<String, Any?>> ?: emptyList()
        return CustomTabDoc(
            id = doc.id,
            visibility = data["visibility"] as? String ?: "community",
            title = data["title"] as? String ?: "",
            subtitle = data["subtitle"] as? String ?: "",
            color = data["color"] as? String ?: "purple",
            description = data["description"] as? String ?: "",
            entries = rawEntries,
            createdBy = data["createdBy"] as? String ?: ""
        )
    }

    private fun parseGalleryPhoto(doc: DocumentSnapshot): GalleryPhotoDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        return GalleryPhotoDoc(
            id = doc.id,
            visibility = data["visibility"] as? String ?: "community",
            imageData = data["imageData"] as? String ?: "",
            caption = data["caption"] as? String ?: "",
            date = data["date"] as? String ?: "",
            uploadedBy = data["uploadedBy"] as? String ?: "",
            createdBy = data["createdBy"] as? String ?: ""
        )
    }

    private fun parseMember(doc: DocumentSnapshot): MemberRecordDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val extra = data["extra"] as? Map<String, Any?> ?: emptyMap()
        return MemberRecordDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            loginId = data["loginId"] as? String ?: "",
            sn = data["sn"] as? String ?: "",
            name = data["name"] as? String ?: "",
            mobile = data["mobile"] as? String ?: "",
            email = data["email"] as? String ?: "",
            address = data["address"] as? String ?: "",
            role = data["role"] as? String ?: "member",
            joined = data["joined"] as? String ?: "",
            extra = extra
        )
    }

    private fun parseTransaction(doc: DocumentSnapshot): TransactionRecordDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        return TransactionRecordDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            receiptNo = data["receiptNo"] as? String ?: "",
            type = data["type"] as? String ?: "income",
            txCategory = data["txCategory"] as? String ?: "other",
            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
            person = data["person"] as? String ?: "",
            purpose = data["purpose"] as? String ?: "",
            mode = data["mode"] as? String ?: "UPI",
            utr = data["utr"] as? String ?: "",
            verified = data["verified"] as? Boolean ?: false,
            date = data["date"] as? String ?: "",
            memberRefId = data["memberRefId"] as? String ?: ""
        )
    }

    private fun parseBiodata(doc: DocumentSnapshot): BiodataRecordDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val details = data["details"] as? Map<String, Any?> ?: emptyMap()
        return BiodataRecordDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            profileCode = data["profileCode"] as? String ?: "",
            type = data["type"] as? String ?: "वर",
            maritalStatus = data["maritalStatus"] as? String ?: "",
            name = data["name"] as? String ?: "",
            dob = data["dob"] as? String ?: "",
            age = data["age"] as? String ?: "",
            gotra = data["gotra"] as? String ?: "",
            mamaGotra = data["mamaGotra"] as? String ?: "",
            education = data["education"] as? String ?: "",
            job = data["job"] as? String ?: "",
            income = data["income"] as? String ?: "",
            city = data["city"] as? String ?: "",
            verificationStatus = data["verificationStatus"] as? String ?: "pending",
            details = details
        )
    }

    private fun parsePendingMemberFee(doc: DocumentSnapshot): PendingMemberFeeDoc {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        return PendingMemberFeeDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            memberId = data["memberId"] as? String ?: "",
            memberSn = data["memberSn"] as? String ?: "",
            memberName = data["memberName"] as? String ?: "",
            memberLoginId = data["memberLoginId"] as? String ?: "",
            feeType = data["feeType"] as? String ?: "वार्षिक सदस्यता शुल्क",
            txCategory = data["txCategory"] as? String ?: "membership",
            amount = (data["amount"] as? Number)?.toDouble() ?: 500.0,
            mode = data["mode"] as? String ?: "UPI",
            utr = data["utr"] as? String ?: "",
            submittedAt = data["submittedAt"] as? String ?: "",
            windowOpenedAt = data["windowOpenedAt"] as? String ?: "",
            status = data["status"] as? String ?: "pending"
        )
    }

    private fun jsonObjectToMap(obj: JSONObject?): Map<String, Any?> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            if (v == null || v == JSONObject.NULL) continue
            map[k] = when (v) {
                is JSONObject -> jsonObjectToMap(v)
                is JSONArray -> jsonArrayToList(v)
                else -> v
            }
        }
        return map
    }

    private fun jsonArrayToList(arr: JSONArray): List<Any?> {
        val list = mutableListOf<Any?>()
        for (i in 0 until arr.length()) {
            val v = arr.opt(i)
            if (v == null || v == JSONObject.NULL) continue
            list.add(
                when (v) {
                    is JSONObject -> jsonObjectToMap(v)
                    is JSONArray -> jsonArrayToList(v)
                    else -> v
                }
            )
        }
        return list
    }
}
