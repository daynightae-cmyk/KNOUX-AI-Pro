package com.knoux.ai.ui.v2

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.knoux.ai.database.KnouxRepository
import com.knoux.ai.database.OperationItemOutcomeEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Journal item id for a run that was interrupted before it could settle normally. */
private const val INTERRUPTED_ITEM_ID = "operation_interrupted"

/**
 * Shared ViewModel for the M03 residue screens.
 *
 * Read-only scanning and destructive cleanup run on separate jobs so a rescan can
 * never cancel a cleanup. The decisions that matter for safety live in
 * [ResidueSafety.kt] as pure functions; this class only supplies live state, the
 * DeviceReality seams and the Room journal.
 */
class ResidueSharedViewModel(
    application: Application,
    repository: KnouxRepository,
) : BaseServiceViewModel(application, repository) {

    private var _state by mutableStateOf(ResidueSharedState())
    val state: ResidueSharedState get() = _state

    /** Separate job for read-only scans - replaced by a newer scan request. */
    private var scanJob: Job? = null

    /** Separate job for destructive cleanup - never cancelled by a scan request. */
    private var cleanupJob: Job? = null

    /** Generation ownership of the scan slot: stale jobs cannot publish. */
    private var scanOwnership = ResidueScanOwnership()

    // ---------------------------------------------------------------- scan

    /** Triggers a fresh device scan for residue. */
    fun scanResidue() {
        // A newer request always takes the slot, so the previous job's result can no
        // longer publish and its cancellation can no longer leave us "scanning".
        val ownership = scanOwnership.begin()
        scanOwnership = ownership
        scanJob?.cancel()

        _state = _state.copy(
            isScanning = true,
            scanError = null,
            progress = 0.04f,
            stageLabel = "بدء فحص البقايا",
        )

        val includeMedia = _state.includeMediaStore

        scanJob = scope.launch {
            try {
                val ctx = appContext
                val generation = ownership.generation

                _state = _state.copy(progress = 0.14f, stageLabel = "قراءة التخزين والوسائط")
                val facts = withContext(Dispatchers.IO) {
                    readDeviceFacts(ctx, includeMedia = includeMedia)
                }

                // Only an unfiltered snapshot may feed the shared cache. When media was
                // excluded the media fields are genuinely absent, so publishing that
                // object would make every other service believe the phone has no media.
                if (includeMedia) {
                    DeviceFactsCache.publish(facts)
                }

                _state = _state.copy(progress = 0.58f, stageLabel = "تحليل مصادر البقايا")

                val mediaBytes = facts.media.imagesBytes + facts.media.videosBytes
                val cacheBytes = facts.ownCacheBytes
                val otherBytes = (facts.storage.usedBytes - mediaBytes - cacheBytes).coerceAtLeast(0L)
                val capability = residueCapabilityStatus(
                    includeMedia = includeMedia,
                    permissionGranted = facts.media.permissionGranted,
                    readSucceeded = facts.media.readSucceeded,
                )

                val sessionId = withContext(Dispatchers.IO) {
                    _state = _state.copy(progress = 0.66f, stageLabel = "حفظ جلسة الفحص")
                    val id = repository.createScanSession(
                        serviceId = "residue",
                        serviceName = "فحص بقايا التطبيقات",
                        deviceModel = Build.MODEL,
                        apiLevel = Build.VERSION.SDK_INT,
                    )

                    repository.recordStorageSnapshot(
                        id = java.util.UUID.randomUUID().toString(),
                        totalBytes = facts.storage.totalBytes,
                        usedBytes = facts.storage.usedBytes,
                        freeBytes = facts.storage.freeBytes,
                        mediaBytes = mediaBytes,
                        cacheBytes = cacheBytes,
                        otherBytes = otherBytes,
                        scope = "residue",
                    )

                    val mediaItems = facts.media.largestFiles.map { file ->
                        com.knoux.ai.database.ObservedItemEntity(
                            scanSessionId = id,
                            providerId = file.uriString,
                            uri = file.uriString,
                            name = file.name,
                            sizeBytes = file.sizeBytes,
                            bucket = file.bucket,
                            isVideo = file.isVideo,
                            lastSeen = System.currentTimeMillis(),
                        )
                    }
                    val appItems = facts.installedApps.take(80).map { app ->
                        com.knoux.ai.database.ObservedItemEntity(
                            scanSessionId = id,
                            providerId = app.packageName,
                            name = app.label,
                            scope = "app",
                            lastSeen = System.currentTimeMillis(),
                        )
                    }

                    repository.completeScanSession(
                        sessionId = id,
                        status = if (facts.isLive) "COMPLETED" else "PARTIAL",
                        permissionGranted = facts.media.permissionGranted,
                        itemsFound = facts.media.images + facts.media.videos + facts.installedCount,
                        bytesFound = mediaBytes,
                        bytesReclaimable = cacheBytes,
                        items = mediaItems + appItems,
                    )

                    // A denied or failed media read is recorded as exactly that; it is
                    // never reported as a completed capability.
                    repository.recordFeatureCapability(
                        featureId = "residue",
                        serviceId = "residue",
                        capabilityStatus = capability,
                        apiSource = "MediaStore+PackageManager",
                        permissionRequired =
                            if (Build.VERSION.SDK_INT >= 33) "READ_MEDIA_IMAGES" else "READ_EXTERNAL_STORAGE",
                        reason = when (capability) {
                            "PERMISSION_REQUIRED" -> "صلاحية الوسائط غير ممنوحة"
                            "FAILED" -> "فشل استعلام MediaStore"
                            else -> null
                        },
                    )

                    id
                }

                val sessions = withContext(Dispatchers.IO) {
                    _state = _state.copy(progress = 0.92f, stageLabel = "تحديث سجل الخدمة")
                    repository.countSessions("residue")
                }
                val items = withContext(Dispatchers.IO) { repository.countItems(sessionId) }
                val operations = withContext(Dispatchers.IO) { repository.countOperations("residue") }

                if (!scanOwnership.owns(generation)) return@launch

                _state = reconciled(
                    _state.copy(
                        facts = facts,
                        isScanning = false,
                        scanError = null,
                        lastScanId = sessionId,
                        sessionsLogged = sessions,
                        itemsLogged = items,
                        operationsLogged = operations,
                        capabilityStatus = capability,
                        progress = 1f,
                        stageLabel = "اكتملت القراءة",
                    )
                )
                scanOwnership = scanOwnership.complete(generation)
            } catch (e: CancellationException) {
                // Release the scan slot only if this cancelled job still owns it; a
                // newer scan must stay "scanning" and clear its own flag.
                scanOwnership = scanOwnership.fail(ownership.generation)
                _state = _state.copy(isScanning = scanOwnership.isScanning)
                throw e
            } catch (e: Exception) {
                scanOwnership = scanOwnership.complete(ownership.generation)
                _state = _state.copy(
                    isScanning = scanOwnership.isScanning,
                    scanError = e.message ?: "تعذّر قراءة بيانات الجهاز",
                )
            }
        }
    }

    /** Updates the MediaStore inclusion preference and triggers rescan if data exists. */
    fun setIncludeMediaStore(include: Boolean) {
        if (_state.includeMediaStore == include) return
        _state = _state.copy(includeMediaStore = include)
        if (_state.facts.computedAt > 0L) scanResidue()
    }

    /** Updates the SAF source selection. */
    fun setSafSourceUri(uri: String?) {
        _state = _state.copy(safSourceUri = uri)
    }

    // ---------------------------------------------------------- selection

    /** Adds a protected item that must never be deleted semantics. */
    fun addProtectedItem(itemId: String) {
        _state = reconciled(
            _state.copy(
                protectedItems = _state.protectedItems + itemId,
                selectedItems = _state.selectedItems - itemId,
            )
        )
    }

    /** Removes a protected item. */
    fun removeProtectedItem(itemId: String) {
        _state = reconciled(_state.copy(protectedItems = _state.protectedItems - itemId))
    }

    /**
     * Toggles selection of an executable candidate.
     *
     * Only app-owned cache is selectable here. Media rows have no execution adapter
     * in this surface, so they are refused instead of being offered and then
     * silently skipped during execution. [selectedBytes] is always recomputed from
     * authoritative item metadata - never incremented from a UI counter.
     */
    fun toggleCandidateSelection(itemId: String) {
        val decision = selectionDecision(
            itemId = itemId,
            protected = _state.protectedItems,
            selected = _state.selectedItems,
            executableBytes = _state.facts.ownCacheBytes,
            operationStatus = _state.operationStatus,
        )
        if (decision !is ResidueSelectionDecision.Allowed) return

        val next = if (decision.wasSelected) {
            _state.selectedItems - itemId
        } else {
            _state.selectedItems + itemId
        }
        _state = reconciled(_state.copy(selectedItems = next))
    }

    /** Clears all selections. */
    fun clearSelection() {
        if (_state.operationStatus == OperationStatus.AWAITING_CONSENT ||
            _state.operationStatus == OperationStatus.EXECUTING
        ) {
            return
        }
        _state = reconciled(_state.copy(selectedItems = emptySet()))
    }

    // ---------------------------------------------------------- preparation

    /**
     * Prepares a cleanup operation with immutable operation identity.
     *
     * [action] is required: there is no "if nothing is selected, wipe everything"
     * default. An empty selection yields a failure, and the whole-cache action is
     * only reachable when the caller names it from its own explicit control.
     *
     * Legal transitions: IDLE/final -> PREPARING -> AWAITING_CONSENT
     * Failure always returns to IDLE, so preparation can never get stuck.
     */
    suspend fun prepareCleanup(action: ResidueAction): CleanupPreparationResult {
        val currentStatus = _state.operationStatus
        if (!preparationAllowed(currentStatus)) {
            return CleanupPreparationResult(
                success = false,
                errorMessage = "عملية أخرى قيد التنفيذ",
            )
        }

        val facts = _state.facts
        if (facts.computedAt == 0L) {
            return CleanupPreparationResult(success = false, errorMessage = "لا توجد بيانات فحص")
        }

        val candidates = residueCandidatesOf(facts)
        val plan = when (action) {
            ResidueAction.CLEANUP_SELECTED -> planSelectedCleanup(
                candidates = candidates,
                selected = _state.selectedItems,
                protected = _state.protectedItems,
                keepers = duplicateKeeperSetOf(facts),
            )

            ResidueAction.CLEAR_OWN_CACHE -> planWholeCacheCleanup(
                cacheBytes = facts.ownCacheBytes,
                cacheFiles = facts.ownCacheFiles,
                protected = _state.protectedItems,
            )
        }

        if (!plan.hasExecutableTargets) {
            return CleanupPreparationResult(
                success = false,
                errorMessage = rejectionMessage(action, plan),
            )
        }

        _state = _state.copy(operationStatus = OperationStatus.PREPARING)

        // Any failure below returns the UI to IDLE rather than leaving PREPARING.
        return try {
            val preOp = withContext(Dispatchers.IO) { measureOwnCache(appContext) }

            val journal = journalFor(plan)
            val opId = withContext(Dispatchers.IO) {
                repository.createOperationRequest(
                    scanSessionId = _state.lastScanId ?: "",
                    serviceId = "app_residue",
                    requestedAction = journal.requestedAction,
                    selectionCount = journal.selectionCount,
                    keeperIds = journal.keeperIds,
                    exclusionIds = journal.exclusionIds,
                    predictedEligibleBytes = journal.predictedEligibleBytes,
                )
            }

            _state = _state.copy(
                pendingOperationId = opId,
                pendingOperationAction = plan.action.wire,
                pendingOperationPredictedBytes = plan.predictedBytes,
                pendingPlan = plan,
                preparedCacheBefore = preOp,
                operationStatus = OperationStatus.AWAITING_CONSENT,
            )
            CleanupPreparationResult(success = true, operationId = opId)
        } catch (e: CancellationException) {
            // Preparation is not destructive: releasing the slot is always safe.
            withContext(NonCancellable) { resetAfterPreparationFailure() }
            throw e
        } catch (e: Exception) {
            resetAfterPreparationFailure()
            CleanupPreparationResult(
                success = false,
                errorMessage = e.message ?: "تعذّر تحضير العملية",
            )
        }
    }

    private suspend fun resetAfterPreparationFailure() {
        _state = _state.copy(
            operationStatus = OperationStatus.IDLE,
            pendingOperationId = null,
            pendingOperationAction = null,
            pendingOperationPredictedBytes = 0L,
            pendingPlan = null,
            preparedCacheBefore = null,
        )
    }

    // ------------------------------------------------------------ execution

    /**
     * Executes the prepared cleanup with explicit consent bound to [operationId].
     *
     * The prepared plan is re-derived from live state immediately before any
     * destructive call: if protection or the reviewed scope drifted, consent is
     * invalidated and nothing is deleted.
     */
    fun executeCleanup(operationId: String, consentGranted: Boolean): CleanupExecutionResult {
        val pendingOpId = _state.pendingOperationId
            ?: return CleanupExecutionResult(
                success = false,
                errorMessage = "لا توجد عملية بانتظار الموافقة",
                finalStatus = OperationStatus.FAILED,
            )
        val prepared = _state.pendingPlan

        if (!consentMatchesPending(pendingOpId, operationId)) {
            return CleanupExecutionResult(
                success = false,
                errorMessage = "معرّف العملية غير مطابق - رفض التنفيذ",
                finalStatus = OperationStatus.FAILED,
            )
        }
        if (prepared == null) {
            return CleanupExecutionResult(
                success = false,
                errorMessage = "لا توجد خطة محضّرة",
                finalStatus = OperationStatus.FAILED,
            )
        }
        if (_state.operationStatus != OperationStatus.AWAITING_CONSENT) {
            return CleanupExecutionResult(
                success = false,
                errorMessage = "الحالة غير صالحة للتنفيذ",
                finalStatus = OperationStatus.FAILED,
            )
        }

        // Explicit operation identity. An unknown or tampered action is rejected
        // outright - there is no "otherwise wipe the whole cache" default.
        val declaredAction = ResidueAction.fromWire(_state.pendingOperationAction)
            ?: return CleanupExecutionResult(
                success = false,
                errorMessage = "إجراء غير معروف - رُفض التنفيذ",
                finalStatus = OperationStatus.FAILED,
            )
        if (declaredAction != prepared.action) {
            return CleanupExecutionResult(
                success = false,
                errorMessage = "إجراء العملية لا يطابق الخطة المحضّرة - رُفض التنفيذ",
                finalStatus = OperationStatus.FAILED,
            )
        }

        if (!consentGranted) {
            _state = _state.copy(
                operationStatus = OperationStatus.CANCELLED,
                lastOperationResult = "CANCELLED",
                pendingOperationId = null,
                pendingOperationAction = null,
                pendingOperationPredictedBytes = 0L,
                pendingPlan = null,
                preparedCacheBefore = null,
            )
            scope.launch {
                withContext(Dispatchers.IO + NonCancellable) {
                    repository.recordConsent(pendingOpId, granted = false)
                }
            }
            return CleanupExecutionResult(
                success = false,
                errorMessage = "لم يُنفّذ التنظيف",
                finalStatus = OperationStatus.CANCELLED,
            )
        }

        _state = _state.copy(operationStatus = OperationStatus.EXECUTING)

        // Executes on the view-model scope, so leaving the screen cannot cancel a
        // destructive operation half-way.
        cleanupJob = scope.launch {
            try {
                val current = withContext(Dispatchers.IO) { rebuildPlan(prepared.action) }
                val validation = validateResiduePlan(prepared, current)
                if (!validation.allowed) {
                    withContext(Dispatchers.IO) {
                        repository.recordItemOutcomes(
                            pendingOpId,
                            listOf(
                                Outcome(
                                    itemId = "authorization_invalidated",
                                    result = "REJECTED",
                                    exists = true,
                                    bytes = null,
                                    error = validation.rejection.name,
                                ).toEntity(pendingOpId),
                            ),
                            finalStatus = OperationStatus.CANCELLED.name,
                        )
                    }
                    withContext(NonCancellable) {
                        _state = _state.copy(
                            operationStatus = OperationStatus.CANCELLED,
                            lastOperationResult = validation.rejection.name,
                            lastOperationVerified = false,
                            lastFreedBytes = null,
                            prepareError = validation.message,
                            pendingOperationId = null,
                            pendingOperationAction = null,
                            pendingOperationPredictedBytes = 0L,
                            pendingPlan = null,
                            preparedCacheBefore = null,
                        )
                    }
                    return@launch
                }

                withContext(Dispatchers.IO) { repository.recordConsent(pendingOpId, granted = true) }

                val outcome = when (prepared.action) {
                    ResidueAction.CLEAR_OWN_CACHE -> runCacheCleanup(pendingOpId)
                    ResidueAction.CLEANUP_SELECTED -> runSelectedCacheCleanup(pendingOpId)
                }

                withContext(Dispatchers.IO) {
                    repository.updateOperationStatus(pendingOpId, outcome.finalStatus.name)
                }

                withContext(NonCancellable) {
                    _state = reconciled(
                        _state.copy(
                            facts = refreshFacts(),
                            operationStatus = outcome.finalStatus,
                            lastFreedBytes = outcome.reclaimedBytes,
                            lastOperationResult = outcome.report,
                            lastOperationVerified = outcome.verified,
                            prepareError = null,
                            pendingOperationId = null,
                            pendingOperationAction = null,
                            pendingOperationPredictedBytes = 0L,
                            pendingPlan = null,
                            preparedCacheBefore = null,
                        )
                    )
                }
            } catch (e: CancellationException) {
                // Mid-execution cancellation is not proof that nothing was deleted.
                // Recover durably and report only what was measured, without erasing any
                // already-verified per-item outcome.
                withContext(NonCancellable) {
                    val after = runCatching {
                        withContext(Dispatchers.IO) { measureOwnCache(appContext) }
                    }.getOrNull() ?: CacheMeasurement.UNKNOWN

                    // Durable recovery. This is the only record that the run was
                    // interrupted, and it is written here because the ordinary success
                    // path never ran. It cannot be mistaken for a verified deletion:
                    // the result is INTERRUPTED and the final status is UNKNOWN. It uses
                    // its own item id so an outcome already journaled for a real
                    // target is never overwritten.
                    val before = _state.preparedCacheBefore
                    val measured = if (before != null && before.measured && after.measured) {
                        (before.bytes - after.bytes).coerceAtLeast(0L)
                    } else {
                        null
                    }
                    runCatching {
                        withContext(Dispatchers.IO) {
                            repository.recordItemOutcomes(
                                pendingOpId,
                                listOf(
                                    Outcome(
                                        itemId = INTERRUPTED_ITEM_ID,
                                        result = "INTERRUPTED",
                                        exists = after.files > 0,
                                        bytes = measured,
                                        error = if (measured == null) {
                                            "post_cancel_measurement_unavailable"
                                        } else {
                                            null
                                        },
                                    ).toEntity(pendingOpId),
                                ),
                                finalStatus = OperationStatus.UNKNOWN.name,
                            )
                        }
                    }

                    // A cancelled run is not evidence that nothing was deleted, so the
                    // reported status comes from the measurement just taken, not from
                    // the word "cancelled". Only an unmeasurable post-state is UNKNOWN.
                    val verification = classifyCacheCleanup(
                        before = before ?: CacheMeasurement.UNKNOWN,
                        after = after,
                    )
                    val honestStatus = if (measured == null) {
                        OperationStatus.UNKNOWN
                    } else {
                        statusFor(verification)
                    }

                    _state = reconciled(
                        _state.copy(
                            operationStatus = honestStatus,
                            lastOperationResult = "INTERRUPTED_${verification.verification.name}",
                            lastOperationVerified = false,
                            lastFreedBytes = null,
                            pendingOperationId = null,
                            pendingOperationAction = null,
                            pendingOperationPredictedBytes = 0L,
                            pendingPlan = null,
                            preparedCacheBefore = null,
                            cacheMeasuredAfter = after,
                        )
                    )
                }
                throw e
            } catch (e: Exception) {
                withContext(NonCancellable) {
                    val after = runCatching { withContext(Dispatchers.IO) { measureOwnCache(appContext) } }
                        .getOrNull()
                        ?: CacheMeasurement.UNKNOWN

                    runCatching {
                        withContext(Dispatchers.IO) {
                            repository.recordItemOutcomes(
                                pendingOpId,
                                listOf(
                                    Outcome(
                                        itemId = "cleanup_error",
                                        result = "ERROR",
                                        exists = after.files > 0,
                                        bytes = null,
                                        error = e.message,
                                    ).toEntity(pendingOpId),
                                ),
                                finalStatus = OperationStatus.FAILED.name,
                            )
                        }
                    }

                    _state = _state.copy(
                        operationStatus = OperationStatus.FAILED,
                        lastOperationResult = "ERROR",
                        lastOperationVerified = false,
                        cacheMeasuredAfter = after,
                        pendingOperationId = null,
                        pendingOperationAction = null,
                        pendingOperationPredictedBytes = 0L,
                        pendingPlan = null,
                        preparedCacheBefore = null,
                    )
                }
            }
        }

        return CleanupExecutionResult(success = true, finalStatus = OperationStatus.EXECUTING)
    }

    /** Cancels a pending operation before execution. Only legal from AWAITING_CONSENT. */
    fun cancelPendingOperation() {
        if (_state.operationStatus != OperationStatus.AWAITING_CONSENT) return
        val opId = _state.pendingOperationId ?: return
        _state = _state.copy(
            operationStatus = OperationStatus.CANCELLED,
            pendingOperationId = null,
            pendingOperationAction = null,
            pendingOperationPredictedBytes = 0L,
            pendingPlan = null,
            preparedCacheBefore = null,
            lastOperationResult = "CANCELLED",
        )
        scope.launch {
            withContext(Dispatchers.IO + NonCancellable) {
                repository.recordConsent(opId, granted = false)
            }
        }
    }

    // ------------------------------------------------------------- internals

    private suspend fun runCacheCleanup(operationId: String): CleanupOutcome {
        val before = withContext(Dispatchers.IO) { measureOwnCache(appContext) }

        // If the pre-state cannot be measured, deleting anyway would produce a change
        // we could not attribute or report: "UNKNOWN" is only honest if we did not
        // first perform an unmeasured destructive act and then shrug at it.
        if (!canExecuteMeasuredCleanup(before)) {
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) {
                    repository.recordItemOutcomes(
                        operationId,
                        listOf(
                            Outcome(
                                itemId = OWN_CACHE_ID,
                                result = "UNVERIFIED",
                                exists = true,
                                bytes = null,
                                error = "pre_measurement_failed",
                            ).toEntity(operationId),
                        ),
                        finalStatus = OperationStatus.UNKNOWN.name,
                    )
                }
            }
            return CleanupOutcome(
                finalStatus = OperationStatus.UNKNOWN,
                reclaimedBytes = 0L,
                verified = false,
                report = "UNKNOWN",
                cacheAfter = CacheMeasurement.UNKNOWN,
            )
        }

        withContext(Dispatchers.IO) { clearOwnCache(appContext) }
        val after = withContext(Dispatchers.IO) { measureOwnCache(appContext) }

        val verification = classifyCacheCleanup(before, after)
        val finalStatus = statusFor(verification)

        withContext(NonCancellable) {
            withContext(Dispatchers.IO) {
                repository.recordItemOutcomes(
                    operationId,
                    listOf(
                        Outcome(
                            itemId = OWN_CACHE_ID,
                            result = when (verification.verification) {
                                CleanupVerification.COMPLETE -> "SUCCESS"
                                CleanupVerification.PARTIAL -> "PARTIAL"
                                CleanupVerification.NO_CHANGE -> "NO_CHANGE"
                                CleanupVerification.UNKNOWN -> "UNVERIFIED"
                            },
                            exists = after.files > 0,
                            bytes = verification.reclaimedBytes,
                            error = verification.message.takeIf {
                                verification.verification == CleanupVerification.UNKNOWN
                            },
                        ).toEntity(operationId),
                    ),
                    finalStatus = finalStatus.name,
                )
            }
        }

        return CleanupOutcome(
            finalStatus = finalStatus,
            reclaimedBytes = verification.reclaimedBytes,
            verified = verification.verifiedClean,
            report = verification.verification.name,
            cacheAfter = after,
        )
    }

    /**
     * Selective cleanup. Only targets that are still executable right now are
     * touched; the plan signature was already re-validated by the caller.
     */
    private suspend fun runSelectedCacheCleanup(operationId: String): CleanupOutcome {
        val outsideCache = _state.pendingPlan?.targets.orEmpty()
            .filter { ResidueTargetKind.forItem(it) != ResidueTargetKind.APP_CACHE }

        // Defence in depth: an unsupported target must never reach the adapter even if
        // a future caller forgets to validate first.
        if (outsideCache.isNotEmpty()) {
            return CleanupOutcome(
                finalStatus = OperationStatus.FAILED,
                reclaimedBytes = 0L,
                verified = false,
                report = "UNSUPPORTED_TARGET",
                cacheAfter = CacheMeasurement.UNKNOWN,
            )
        }

        return runCacheCleanup(operationId)
    }

    private suspend fun rebuildPlan(action: ResidueAction): ResiduePlan {
        val facts = withContext(Dispatchers.IO) { readDeviceFacts(appContext, includeMedia = _state.includeMediaStore) }
        val candidates = residueCandidatesOf(facts)
        return when (action) {
            ResidueAction.CLEANUP_SELECTED -> planSelectedCleanup(
                candidates = candidates,
                selected = _state.selectedItems,
                protected = _state.protectedItems,
                keepers = duplicateKeeperSetOf(facts),
            )

            ResidueAction.CLEAR_OWN_CACHE -> planWholeCacheCleanup(
                cacheBytes = facts.ownCacheBytes,
                cacheFiles = facts.ownCacheFiles,
                protected = _state.protectedItems,
            )
        }
    }

    private suspend fun refreshFacts(): DeviceFacts =
        withContext(Dispatchers.IO) { readDeviceFacts(appContext, includeMedia = _state.includeMediaStore) }

    override fun onCleared() {
        scanJob?.cancel()
        cleanupJob?.cancel()
        super.onCleared()
    }
}

