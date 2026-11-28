package com.knoux.ai.ui.v2

import java.security.MessageDigest

/**
 * Pure operation-safety policy for the M03 residue surface.
 *
 * Everything here is deterministic and free of Android types, so the rules that
 * decide *whether a destructive action may run* are exercised by JVM regression
 * tests against the exact code production calls - never against a re-implemented
 * copy inside a test.
 *
 * The rules:
 *  - a candidate is executable only when it has a real execution adapter here;
 *  - selecting nothing never escalates wiping the whole cache;
 *  - unsupported observations stay visible but never enter an executable plan;
 *  - protected items and duplicate keepers are removed again immediately before
 *    execution, and any drift in the reviewed scope invalidates the consent.
 */

const val OWN_CACHE_ID = "knoux_own_cache"

/** What a residue candidate actually is, and therefore who may delete it. */
enum class ResidueTargetKind(
    /** Stable id of the adapter able to execute this kind, or null when none exists here. */
    val executionAdapter: String?,
    /** Exact, user-visible reason this kind is not executable from this surface. */
    val limitation: String?,
) {
    /** Directories owned by this app: cache, code_cache, external cache. */
    APP_CACHE("app_owned_cache_dirs", null),

    /**
     * Rows in the platform MediaStore. KNOUX cannot delete these itself: Android
     * requires a system-mediated, user-confirmed delete request per batch.
     */
    MEDIA_STORE(
        executionAdapter = null,
        limitation = "ملفات الوسائط تُحذف فقط عبر طلب حذف رسمي من أندرويد (MediaStore) بعد تأكيدك، وليس من محرك التنظيف هذا.",
    );

    val executableHere: Boolean get() = executionAdapter != null

    companion object {
        /** Item identity decides the adapter; never the label or the folder name. */
        fun forItem(itemId: String): ResidueTargetKind =
            if (itemId == OWN_CACHE_ID) APP_CACHE else MEDIA_STORE
    }
}

/** The only destructive actions this surface can lawfully perform. */
enum class ResidueAction(val wire: String) {
    /** Deletes every entry inside KNOUX's own cache directories. */
    CLEAR_OWN_CACHE("clear_own_cache"),

    /** Deletes exactly the reviewed, authorized cache selection. */
    CLEANUP_SELECTED("cleanup_selected");

    companion object {
        /** Strict decode. An unknown journal value is rejected, never widened. */
        fun fromWire(raw: String?): ResidueAction? =
            entries.firstOrNull { it.wire == raw }
    }
}

/** One reviewable residue candidate. */
data class ResidueCandidate(
    val itemId: String,
    val kind: ResidueTargetKind,
    val bytes: Long,
)

/** The immutable plan the user reviewed and consented to. */
data class ResiduePlan(
    val action: ResidueAction,
    val targets: List<String> = emptyList(),
    val keeperIds: List<String> = emptyList(),
    val exclusionIds: List<String> = emptyList(),
    val predictedBytes: Long = 0L,
    val signature: String = "",
) {
    val hasExecutableTargets: Boolean get() = targets.isNotEmpty()

    companion object {
        val EMPTY = ResiduePlan(action = ResidueAction.CLEANUP_SELECTED)
    }
}

/** Why a plan may not be executed. */
enum class ResidueRejection {
    NONE,
    NOTHING_TO_CLEAN,
    NO_EXECUTABLE_TARGET,
    SCOPE_CHANGED,
    PROTECTION_CHANGED,
    UNKNOWN_ACTION,
}

data class ResiduePlanValidation(
    val allowed: Boolean,
    val rejection: ResidueRejection = ResidueRejection.NONE,
    val message: String? = null,
)

/**
 * Builds the plan for an explicit reviewed selection.
 *
 * Never widens the scope: an item that is unsupported here, protected, or a
 * duplicate keeper is recorded as an exclusion and is not executed. Empty
 * selection yields an empty plan, never a whole-cache wipe.
 */
