package com.example.firebase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class PublicPortalBundle(
    val config: PortalConfigDoc?,
    val notices: List<NoticeDoc>,
    val committee: List<CommitteeMemberDoc>,
    val customTabs: List<CustomTabDoc>,
    val gallery: List<GalleryPhotoDoc>
)

private data class ScopedRecordsBundle(
    val members: List<MemberRecordDoc>,
    val transactions: List<TransactionRecordDoc>,
    val students: List<StudentRecordDoc>,
    val biodata: List<BiodataRecordDoc>,
    val passwordResetRequests: List<PasswordResetRequestDoc>
)

class PortalViewModel(
    private val repository: PortalRepository,
    private val currentUser: FirebaseUser,
    private val databaseId: String
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean = repository.isBootstrappedAdmin(currentUser)
    private val uid: String = currentUser.uid

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser)
        }
    }

    private val publicFlow = combine(
        repository.observePortalConfig(),
        repository.observeNotices(),
        repository.observeCommittee(),
        repository.observeCustomTabs(),
        repository.observeGallery()
    ) { config, notices, committee, customTabs, gallery ->
        PublicPortalBundle(config, notices, committee, customTabs, gallery)
    }

    private val scopedFlow = combine(
        repository.observeMembers(uid, isBootstrappedAdmin),
        repository.observeTransactions(uid, isBootstrappedAdmin),
        repository.observeStudents(uid, isBootstrappedAdmin),
        repository.observeBiodata(uid, isBootstrappedAdmin),
        repository.observePasswordResetRequests(uid, isBootstrappedAdmin)
    ) { members, transactions, students, biodata, resetRequests ->
        ScopedRecordsBundle(members, transactions, students, biodata, resetRequests)
    }

    private val auditLogsFlow = repository.observeAuditLogs(uid, isBootstrappedAdmin)
    private val pendingMemberFeesFlow = repository.observePendingMemberFees(uid, isBootstrappedAdmin)

    val uiState: StateFlow<UiState<PortalCloudState>> =
        combine(publicFlow, scopedFlow, auditLogsFlow, pendingMemberFeesFlow) { pub, scoped, auditLogs, pendingFees ->
            val hasRemote = pub.config != null ||
                pub.notices.isNotEmpty() ||
                pub.committee.isNotEmpty() ||
                pub.customTabs.isNotEmpty() ||
                pub.gallery.isNotEmpty() ||
                scoped.members.isNotEmpty() ||
                scoped.transactions.isNotEmpty() ||
                scoped.students.isNotEmpty() ||
                scoped.biodata.isNotEmpty() ||
                scoped.passwordResetRequests.isNotEmpty() ||
                auditLogs.isNotEmpty() ||
                pendingFees.isNotEmpty()

            UiState.Success(
                PortalCloudState(
                    config = pub.config,
                    notices = pub.notices,
                    committee = pub.committee,
                    customTabs = pub.customTabs,
                    gallery = pub.gallery,
                    members = scoped.members,
                    transactions = scoped.transactions,
                    students = scoped.students,
                    biodata = scoped.biodata,
                    passwordResetRequests = scoped.passwordResetRequests,
                    auditLogs = auditLogs,
                    pendingMemberFees = pendingFees,
                    googleUid = uid,
                    googleEmail = currentUser.email ?: "",
                    googleDisplayName = currentUser.displayName ?: "समिति सदस्य",
                    isBootstrappedAdmin = isBootstrappedAdmin,
                    databaseId = databaseId,
                    hasRemoteData = hasRemote
                )
            ) as UiState<PortalCloudState>
        }
            .catch { e ->
                val firestoreError = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError != null) {
                    handleFirestoreError(firestoreError, OperationType.LIST, "portal")
                    val isPermission = firestoreError.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    emit(
                        UiState.Error(
                            message = firestoreError.localizedMessage
                                ?: "Firebase क्लाउड सिंक में त्रुटि आई।",
                            isPermissionError = isPermission
                        )
                    )
                } else if (e is CancellationException) {
                    throw e
                } else {
                    emit(
                        UiState.Error(
                            message = e.localizedMessage
                                ?: "Firebase क्लाउड सिंक में त्रुटि आई।",
                            isPermissionError = false
                        )
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun syncFromWebJson(webJson: String) {
        val currentState = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.syncWebPortalState(
                webJson = webJson,
                currentCloud = currentState,
                isAdmin = isBootstrappedAdmin
            )
            result.onSuccess {
                _syncMessage.value = "क्लाउड पर सुरक्षित सिंक हुआ ✓"
            }.onFailure { err ->
                _syncMessage.value = err.localizedMessage ?: "सिंक त्रुटि"
            }
        }
    }

    fun submitPasswordResetRequest(jsonPayload: String) {
        viewModelScope.launch {
            repository.createPasswordResetRequest(jsonPayload)
        }
    }

    fun resolvePasswordResetRequest(requestId: String, resolvedBy: String, resolvedAt: String) {
        viewModelScope.launch {
            repository.resolvePasswordResetRequest(requestId, resolvedBy, resolvedAt)
        }
    }

    fun appendAuditLog(jsonPayload: String) {
        viewModelScope.launch {
            repository.createAuditLog(jsonPayload)
        }
    }

    companion object {
        fun factory(
            databaseId: String,
            currentUser: FirebaseUser
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val repository = PortalRepository(firestore)
                return PortalViewModel(repository, currentUser, databaseId) as T
            }
        }
    }
}