/** Keeps the derived byte counter tied to authoritative item metadata. */
private fun reconciled(state: ResidueSharedState): ResidueSharedState {
    val candidates = residueCandidatesOf(state.facts)
    // A rescan can drop a candidate (media deleted, permission revoked, files gone).
    // Carrying a stale id forward would let "clean what I reviewed" mean an item that
    // is no longer in the reviewed list, so the selection is pruned to real candidates.
    val knownIds = candidates.mapTo(HashSet()) { it.itemId }
    val selection = state.selectedItems.filterTo(HashSet()) { it in knownIds }
    val bytes = candidates
        .filter { it.itemId in selection && it.kind.executableHere }
        .sumOf { it.bytes }
    return state.copy(selectedItems = selection, selectedBytes = bytes)
}

/** Every observation the scan produced, executable or merely informational. */
internal fun residueCandidatesOf(facts: DeviceFacts): List<ResidueCandidate> {
    val cache = listOf(
        ResidueCandidate(
            itemId = OWN_CACHE_ID,
            kind = ResidueTargetKind.APP_CACHE,
            bytes = facts.ownCacheBytes,
        ),
    )

    val media = buildList {
        facts.media.duplicateGroups.forEach { group ->
            group.uris.forEach { uri ->
                add(ResidueCandidate(uri, ResidueTargetKind.MEDIA_STORE, group.sizeBytes))
            }
        }
        facts.media.largestFiles.forEach { file ->
            add(ResidueCandidate(file.uriString, ResidueTargetKind.MEDIA_STORE, file.sizeBytes))
        }
    }.distinctBy { it.itemId }

    return cache + media
}