fun planSelectedCleanup(
    candidates: List<ResidueCandidate>,
    selected: Set<String>,
    protected: Set<String>,
    keepers: Set<String>,
): ResiduePlan {
    if (selected.isEmpty()) return ResiduePlan.EMPTY

    val byId = candidates.associateBy { it.itemId }
    val executable = mutableListOf<ResidueCandidate>()
    val excluded = mutableListOf<String>()
    var predicted = 0L

    for (id in selected.sorted()) {
        val candidate = byId[id]
        when {
            candidate == null -> excluded += id
            !candidate.kind.executableHere -> excluded += id
            id in protected -> excluded += id
            id in keepers -> excluded += id
            else -> {
                executable += candidate
                predicted += candidate.bytes
            }
        }
    }

    // Only protection that belongs to this plan's domain is recorded as a keeper;
    // unrelated protected items must not be smuggled into the journal.
    val domainKeepers = (protected + keepers).filter { it in byId }.sorted()
    val targetIds = executable.map { it.itemId }

    return ResiduePlan(
        action = ResidueAction.CLEANUP_SELECTED,
        targets = targetIds,
        keeperIds = domainKeepers,
        exclusionIds = excluded.distinct().sorted(),
        predictedBytes = predicted,
        signature = signatureOf(
            ResidueAction.CLEANUP_SELECTED,
            targetIds,
            domainKeepers,
            excluded.distinct().sorted(),
        ),
    )
}

/**
 * Builds the plan for the one explicit whole-cache action. This is only reachable
 * from its own labelled control - never from an empty selection.
 */
fun planWholeCacheCleanup(
    cacheBytes: Long,
    cacheFiles: Int,
    protected: Set<String>,
): ResiduePlan {
    if (OWN_CACHE_ID in protected) return ResiduePlan.EMPTY
    if (cacheBytes <= 0L && cacheFiles <= 0) return ResiduePlan.EMPTY

    return ResiduePlan(
        action = ResidueAction.CLEAR_OWN_CACHE,
        targets = listOf(OWN_CACHE_ID),
        keeperIds = emptyList(),
        exclusionIds = emptyList(),
        predictedBytes = cacheBytes,
        signature = signatureOf(
            ResidueAction.CLEAR_OWN_CACHE,
            listOf(OWN_CACHE_ID),
            emptyList(),
            emptyList(),
        ),
    )
}

/**
 * Re-validates a prepared plan against a plan rebuilt from live state, immediately
 * before execution. Any changed protection or scope invalidates the consent.
 */
fun validateResiduePlan(
    prepared: ResiduePlan,
    current: ResiduePlan,
): ResiduePlanValidation {
    if (!prepared.hasExecutableTargets) {
        return ResiduePlanValidation(
            allowed = false,
            rejection = ResidueRejection.NOTHING_TO_CLEAN,
            message = "لا توجد عناصر قابلة للتنظيف في النطاق المحدد.",
        )
    }
    if (prepared.action != current.action) {
        return ResiduePlanValidation(
            allowed = false,
            rejection = ResidueRejection.SCOPE_CHANGED,
            message = "تغيّر نوع الإجراء بعد التحضير - أعد التحضير قبل التنفيذ.",
        )
    }
    if (prepared.keeperIds.toSet() != current.keeperIds.toSet()) {
        return ResiduePlanValidation(
            allowed = false,
            rejection = ResidueRejection.PROTECTION_CHANGED,
            message = "تغيّرت الحماية بعد التحضير - أعد التحضير قبل التنفيذ.",
        )
    }
    if (prepared.signature != current.signature) {
        return ResiduePlanValidation(
            allowed = false,
            rejection = ResidueRejection.SCOPE_CHANGED,
            message = "تغيّر النطاق المراجع بعد التحضير - أعد التحضير قبل التنفيذ.",
        )
    }
    if (!current.hasExecutableTargets) {
        return ResiduePlanValidation(
            allowed = false,
            rejection = ResidueRejection.NO_EXECUTABLE_TARGET,
            message = "لا يوجد ملف مدعوم للتنفيذ في هذا النطاق.",
        )
    }
    return ResiduePlanValidation(allowed = true)
}

/** Deterministic signature over the exact reviewed scope. */
private fun signatureOf(
    action: ResidueAction,
    targets: List<String>,
    keepers: List<String>,
    exclusions: List<String>,
): String {
    // Note on what is absent: predicted bytes are deliberately NOT part of the
    // signature.
    //
    // The signature answers "is this still the exact scope the user reviewed?".
    // Predicted bytes are an estimate that legitimately drifts between preparation
    // and execution - the app writes a log, a thumbnail lands in cache - while the
    // reviewed scope (which identities, which protectors) is unchanged. Folding a
    // volatile estimate in here would reject valid consent on almost every run and,
    // worse, would teach the wrong invariant: what must be immutable is the set of
    // identities, and the honesty about how much moved is carried by the measured
    // before/after in [classifyCacheCleanup], never by this estimate.
    val payload = buildString {
        append(action.wire).append('|')
        append(targets.joinToString(",")).append('|')
        append(keepers.joinToString(",")).append('|')
        append(exclusions.joinToString(","))
    }
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    return digest.take(8).joinToString("") { "%02x".format(it) }
}

