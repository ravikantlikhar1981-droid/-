package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val isPermissionError: Boolean = false) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PortalConfigDoc(
    @DocumentId val id: String = "main",
    val configId: String = "main",
    val officeAddress: String = "कोस्टा समाज धर्मशाला, बड़ा बाज़ार, झांसी - 284002 (उ.प्र.)",
    val nextMemberSeq: Int = 1004,
    val nextMatrimonySeq: Int = 103,
    val matrimonyOpen: Boolean = true,
    val membershipOpen: Boolean = true,
    val studentOpen: Boolean = true,
    val studentSession: String = "2026-27",
    val studentDeadline: String = "2026-12-31",
    val studentNote: String = "वार्षिक प्रतिभा सम्मान एवं छात्रवृत्ति हेतु समाज के मेधावी छात्र-छात्राएँ वर्ष में एक बार अपना पंजीकरण कराएँ।",
    val lastOfflineSn: Int = 189,
    val allowOldMemberSn: Boolean = true,
    val paymentInfo: Map<String, Any?> = emptyMap(),
    val openingBalances: Map<String, Any?> = emptyMap(),
    val feeCollectionWindow: Map<String, Any?> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("configId", "main")
        put("officeAddress", officeAddress.take(500))
        put("nextMemberSeq", nextMemberSeq.coerceIn(1, 9999999))
        put("nextMatrimonySeq", nextMatrimonySeq.coerceIn(1, 9999999))
        put("matrimonyOpen", matrimonyOpen)
        put("membershipOpen", membershipOpen)
        put("studentOpen", studentOpen)
        put("studentSession", studentSession.take(40))
        put("studentDeadline", studentDeadline.take(40))
        put("studentNote", studentNote.take(1000))
        put("lastOfflineSn", lastOfflineSn.coerceIn(0, 999999))
        put("allowOldMemberSn", allowOldMemberSn)
        put("paymentInfo", sanitizePaymentInfo(paymentInfo))
        put("openingBalances", sanitizeOpeningBalances(openingBalances))
        put("feeCollectionWindow", sanitizeFeeCollectionWindow(feeCollectionWindow))
        put("updatedBy", uid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(uid: String): Map<String, Any> = buildMap {
        put("officeAddress", officeAddress.take(500))
        put("nextMemberSeq", nextMemberSeq.coerceIn(1, 9999999))
        put("nextMatrimonySeq", nextMatrimonySeq.coerceIn(1, 9999999))
        put("matrimonyOpen", matrimonyOpen)
        put("membershipOpen", membershipOpen)
        put("studentOpen", studentOpen)
        put("studentSession", studentSession.take(40))
        put("studentDeadline", studentDeadline.take(40))
        put("studentNote", studentNote.take(1000))
        put("lastOfflineSn", lastOfflineSn.coerceIn(0, 999999))
        put("allowOldMemberSn", allowOldMemberSn)
        put("paymentInfo", sanitizePaymentInfo(paymentInfo))
        put("openingBalances", sanitizeOpeningBalances(openingBalances))
        put("feeCollectionWindow", sanitizeFeeCollectionWindow(feeCollectionWindow))
        put("updatedBy", uid)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class NoticeDoc(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val title: String = "",
    val tag: String = "",
    val date: String = "",
    val venue: String = "",
    val body: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "visibility" to "community",
        "title" to title.trim().ifEmpty { "सूचना" }.take(240),
        "tag" to tag.take(60),
        "date" to date.take(40),
        "venue" to venue.take(300),
        "body" to body.take(4000),
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "visibility" to "community",
        "title" to title.trim().ifEmpty { "सूचना" }.take(240),
        "tag" to tag.take(60),
        "date" to date.take(40),
        "venue" to venue.take(300),
        "body" to body.take(4000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CommitteeMemberDoc(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val name: String = "",
    val post: String = "",
    val mobile: String = "",
    val area: String = "",
    val sortOrder: Int = 0,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "visibility" to "community",
        "name" to name.trim().ifEmpty { "पदाधिकारी" }.take(160),
        "post" to post.trim().ifEmpty { "सदस्य" }.take(120),
        "mobile" to mobile.take(30),
        "area" to area.take(240),
        "sortOrder" to sortOrder.coerceIn(0, 1000),
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "visibility" to "community",
        "name" to name.trim().ifEmpty { "पदाधिकारी" }.take(160),
        "post" to post.trim().ifEmpty { "सदस्य" }.take(120),
        "mobile" to mobile.take(30),
        "area" to area.take(240),
        "sortOrder" to sortOrder.coerceIn(0, 1000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CustomTabDoc(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val title: String = "",
    val subtitle: String = "",
    val color: String = "purple",
    val description: String = "",
    val entries: List<Map<String, Any?>> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "visibility" to "community",
        "title" to title.trim().ifEmpty { "सूचना टैब" }.take(160),
        "subtitle" to subtitle.take(240),
        "color" to color.take(40),
        "description" to description.take(2000),
        "entries" to entries.take(50).map { entry ->
            mapOf(
                "id" to (entry["id"]?.toString() ?: "").take(60),
                "title" to (entry["title"]?.toString() ?: "").take(400),
                "date" to (entry["date"]?.toString() ?: "").take(40)
            )
        },
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "visibility" to "community",
        "title" to title.trim().ifEmpty { "सूचना टैब" }.take(160),
        "subtitle" to subtitle.take(240),
        "color" to color.take(40),
        "description" to description.take(2000),
        "entries" to entries.take(50).map { entry ->
            mapOf(
                "id" to (entry["id"]?.toString() ?: "").take(60),
                "title" to (entry["title"]?.toString() ?: "").take(400),
                "date" to (entry["date"]?.toString() ?: "").take(40)
            )
        },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MemberRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loginId: String = "",
    val sn: String = "",
    val name: String = "",
    val mobile: String = "",
    val email: String = "",
    val address: String = "",
    val role: String = "member",
    val joined: String = "",
    val extra: Map<String, Any?> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, allowElevatedRole: Boolean): Map<String, Any> {
        val safeRole = if (allowElevatedRole && role in VALID_MEMBER_ROLES) role else "member"
        return mapOf(
            "userId" to ownerUid,
            "loginId" to loginId.trim().ifEmpty { "NYKSS-USER" }.take(60),
            "sn" to sn.take(40),
            "name" to name.trim().ifEmpty { "सदस्य" }.take(160),
            "mobile" to mobile.take(30),
            "email" to email.take(160),
            "address" to address.take(400),
            "role" to safeRole,
            "joined" to joined.take(40),
            "extra" to sanitizeBoundedMap(extra, 20),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(isAdmin: Boolean): Map<String, Any> = if (isAdmin) {
        mapOf(
            "loginId" to loginId.trim().ifEmpty { "NYKSS-USER" }.take(60),
            "sn" to sn.take(40),
            "name" to name.trim().ifEmpty { "सदस्य" }.take(160),
            "mobile" to mobile.take(30),
            "email" to email.take(160),
            "address" to address.take(400),
            "role" to (if (role in VALID_MEMBER_ROLES) role else "member"),
            "joined" to joined.take(40),
            "extra" to sanitizeBoundedMap(extra, 20),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    } else {
        mapOf(
            "name" to name.trim().ifEmpty { "सदस्य" }.take(160),
            "mobile" to mobile.take(30),
            "email" to email.take(160),
            "address" to address.take(400),
            "extra" to sanitizeBoundedMap(extra, 20),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TransactionRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val receiptNo: String = "",
    val type: String = "income",
    val txCategory: String = "other",
    val amount: Double = 0.0,
    val person: String = "",
    val purpose: String = "",
    val mode: String = "UPI",
    val utr: String = "",
    val verified: Boolean = false,
    val date: String = "",
    val memberRefId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, isAdmin: Boolean): Map<String, Any> {
        val safeType = if (isAdmin && type in VALID_TX_TYPES) type else "income"
        val safeCategory = if (txCategory in VALID_TX_CATEGORIES) txCategory else "other"
        return mapOf(
            "userId" to ownerUid,
            "receiptNo" to receiptNo.trim().ifEmpty { "NYKSS-REC" }.take(60),
            "type" to safeType,
            "txCategory" to safeCategory,
            "amount" to amount.coerceIn(0.0, 100000000.0),
            "person" to person.trim().ifEmpty { "सदस्य" }.take(160),
            "purpose" to purpose.trim().ifEmpty { "सहयोग राशि" }.take(400),
            "mode" to mode.trim().ifEmpty { "UPI" }.take(60),
            "utr" to utr.take(120),
            "verified" to (if (isAdmin) verified else false),
            "date" to date.take(40),
            "memberRefId" to memberRefId.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toAdminUpdateMap(): Map<String, Any> = mapOf(
        "receiptNo" to receiptNo.trim().ifEmpty { "NYKSS-REC" }.take(60),
        "type" to (if (type in VALID_TX_TYPES) type else "income"),
        "txCategory" to (if (txCategory in VALID_TX_CATEGORIES) txCategory else "other"),
        "amount" to amount.coerceIn(0.0, 100000000.0),
        "person" to person.trim().ifEmpty { "सदस्य" }.take(160),
        "purpose" to purpose.trim().ifEmpty { "सहयोग राशि" }.take(400),
        "mode" to mode.trim().ifEmpty { "UPI" }.take(60),
        "utr" to utr.take(120),
        "verified" to verified,
        "date" to date.take(40),
        "memberRefId" to memberRefId.take(80),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StudentRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val regNo: String = "",
    val session: String = "2026-27",
    val name: String = "",
    val father: String = "",
    val mother: String = "",
    val dob: String = "",
    val gender: String = "",
    val studentClass: String = "",
    val percent: String = "",
    val school: String = "",
    val mobile: String = "",
    val address: String = "",
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "regNo" to regNo.trim().ifEmpty { "STU-2026" }.take(60),
        "session" to session.trim().ifEmpty { "2026-27" }.take(40),
        "name" to name.trim().ifEmpty { "विद्यार्थी" }.take(160),
        "father" to father.take(160),
        "mother" to mother.take(160),
        "dob" to dob.take(40),
        "gender" to gender.take(40),
        "studentClass" to studentClass.take(120),
        "percent" to percent.take(40),
        "school" to school.take(240),
        "mobile" to mobile.take(30),
        "address" to address.take(400),
        "date" to date.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "regNo" to regNo.trim().ifEmpty { "STU-2026" }.take(60),
        "session" to session.trim().ifEmpty { "2026-27" }.take(40),
        "name" to name.trim().ifEmpty { "विद्यार्थी" }.take(160),
        "father" to father.take(160),
        "mother" to mother.take(160),
        "dob" to dob.take(40),
        "gender" to gender.take(40),
        "studentClass" to studentClass.take(120),
        "percent" to percent.take(40),
        "school" to school.take(240),
        "mobile" to mobile.take(30),
        "address" to address.take(400),
        "date" to date.take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BiodataRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileCode: String = "",
    val type: String = "वर",
    val maritalStatus: String = "",
    val name: String = "",
    val dob: String = "",
    val age: String = "",
    val gotra: String = "",
    val mamaGotra: String = "",
    val education: String = "",
    val job: String = "",
    val income: String = "",
    val city: String = "",
    val verificationStatus: String = "pending",
    val details: Map<String, Any?> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, isAdmin: Boolean): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "profileCode" to profileCode.trim().ifEmpty { "MAT-100" }.take(40),
        "type" to (if (type in VALID_BIODATA_TYPES) type else "वर"),
        "maritalStatus" to maritalStatus.take(60),
        "name" to name.trim().ifEmpty { "प्रोफ़ाइल" }.take(160),
        "dob" to dob.take(40),
        "age" to age.take(40),
        "gotra" to gotra.take(80),
        "mamaGotra" to mamaGotra.take(80),
        "education" to education.take(200),
        "job" to job.take(200),
        "income" to income.take(100),
        "city" to city.take(200),
        "verificationStatus" to (if (isAdmin && verificationStatus in VALID_VERIFICATION_STATUSES) verificationStatus else "pending"),
        "details" to sanitizeBoundedMap(details, 25),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(isAdmin: Boolean): Map<String, Any> = if (isAdmin) {
        mapOf(
            "profileCode" to profileCode.trim().ifEmpty { "MAT-100" }.take(40),
            "type" to (if (type in VALID_BIODATA_TYPES) type else "वर"),
            "maritalStatus" to maritalStatus.take(60),
            "name" to name.trim().ifEmpty { "प्रोफ़ाइल" }.take(160),
            "dob" to dob.take(40),
            "age" to age.take(40),
            "gotra" to gotra.take(80),
            "mamaGotra" to mamaGotra.take(80),
            "education" to education.take(200),
            "job" to job.take(200),
            "income" to income.take(100),
            "city" to city.take(200),
            "verificationStatus" to (if (verificationStatus in VALID_VERIFICATION_STATUSES) verificationStatus else "pending"),
            "details" to sanitizeBoundedMap(details, 25),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    } else {
        mapOf(
            "type" to (if (type in VALID_BIODATA_TYPES) type else "वर"),
            "maritalStatus" to maritalStatus.take(60),
            "name" to name.trim().ifEmpty { "प्रोफ़ाइल" }.take(160),
            "dob" to dob.take(40),
            "age" to age.take(40),
            "gotra" to gotra.take(80),
            "mamaGotra" to mamaGotra.take(80),
            "education" to education.take(200),
            "job" to job.take(200),
            "income" to income.take(100),
            "city" to city.take(200),
            "details" to sanitizeBoundedMap(details, 25),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PasswordResetRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetMemberId: String = "",
    val identifier: String = "",
    val name: String = "",
    val loginId: String = "",
    val role: String = "member",
    val mobile: String = "",
    val email: String = "",
    val requestedAt: String = "",
    val status: String = "pending",
    val resolvedBy: String = "",
    val resolvedAt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "targetMemberId" to targetMemberId.take(80),
        "identifier" to identifier.trim().ifEmpty { "request" }.take(160),
        "name" to name.trim().ifEmpty { "सदस्य अनुरोध" }.take(160),
        "loginId" to loginId.take(60),
        "role" to (if (role in VALID_MEMBER_ROLES) role else "member"),
        "mobile" to mobile.take(30),
        "email" to email.take(160),
        "requestedAt" to requestedAt.trim().ifEmpty { "2026-01-01T00:00:00Z" }.take(50),
        "status" to "pending",
        "resolvedBy" to "",
        "resolvedAt" to "",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        fun toResolveUpdateMap(resolvedBy: String, resolvedAt: String): Map<String, Any> = mapOf(
            "status" to "resolved",
            "resolvedBy" to resolvedBy.take(160),
            "resolvedAt" to resolvedAt.take(50),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val actorRole: String = "admin",
    val actorRoleLabel: String = "",
    val actionType: String = "",
    val summary: String = "",
    val timestampIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "actorName" to actorName.trim().ifEmpty { "समिति पदाधिकारी" }.take(160),
        "actorRole" to (if (actorRole in VALID_MEMBER_ROLES) actorRole else "admin"),
        "actorRoleLabel" to actorRoleLabel.trim().ifEmpty { "एडमिन" }.take(80),
        "actionType" to actionType.trim().ifEmpty { "activity" }.take(80),
        "summary" to summary.trim().ifEmpty { "गतिविधि दर्ज हुई" }.take(500),
        "timestampIso" to timestampIso.trim().ifEmpty { "2026-01-01T00:00:00Z" }.take(50),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class GalleryPhotoDoc(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val imageData: String = "",
    val caption: String = "",
    val date: String = "",
    val uploadedBy: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "visibility" to "community",
        "imageData" to imageData.take(250000),
        "caption" to caption.take(400),
        "date" to date.take(40),
        "uploadedBy" to uploadedBy.take(160),
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "visibility" to "community",
        "imageData" to imageData.take(250000),
        "caption" to caption.take(400),
        "date" to date.take(40),
        "uploadedBy" to uploadedBy.take(160),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PendingMemberFeeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val memberSn: String = "",
    val memberName: String = "",
    val memberLoginId: String = "",
    val feeType: String = "वार्षिक सदस्यता शुल्क",
    val txCategory: String = "membership",
    val amount: Double = 500.0,
    val mode: String = "UPI",
    val utr: String = "",
    val submittedAt: String = "",
    val windowOpenedAt: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, allowVerified: Boolean): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "memberId" to memberId.trim().ifEmpty { ownerUid }.take(80),
        "memberSn" to memberSn.take(40),
        "memberName" to memberName.trim().ifEmpty { "सदस्य" }.take(160),
        "memberLoginId" to memberLoginId.take(60),
        "feeType" to feeType.trim().ifEmpty { "वार्षिक सदस्यता शुल्क" }.take(120),
        "txCategory" to (if (txCategory in VALID_FEE_CATEGORIES) txCategory else "membership"),
        "amount" to amount.coerceIn(1.0, 10000000.0),
        "mode" to mode.trim().ifEmpty { "UPI" }.take(60),
        "utr" to utr.take(120),
        "submittedAt" to submittedAt.trim().ifEmpty { "2026-01-01T00:00:00Z" }.take(60),
        "windowOpenedAt" to windowOpenedAt.take(60),
        "status" to (if (allowVerified && status == "verified") "verified" else "pending"),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "feeType" to feeType.trim().ifEmpty { "वार्षिक सदस्यता शुल्क" }.take(120),
        "txCategory" to (if (txCategory in VALID_FEE_CATEGORIES) txCategory else "membership"),
        "amount" to amount.coerceIn(1.0, 10000000.0),
        "mode" to mode.trim().ifEmpty { "UPI" }.take(60),
        "utr" to utr.take(120),
        "status" to (if (status == "verified") "verified" else "pending"),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class PortalCloudState(
    val config: PortalConfigDoc? = null,
    val notices: List<NoticeDoc> = emptyList(),
    val committee: List<CommitteeMemberDoc> = emptyList(),
    val customTabs: List<CustomTabDoc> = emptyList(),
    val gallery: List<GalleryPhotoDoc> = emptyList(),
    val members: List<MemberRecordDoc> = emptyList(),
    val transactions: List<TransactionRecordDoc> = emptyList(),
    val students: List<StudentRecordDoc> = emptyList(),
    val biodata: List<BiodataRecordDoc> = emptyList(),
    val passwordResetRequests: List<PasswordResetRequestDoc> = emptyList(),
    val auditLogs: List<AuditLogDoc> = emptyList(),
    val pendingMemberFees: List<PendingMemberFeeDoc> = emptyList(),
    val googleUid: String = "",
    val googleEmail: String = "",
    val googleDisplayName: String = "",
    val isBootstrappedAdmin: Boolean = false,
    val databaseId: String = "",
    val hasRemoteData: Boolean = false
) {
    fun toWebBridgeJson(): String {
        val root = JSONObject()
        root.put("googleUid", googleUid)
        root.put("googleEmail", googleEmail)
        root.put("googleDisplayName", googleDisplayName)
        root.put("isCloudAdmin", isBootstrappedAdmin)
        root.put("databaseId", databaseId)
        root.put("hasRemoteData", hasRemoteData)

        config?.let { cfg ->
            val cfgObj = JSONObject().apply {
                put("officeAddress", cfg.officeAddress)
                put("nextMemberSeq", cfg.nextMemberSeq)
                put("nextMatrimonySeq", cfg.nextMatrimonySeq)
                put("matrimonyWindow", JSONObject().put("isOpen", cfg.matrimonyOpen))
                put("membershipWindow", JSONObject().put("isOpen", cfg.membershipOpen))
                put("studentWindow", JSONObject().apply {
                    put("isOpen", cfg.studentOpen)
                    put("session", cfg.studentSession)
                    put("deadline", cfg.studentDeadline)
                    put("note", cfg.studentNote)
                })
                put("snConfig", JSONObject().apply {
                    put("lastOfflineSn", cfg.lastOfflineSn)
                    put("allowOldMemberSn", cfg.allowOldMemberSn)
                })
                put("paymentInfo", mapToJsonObject(cfg.paymentInfo))
                put("openingBalances", mapToJsonObject(cfg.openingBalances))
                put("feeCollectionWindow", mapToJsonObject(sanitizeFeeCollectionWindow(cfg.feeCollectionWindow)))
            }
            root.put("config", cfgObj)
        }

        root.put("notices", JSONArray().apply {
            notices.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("tag", n.tag)
                    put("date", n.date)
                    put("venue", n.venue)
                    put("body", n.body)
                })
            }
        })

        root.put("committee", JSONArray().apply {
            committee.sortedBy { it.sortOrder }.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("post", c.post)
                    put("mobile", c.mobile)
                    put("area", c.area)
                })
            }
        })

        root.put("customTabs", JSONArray().apply {
            customTabs.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("subtitle", t.subtitle)
                    put("color", t.color)
                    put("description", t.description)
                    put("entries", JSONArray().apply {
                        t.entries.forEach { e ->
                            put(mapToJsonObject(e))
                        }
                    })
                })
            }
        })

        root.put("users", JSONArray().apply {
            members.forEach { m ->
                val obj = JSONObject().apply {
                    put("id", m.id)
                    put("userId", m.userId)
                    put("loginId", m.loginId)
                    put("sn", m.sn)
                    put("name", m.name)
                    put("mobile", m.mobile)
                    put("email", m.email)
                    put("address", m.address)
                    put("role", m.role)
                    put("joined", m.joined)
                }
                m.extra.forEach { (k, v) ->
                    if (v != null && !obj.has(k)) {
                        obj.put(k, v)
                    }
                }
                put(obj)
            }
        })

        root.put("transactions", JSONArray().apply {
            transactions.forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("userId", tx.memberRefId.ifEmpty { tx.userId })
                    put("cloudOwnerUid", tx.userId)
                    put("receiptNo", tx.receiptNo)
                    put("type", tx.type)
                    put("txCategory", tx.txCategory)
                    put("amount", tx.amount)
                    put("person", tx.person)
                    put("purpose", tx.purpose)
                    put("mode", tx.mode)
                    put("utr", tx.utr)
                    put("verified", tx.verified)
                    put("date", tx.date)
                })
            }
        })

        root.put("students", JSONArray().apply {
            students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("cloudOwnerUid", s.userId)
                    put("regNo", s.regNo)
                    put("session", s.session)
                    put("name", s.name)
                    put("father", s.father)
                    put("mother", s.mother)
                    put("dob", s.dob)
                    put("gender", s.gender)
                    put("studentClass", s.studentClass)
                    put("percent", s.percent)
                    put("school", s.school)
                    put("mobile", s.mobile)
                    put("address", s.address)
                    put("date", s.date)
                })
            }
        })

        root.put("biodata", JSONArray().apply {
            biodata.forEach { b ->
                val obj = JSONObject().apply {
                    put("id", b.id)
                    put("cloudOwnerUid", b.userId)
                    put("profileCode", b.profileCode)
                    put("type", b.type)
                    put("maritalStatus", b.maritalStatus)
                    put("name", b.name)
                    put("dob", b.dob)
                    put("age", b.age)
                    put("gotra", b.gotra)
                    put("mamaGotra", b.mamaGotra)
                    put("education", b.education)
                    put("job", b.job)
                    put("income", b.income)
                    put("city", b.city)
                    put("verificationStatus", b.verificationStatus)
                }
                b.details.forEach { (k, v) ->
                    if (v != null && !obj.has(k)) {
                        obj.put(k, v)
                    }
                }
                put(obj)
            }
        })

        root.put("passwordResetRequests", JSONArray().apply {
            passwordResetRequests.sortedByDescending { it.requestedAt }.forEach { req ->
                put(JSONObject().apply {
                    put("id", req.id)
                    put("userId", req.userId)
                    put("targetMemberId", req.targetMemberId)
                    put("identifier", req.identifier)
                    put("name", req.name)
                    put("loginId", req.loginId)
                    put("role", req.role)
                    put("mobile", req.mobile)
                    put("email", req.email)
                    put("requestedAt", req.requestedAt)
                    put("status", req.status)
                    put("resolvedBy", req.resolvedBy)
                    put("resolvedAt", req.resolvedAt)
                })
            }
        })

        root.put("auditLogs", JSONArray().apply {
            auditLogs.sortedByDescending { it.timestampIso }.forEach { log ->
                put(JSONObject().apply {
                    put("id", log.id)
                    put("userId", log.userId)
                    put("actorName", log.actorName)
                    put("actorRole", log.actorRole)
                    put("actorRoleLabel", log.actorRoleLabel)
                    put("actionType", log.actionType)
                    put("summary", log.summary)
                    put("timestampIso", log.timestampIso)
                })
            }
        })

        root.put("gallery", JSONArray().apply {
            gallery.sortedWith(compareByDescending<GalleryPhotoDoc> { it.date }.thenByDescending { it.id }).forEach { photo ->
                put(JSONObject().apply {
                    put("id", photo.id)
                    put("imageData", photo.imageData)
                    put("caption", photo.caption)
                    put("date", photo.date)
                    put("uploadedBy", photo.uploadedBy)
                })
            }
        })

        root.put("pendingMemberFees", JSONArray().apply {
            pendingMemberFees.sortedByDescending { it.submittedAt }.forEach { fee ->
                put(JSONObject().apply {
                    put("id", fee.id)
                    put("cloudOwnerUid", fee.userId)
                    put("memberId", fee.memberId)
                    put("memberSn", fee.memberSn)
                    put("memberName", fee.memberName)
                    put("memberLoginId", fee.memberLoginId)
                    put("feeType", fee.feeType)
                    put("txCategory", fee.txCategory)
                    put("amount", fee.amount)
                    put("mode", fee.mode)
                    put("utr", fee.utr)
                    put("submittedAt", fee.submittedAt)
                    put("windowOpenedAt", fee.windowOpenedAt)
                    put("status", fee.status)
                })
            }
        })

        return root.toString()
    }
}

private val VALID_MEMBER_ROLES = setOf("member", "support", "subadmin", "admin", "president", "master")
private val VALID_TX_TYPES = setOf("income", "expense")
private val VALID_TX_CATEGORIES = setOf("membership", "other", "expense")
private val VALID_FEE_CATEGORIES = setOf("membership", "other")
private val VALID_BIODATA_TYPES = setOf("वर", "वधू")
private val VALID_VERIFICATION_STATUSES = setOf("pending", "verified")
private val VALID_PAYMENT_KEYS = setOf("accountHolder", "upiId", "bankName", "accountNo", "ifsc", "branch", "qrImage")

fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(100)
    return if (cleaned.isNotEmpty()) cleaned else "${fallbackPrefix}_${System.currentTimeMillis()}"
}

fun sanitizePaymentInfo(raw: Map<String, Any?>): Map<String, Any> {
    val result = mutableMapOf<String, Any>()
    raw.forEach { (k, v) ->
        if (k in VALID_PAYMENT_KEYS && v != null) {
            val str = v.toString()
            result[k] = if (k == "qrImage") str.take(180000) else str.take(200)
        }
    }
    return result
}

fun sanitizeOpeningBalances(raw: Map<String, Any?>): Map<String, Any> {
    val result = mutableMapOf<String, Any>()
    raw.entries.take(30).forEach { (yearKey, value) ->
        if (value is Map<*, *>) {
            val dateVal = value["date"]?.toString()?.take(40) ?: ""
            val amountVal = (value["amount"] as? Number)?.toDouble() ?: 0.0
            result[yearKey.take(20)] = mapOf(
                "date" to dateVal,
                "amount" to amountVal
            )
        }
    }
    return result
}

fun sanitizeFeeCollectionWindow(raw: Map<String, Any?>): Map<String, Any> {
    val isOpen = raw["isOpen"] as? Boolean ?: false
    val amount = ((raw["amount"] as? Number)?.toDouble() ?: 500.0).coerceIn(0.0, 10000000.0)
    val message = (raw["message"]?.toString() ?: "").take(1000)
    val openedAt = (raw["openedAt"]?.toString() ?: "").take(60)
    val sentAt = (raw["sentAt"]?.toString() ?: "").take(60)
    val rawIds = raw["verifiedMemberIds"] as? List<*> ?: emptyList<Any>()
    val verifiedMemberIds = rawIds.mapNotNull { it?.toString()?.trim()?.take(80)?.ifEmpty { null } }
        .distinct()
        .take(500)
    return mapOf(
        "isOpen" to isOpen,
        "amount" to amount,
        "message" to message,
        "openedAt" to openedAt,
        "sentAt" to sentAt,
        "verifiedMemberIds" to verifiedMemberIds
    )
}

fun sanitizeBoundedMap(raw: Map<String, Any?>, maxEntries: Int): Map<String, Any> {
    val result = mutableMapOf<String, Any>()
    raw.entries.take(maxEntries).forEach { (k, v) ->
        if (v != null) {
            val safeVal: Any = when (v) {
                is Boolean -> v
                is Number -> v
                is String -> v.take(100000)
                else -> v.toString().take(500)
            }
            result[k.take(60)] = safeVal
        }
    }
    return result
}

private fun mapToJsonObject(map: Map<String, Any?>): JSONObject {
    val obj = JSONObject()
    map.forEach { (k, v) ->
        when (v) {
            null -> Unit
            is Map<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                obj.put(k, mapToJsonObject(v as Map<String, Any?>))
            }
            is List<*> -> {
                val arr = JSONArray()
                v.forEach { item ->
                    if (item is Map<*, *>) {
                        @Suppress("UNCHECKED_CAST")
                        arr.put(mapToJsonObject(item as Map<String, Any?>))
                    } else if (item != null) {
                        arr.put(item)
                    }
                }
                obj.put(k, arr)
            }
            else -> obj.put(k, v)
        }
    }
    return obj
}