/** The keeper of every duplicate group: the first URI, never deletable. */
internal fun duplicateKeeperSetOf(facts: DeviceFacts): Set<String> =
    facts.media.duplicateGroups.mapNotNull { it.uris.firstOrNull() }.toSet()

private fun rejectionMessage(action: ResidueAction, plan: ResiduePlan): String = when {
    action == ResidueAction.CLEANUP_SELECTED && plan.targets.isEmpty() ->
        "لم تحدد أي ملف مدعوم للتنظيف. الملفات المدعومة هنا هي كاش KNOUX فقط."
    else -> "لا توجد ملفات قابلة للتنظيف في النطاق المحدد"
}

/** A measured outcome row, with honest nulls where nothing was measured named. */
private data class Outcome(
    val itemId: String,
    val result: String,
    val exists: Boolean,
    val bytes: Long?,
    val error: String?,
) {
    fun toEntity(operationId: String) = OperationItemOutcomeEntity(
        operationId = operationId,
        itemId = itemId,
        result = result,
        postQueryExists = exists,
        measuredBytes = bytes,
        providerError = error,
        completedAt = System.currentTimeMillis(),
    )
}

private data class CleanupOutcome(
    val finalStatus: OperationStatus,
    val reclaimedBytes: Long,
    val verified: Boolean,
    val report: String,
    val cacheAfter: CacheMeasurement,
)