// ---------------------------------------------------------------------------
// Verification: what actually happened on disk
// ---------------------------------------------------------------------------

/** A cache measurement that remembers whether it succeeded at all. */
data class CacheMeasurement(
    val measured: Boolean,
    val bytes: Long,
    val files: Int,
) {
    companion object {
        fun of(bytes: Long, files: Int) = CacheMeasurement(measured = true, bytes = bytes, files = files)
        val UNKNOWN = CacheMeasurement(measured = false, bytes = 0L, files = 0)
    }
}

enum class CleanupVerification { COMPLETE, PARTIAL, NO_CHANGE, UNKNOWN }

data class CacheCleanupOutcome(
    val verification: CleanupVerification,
    /** Measured reduction of app-cache bytes. Never device free space. */
    val reclaimedBytes: Long,
    val filesBefore: Int,
    val filesAfter: Int,
    val message: String,
) {
    val verifiedClean: Boolean get() = verification == CleanupVerification.COMPLETE
}

/**
 * Classifies a cache cleanup from two *measured* directory states.
 *
 * A failed measurement is never reported as a completed deletion, and a non-zero
 * file count is never reported as COMPLETE even when bytes read zero (zero-byte
 * files still exist on disk).
 */
fun classifyCacheCleanup(
    before: CacheMeasurement,
    after: CacheMeasurement,
): CacheCleanupOutcome {
    if (!before.measured || !after.measured) {
        return CacheCleanupOutcome(
            verification = CleanupVerification.UNKNOWN,
            reclaimedBytes = 0L,
            filesBefore = if (before.measured) before.files else -1,
            filesAfter = if (after.measured) after.files else -1,
            message = "تعذّر قياس الكاش قبل/بعد التنظيف - النتيجة غير مؤكدة.",
        )
    }

    val reclaimed = (before.bytes - after.bytes).coerceAtLeast(0L)

    // Nothing was removed. Checked before COMPLETE so an already-empty cache is
    // reported as "no change", never as a successful deletion that reclaimed nothing.
    // It also covers a cache that *grew* while we ran: new writes by the running app
    // are not evidence that our deletion worked, and PARTIAL would overstate it.
    if (after.bytes >= before.bytes && after.files >= before.files) {
        return CacheCleanupOutcome(
            verification = CleanupVerification.NO_CHANGE,
            reclaimedBytes = 0L,
            filesBefore = before.files,
            filesAfter = after.files,
            message = "لا تغيير: لم ينقص كاش KNOUX أثناء التنظيف.",
        )
    }

    if (after.files == 0 && after.bytes == 0L) {
        return CacheCleanupOutcome(
            verification = CleanupVerification.COMPLETE,
            reclaimedBytes = reclaimed,
            filesBefore = before.files,
            filesAfter = after.files,
            message = "تم التحقق: مجلدات كاش KNOUX فارغة الآن.",
        )
    }

    return CacheCleanupOutcome(
        verification = CleanupVerification.PARTIAL,
        reclaimedBytes = reclaimed,
        filesBefore = before.files,
        filesAfter = after.files,
        message = "حُذف جزء فقط: بقي ${after.files} ملف في كاش KNOUX.",
    )
}

// ---------------------------------------------------------------------------
// Scan ownership: a cancelled or stale scan can never leave the UI scanning
// ---------------------------------------------------------------------------

/**
 * Generation-based ownership of the single residue scan slot.
 *
 * A newer request always takes ownership, so a stale job can never publish over a
 * newer result. Cancellation clears the "scanning" flag only when the cancelled
 * generation still owns the slot - exactly the case where nobody else would.
 */
data class ResidueScanOwnership(
    val generation: Long = 0L,
    val owner: Long? = null,
) {
    val isScanning: Boolean get() = owner != null

    fun begin(): ResidueScanOwnership {
        val next = generation + 1
        return ResidueScanOwnership(generation = next, owner = next)
    }

    /** True when [generation] is the job allowed to publish its result. */
    fun owns(generation: Long): Boolean = owner == generation

    fun complete(generation: Long): ResidueScanOwnership =
        if (owns(generation)) copy(owner = null) else this

    fun fail(generation: Long): ResidueScanOwnership = complete(generation)
}

// ---------------------------------------------------------------------------
// Selection: refuse what cannot be executed instead of offering it
// ---------------------------------------------------------------------------

sealed interface ResidueSelectionDecision {
    /** The toggle is legal; [wasSelected] says which way it flips. */
    data class Allowed(val wasSelected: Boolean) : ResidueSelectionDecision

    enum class Refused : ResidueSelectionDecision {
        /** Item is explicitly protected by the user. */
        Protected,

        /** This surface has no execution adapter for the item's kind. */
        UnsupportedHere,

        /** The item's measured size is zero, so there is nothing to clean. */
        NothingToClean,

        /** A cleanup is prepared or running; selection is frozen. */
        OperationInProgress,
    }
}

/**
 * Decides whether [itemId] may be toggled into the reviewed selection.
 *
 * An unsupported item is refused here rather than accepted and dropped later: a
 * checkbox the user can tick but that can never execute is a false promise.
 */
fun selectionDecision(
    itemId: String,
    protected: Set<String>,
    selected: Set<String>,
    executableBytes: Long,
    operationStatus: OperationStatus,
): ResidueSelectionDecision = when {
    operationStatus == OperationStatus.AWAITING_CONSENT ||
        operationStatus == OperationStatus.EXECUTING ->
        ResidueSelectionDecision.Refused.OperationInProgress

    itemId in protected -> ResidueSelectionDecision.Refused.Protected
    ResidueTargetKind.forItem(itemId) != ResidueTargetKind.APP_CACHE ->
        ResidueSelectionDecision.Refused.UnsupportedHere
    executableBytes <= 0L -> ResidueSelectionDecision.Refused.NothingToClean
    else -> ResidueSelectionDecision.Allowed(wasSelected = itemId in selected)
}

// ---------------------------------------------------------------------------
// Journaling: what Room is told, derived only from the reviewed plan
// ---------------------------------------------------------------------------

/** The exact fields an operation journal row is written from. */
data class ResidueJournal(
    val requestedAction: String,
    val selectionCount: Int,
    val keeperIds: List<String>,
    val exclusionIds: List<String>,
    val predictedEligibleBytes: Long,
)

/**
 * Journal fields for [plan].
 *
 * Keepers are protected items *inside this plan's domain* and exclusions are the
 * reviewed candidates this run deliberately will not execute (unsupported here or
 * protected). Unrelated protected items from other surfaces are never smuggled in.
 */
fun journalFor(plan: ResiduePlan): ResidueJournal = ResidueJournal(
    requestedAction = plan.action.wire,
    selectionCount = plan.targets.size,
    keeperIds = plan.keeperIds,
    exclusionIds = plan.exclusionIds,
    predictedEligibleBytes = plan.predictedBytes,
)

/**
 * Truthful capability status for a residue scan.
 *
 * When the MediaStore stage was never run, the status is "SKIPPED" - recording
 * PERMISSION_REQUIRED would claim Android refused a query nobody made.
 */
fun residueCapabilityStatus(
    includeMedia: Boolean,
    permissionGranted: Boolean,
    readSucceeded: Boolean,
): String = when {
    !includeMedia -> "SKIPPED"
    !readSucceeded && !permissionGranted -> "PERMISSION_REQUIRED"
    !readSucceeded -> "FAILED"
    else -> "COMPLETED"
}

/**
 * Whether a new preparation may start, given the current operation status.
 *
 * Refusing a second prepare while one is in flight is what stops two journals, two
 * consent dialogs and two destructive passes for one tap.
 */
fun preparationAllowed(status: OperationStatus): Boolean = when (status) {
    OperationStatus.PREPARING,
    OperationStatus.AWAITING_CONSENT,
    OperationStatus.EXECUTING,
    -> false

    else -> true
}

/** Whether a consent tap refers to the operation currently awaiting consent. */
fun consentMatchesPending(
    pendingOperationId: String?,
    requestedOperationId: String,
): Boolean = pendingOperationId != null && pendingOperationId == requestedOperationId

/**
 * Whether a destructive cache pass may start at all.
 *
 * If the pre-state cannot be measured, performing the deletion would produce a
 * change nobody could attribute or report afterwards. A truthful "UNKNOWN" is only
 * acceptable when it was not preceded by an unmeasured destructive act.
 */
fun canExecuteMeasuredCleanup(before: CacheMeasurement): Boolean = before.measured

/**
 * The status a finished cleanup may report, from what was actually measured.
 *
 * Honesty rule: VERIFIED requires a positively confirmed empty on-disk state.
 * Shrunk bytes, or an after-state that could not be read, are never VERIFIED.
 */
fun statusFor(outcome: CacheCleanupOutcome): OperationStatus = when (outcome.verification) {
    CleanupVerification.COMPLETE -> OperationStatus.VERIFIED
    CleanupVerification.PARTIAL -> OperationStatus.PARTIAL
    CleanupVerification.NO_CHANGE -> OperationStatus.NO_CHANGE
    CleanupVerification.UNKNOWN -> OperationStatus.UNKNOWN
}