/** Cleanup scope with pre-operation snapshot for verification. */
data class CleanupScope(
    val targetItemIds: List<String>,
    val pendingOperationId: String? = null,
)

/** Shared state for all residue screens. */
data class ResidueSharedState(
    val facts: DeviceFacts = DeviceFacts(),
    val isScanning: Boolean = false,
    val scanError: String? = null,
    val lastScanId: String? = null,
    val sessionsLogged: Int = 0,
    val itemsLogged: Int = 0,
    val operationsLogged: Int = 0,
    val capabilityStatus: String = "UNKNOWN",
    val progress: Float = 0f,
    val stageLabel: String = "",
    val includeMediaStore: Boolean = true,
    val safSourceUri: String? = null,
    val protectedItems: Set<String> = emptySet(),
    val selectedItems: Set<String> = emptySet(),
    val selectedBytes: Long = 0L,
    val pendingOperationId: String? = null,
    val pendingOperationAction: String? = null,
    val pendingOperationPredictedBytes: Long = 0L,
    val pendingPlan: ResiduePlan? = null,
    val preparedCacheBefore: CacheMeasurement? = null,
    val cacheMeasuredAfter: CacheMeasurement? = null,
    val operationStatus: OperationStatus = OperationStatus.IDLE,
    val lastFreedBytes: Long? = null,
    val lastOperationResult: String? = null,
    val lastOperationVerified: Boolean = false,
    /** Honest reason a preparation or execution was refused, shown to the user. */
    val prepareError: String? = null,
) {
    val loaded: Boolean get() = facts.computedAt > 0L

    /** Bytes measured in this app's own cache directories. */
    val ownCacheBytes: Long get() = facts.ownCacheBytes

    val hasPendingOperation: Boolean get() = pendingOperationId != null

    /** True only when a fresh, executable selection exists. */
    val hasExecutableSelection: Boolean
        get() = selectedItems.any { it == OWN_CACHE_ID && it !in protectedItems } &&
            facts.ownCacheBytes > 0L

    val canPrepareCleanup: Boolean
        get() = operationStatus == OperationStatus.IDLE ||
            operationStatus == OperationStatus.VERIFIED ||
            operationStatus == OperationStatus.PARTIAL ||
            operationStatus == OperationStatus.NO_CHANGE ||
            operationStatus == OperationStatus.UNKNOWN ||
            operationStatus == OperationStatus.FAILED ||
            operationStatus == OperationStatus.CANCELLED
}

/** Complete operation state machine with legal transitions. */
enum class OperationStatus {
    IDLE,
    PREPARING,
    AWAITING_CONSENT,
    EXECUTING,
    VERIFIED,
    PARTIAL,
    NO_CHANGE,
    /** Executed, but the post-state could not be measured - never success. */
    UNKNOWN,
    FAILED,
    CANCELLED,
}

data class CleanupPreparationResult(
    val success: Boolean,
    val operationId: String? = null,
    val errorMessage: String? = null,
)

data class CleanupExecutionResult(
    val success: Boolean,
    val finalStatus: OperationStatus? = null,
    val errorMessage: String? = null,
)
