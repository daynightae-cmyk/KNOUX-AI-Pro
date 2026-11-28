package com.knoux.ai.ui.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression tests for the M03 residue safety correction (defects A-H).
 *
 * These call the exact pure functions production calls - [planSelectedCleanup],
 * [validateResiduePlan], [classifyCacheCleanup], [selectionDecision], [journalFor],
 * [statusFor], [ResidueScanOwnership] - so a regression here is a regression in the
 * shipping decision, not in a copy of it.
 *
 * The two Context-bound behaviours (MediaStore-disabled read scope, and the shared
 * ViewModel owner wiring) are pinned as source contracts, because the JVM unit-test
 * classpath has only the stubbed android.jar.
 */
class ResidueOperationSafetyTest {

    private val cacheOnly = listOf(
        ResidueCandidate(OWN_CACHE_ID, ResidueTargetKind.APP_CACHE, 5_000L),
    )

    private val cacheAndMedia = cacheOnly + listOf(
        ResidueCandidate("content://media/external/images/1", ResidueTargetKind.MEDIA_STORE, 900L),
        ResidueCandidate("content://media/external/images/2", ResidueTargetKind.MEDIA_STORE, 900L),
    )

    // 1 -------------------------------------------------------------------
    // A newer scan request takes the slot; a stale cancellation must not be able
    // to clear the newer job's scanning flag.
    @Test
    fun newerScanTakesOwnershipAndStaleCancellationCannotStopIt() {
        val first = ResidueScanOwnership().begin()
        val second = first.begin()

        assertTrue(second.isScanning)
        assertTrue(second.owns(second.generation))
        assertFalse(second.owns(first.generation))

        val afterStaleCancel = second.fail(first.generation)
        assertTrue(
            "a stale cancellation must not leave the UI idle while a newer scan runs",
            afterStaleCancel.isScanning,
        )

        val afterSecondComplete = afterStaleCancel.complete(second.generation)
        assertFalse(afterSecondComplete.isScanning)
    }

    // 2 -------------------------------------------------------------------
    // Repeated scans must never end in a permanently "scanning" UI.
    @Test
    fun repeatedScansAlwaysLeaveTheScanSlotIdle() {
        var ownership = ResidueScanOwnership()
        repeat(25) {
            val running = ownership.begin()
            assertTrue("scan $it must report running", running.isScanning)
            ownership = running.complete(running.generation)
        }
        assertFalse(ownership.isScanning)


    }

    // 3 -------------------------------------------------------------------
    // Cancelling the only scan recovers the slot: the deadlock from defect A.
    @Test
    fun cancellingTheOwnedScanRecoversTheSlot() {
        val running = ResidueScanOwnership().begin()
        val cancelled = running.fail(running.generation)
        assertFalse("cancelled scan must not stay stuck scanning", cancelled.isScanning)
    }

    // 4 -------------------------------------------------------------------
    // Empty selection: no selective cleanup, and specifically no whole-cache wipe.
    @Test
    fun emptySelectionPlansNothingAndNeverWidensToWholeCache() {
        val plan = planSelectedCleanup(
            candidates = cacheOnly,
            selected = emptySet(),
            protected = emptySet(),
            keepers = emptySet(),
        )
        assertFalse(plan.hasExecutableTargets)
        assertTrue(plan.targets.isEmpty())
        assertEquals(ResidueAction.CLEANUP_SELECTED, plan.action)
        assertNotEquals(ResidueAction.CLEAR_OWN_CACHE, plan.action)
    }

    // 5 -------------------------------------------------------------------
    // Unsupported media can never enter an executable plan, even when selected.
    @Test
    fun unsupportedMediaCannotEnterExecutableScope() {
        val plan = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf("content://media/external/images/1", "content://media/external/images/2"),
            protected = emptySet(),
            keepers = emptySet(),
        )
        assertTrue("media has no execution adapter here", plan.targets.isEmpty())
        assertFalse(plan.hasExecutableTargets)
        assertEquals(
            listOf("content://media/external/images/1", "content://media/external/images/2"),
            plan.exclusionIds,
        )
    }

    // 6 -------------------------------------------------------------------
    // A selected cache item does execute; media alongside it stays informational.
    @Test
    fun selectedCacheExecutesWhileMediaStaysInformational() {
        val plan = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(OWN_CACHE_ID, "content://media/external/images/1"),
            protected = emptySet(),
            keepers = emptySet(),
        )
        assertEquals(listOf(OWN_CACHE_ID), plan.targets)
        assertEquals(5_000L, plan.predictedBytes)
        assertEquals(listOf("content://media/external/images/1"), plan.exclusionIds)
    }

    // 7 -------------------------------------------------------------------
    // A protected item can never be selected into the executable plan.
    @Test
    fun protectedCacheCannotBeExecuted() {
        val plan = planSelectedCleanup(
            candidates = cacheOnly,
            selected = setOf(OWN_CACHE_ID),
            protected = setOf(OWN_CACHE_ID),
            keepers = emptySet(),
        )
        assertTrue(plan.targets.isEmpty())
        assertEquals(listOf(OWN_CACHE_ID), plan.exclusionIds)
    }

    // 8 -------------------------------------------------------------------
    // The duplicate keeper (first URI of a group) can never be removed.
    @Test
    fun duplicateKeeperCannotBeRemoved() {
        val keeper = "content://media/external/images/1"
        val plan = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(keeper, "content://media/external/images/2"),
            protected = emptySet(),
            keepers = setOf(keeper),
        )
        assertFalse("keeper must be refused", keeper in plan.targets)
        assertTrue("keeper is recorded as an exclusion", keeper in plan.exclusionIds)
    }

    // 9 -------------------------------------------------------------------
    // Changing the reviewed selection after preparation invalidates consent.
    @Test
    fun changedSelectionInvalidatesPreparedAuthorization() {
        val prepared = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(OWN_CACHE_ID),
            protected = emptySet(),
            keepers = emptySet(),
        )
        val changed = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(OWN_CACHE_ID, "content://media/external/images/1"),
            protected = emptySet(),
            keepers = emptySet(),
        )
        assertNotEquals(prepared.signature, changed.signature)

        val validation = validateResiduePlan(prepared, changed)
        assertFalse(validation.allowed)
        assertEquals(ResidueRejection.SCOPE_CHANGED, validation.rejection)
    }

    // 10 ------------------------------------------------------------------
    // Protecting an item after preparation also invalidates consent.
    @Test
    fun newlyProtectedTargetInvalidatesPreparedAuthorization() {
        val prepared = planSelectedCleanup(
            candidates = cacheOnly,
            selected = setOf(OWN_CACHE_ID),
            protected = emptySet(),
            keepers = emptySet(),
        )
        val current = planSelectedCleanup(
            candidates = cacheOnly,
            selected = setOf(OWN_CACHE_ID),
            protected = setOf(OWN_CACHE_ID),
            keepers = emptySet(),
        )
        assertFalse(current.hasExecutableTargets)

        val validation = validateResiduePlan(prepared, current)
        assertFalse(validation.allowed)
        assertEquals(ResidueRejection.PROTECTION_CHANGED, validation.rejection)
    }

    // 11 ------------------------------------------------------------------
    // An unchanged plan re-validates: the guard is not a blanket refusal.
    @Test
    fun unchangedPlanApprovesExecution() {
        val plan = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(OWN_CACHE_ID),
            protected = emptySet(),
            keepers = emptySet(),
        )
        val validation = validateResiduePlan(plan, plan)
        assertTrue(validation.allowed)
        assertEquals(ResidueRejection.NONE, validation.rejection)
    }

    // 12 ------------------------------------------------------------------
    // Journaling: keeperIds are protected-in-domain only (no unrelated smuggling),
    // exclusionIds are the actually-excluded reviewed candidates, not the selection.
    @Test
    fun journalRecordsKeepersAndExclusionsSeparately() {
        val unrelatedProtected = "package/com.other.app"
        val plan = planSelectedCleanup(
            candidates = cacheAndMedia,
            selected = setOf(OWN_CACHE_ID, "content://media/external/images/2"),
            protected = setOf(unrelatedProtected),
            keepers = setOf("content://media/external/images/1"),
        )
        val journal = journalFor(plan)

        assertEquals("cleanup_selected", journal.requestedAction)
        assertEquals("only executed targets are counted", 1, journal.selectionCount)
        assertFalse(
            "unrelated protected items must not be journalled as keepers",
            unrelatedProtected in journal.keeperIds,
        )
        assertTrue(journal.exclusionIds.contains("content://media/external/images/2"))
        assertEquals(5_000L, journal.predictedEligibleBytes)
        assertFalse(
            "exclusions must not be the selected set",
            OWN_CACHE_ID in journal.exclusionIds,
        )
    }

    // 13 ------------------------------------------------------------------
    // Whole-cache cleanup is explicit, and honours protection.
    @Test
    fun wholeCacheCleanupIsExplicitAndRespectsProtection() {
        val allowed = planWholeCacheCleanup(cacheBytes = 4_096L, cacheFiles = 8, protected = emptySet())
        assertEquals(ResidueAction.CLEAR_OWN_CACHE, allowed.action)
        assertEquals(listOf(OWN_CACHE_ID), allowed.targets)
        assertEquals(4_096L, allowed.predictedBytes)

        val blocked = planWholeCacheCleanup(
            cacheBytes = 4_096L,
            cacheFiles = 8,
            protected = setOf(OWN_CACHE_ID),
        )
        assertEquals("protected cache must never be auto-reselected", ResiduePlan.EMPTY, blocked)
        assertFalse(blocked.hasExecutableTargets)
    }

    // 14 ------------------------------------------------------------------
    // Verification honesty: COMPLETE, PARTIAL, NO_CHANGE, UNKNOWN.
    @Test
    fun completeCleanupRequiresAnEmptyMeasuredCache() {
        val outcome = classifyCacheCleanup(
            before = CacheMeasurement.of(bytes = 5_000L, files = 3),
            after = CacheMeasurement.of(bytes = 0L, files = 0),
        )
        assertEquals(CleanupVerification.COMPLETE, outcome.verification)
        assertEquals(5_000L, outcome.reclaimedBytes)
        assertTrue(outcome.verifiedClean)
        assertEquals(OperationStatus.VERIFIED, statusFor(outcome))
    }

    @Test
    fun remainingFilesArePartialEvenWhenBytesReachedZero() {
        // Three zero-byte files remain: bytes == 0 but the cache is NOT empty.
        val outcome = classifyCacheCleanup(
            before = CacheMeasurement.of(bytes = 1_200L, files = 5),
            after = CacheMeasurement.of(bytes = 0L, files = 3),
        )
        assertEquals(CleanupVerification.PARTIAL, outcome.verification)
        assertFalse("zero bytes is not proof of absence", outcome.verifiedClean)
        assertEquals(OperationStatus.PARTIAL, statusFor(outcome))
    }

    @Test
    fun unchangedCacheReportsNoChange() {
        val same = CacheMeasurement.of(bytes = 700L, files = 2)
        val outcome = classifyCacheCleanup(before = same, after = same)
        assertEquals(CleanupVerification.NO_CHANGE, outcome.verification)
        assertEquals(0L, outcome.reclaimedBytes)
        assertEquals(OperationStatus.NO_CHANGE, statusFor(outcome))
    }

    @Test
    fun failedPostQueryIsUnknownNotSuccess() {
        val outcome = classifyCacheCleanup(
            before = CacheMeasurement.of(bytes = 9_000L, files = 4),
            after = CacheMeasurement.UNKNOWN,
        )
        assertEquals(CleanupVerification.UNKNOWN, outcome.verification)
        assertFalse(outcome.verifiedClean)
        assertEquals(OperationStatus.UNKNOWN, statusFor(outcome))
    }

    @Test
    fun alreadyEmptyCacheIsNoChangeNotACompletedDeletion() {
        // An empty cache before and after is not evidence of a successful delete.
        val empty = CacheMeasurement.of(bytes = 0L, files = 0)
        val outcome = classifyCacheCleanup(before = empty, after = empty)
        assertEquals(CleanupVerification.NO_CHANGE, outcome.verification)
        assertEquals(0L, outcome.reclaimedBytes)
        assertFalse(outcome.verifiedClean)
    }

    @Test
    fun cacheThatGrewWhileCleaningIsNoChangeNotPartial() {
        // The app wrote more than we removed: nothing was proven deleted.
        val outcome = classifyCacheCleanup(
            before = CacheMeasurement.of(bytes = 1_000L, files = 2),
            after = CacheMeasurement.of(bytes = 4_000L, files = 5),
        )
        assertEquals(CleanupVerification.NO_CHANGE, outcome.verification)
        assertEquals(0L, outcome.reclaimedBytes)
        assertFalse("a grown cache must never be reported as reclaimed bytes", outcome.verifiedClean)
    }

    @Test
    fun unmeasurablePreStateBlocksTheDestructivePass() {
        assertFalse(canExecuteMeasuredCleanup(CacheMeasurement.UNKNOWN))
        assertTrue(canExecuteMeasuredCleanup(CacheMeasurement.of(bytes = 1L, files = 1)))
    }

    // ---------------------------------------------------------------------
    // Duplicate preparation and stale consent are refused by the same rules
    // the ViewModel applies.
    // ---------------------------------------------------------------------

    @Test
    fun preparationIsRefusedWhileAnOperationIsAlreadyInFlight() {
        assertFalse(preparationAllowed(OperationStatus.PREPARING))
        assertFalse(preparationAllowed(OperationStatus.AWAITING_CONSENT))
        assertFalse(preparationAllowed(OperationStatus.EXECUTING))
    }

    @Test
    fun preparationIsAllowedFromEverySettledStatus() {
        assertTrue(preparationAllowed(OperationStatus.IDLE))
        assertTrue(preparationAllowed(OperationStatus.VERIFIED))
        assertTrue(preparationAllowed(OperationStatus.PARTIAL))
        assertTrue(preparationAllowed(OperationStatus.NO_CHANGE))
        assertTrue(preparationAllowed(OperationStatus.UNKNOWN))
        assertTrue(preparationAllowed(OperationStatus.FAILED))
        assertTrue(preparationAllowed(OperationStatus.CANCELLED))
    }

    @Test
    fun staleConsentCannotApproveAFreshOperation() {
        val live = "op-live"
        assertTrue(consentMatchesPending(live, "op-live"))
        assertFalse("an older operation id must not approve this one", consentMatchesPending(live, "op-stale"))
        assertFalse("a missing pending operation must approve nothing", consentMatchesPending(null, live))
        assertFalse("an empty tap must approve nothing", consentMatchesPending(live, ""))
    }

    // 15 ------------------------------------------------------------------
    // Selection guard: protected / unsupported / frozen are all refused.
    @Test
    fun selectionRefusesProtectedUnsupportedAndFrozenItems() {
        assertEquals(
            ResidueSelectionDecision.Refused.Protected,
            selectionDecision(OWN_CACHE_ID, setOf(OWN_CACHE_ID), emptySet(), 1_000L, OperationStatus.IDLE),
        )
        assertEquals(
            ResidueSelectionDecision.Refused.UnsupportedHere,
            selectionDecision(
                "content://media/external/images/9",
                emptySet(),
                emptySet(),
                1_000L,
                OperationStatus.IDLE,
            ),
        )
        assertEquals(
            ResidueSelectionDecision.Refused.OperationInProgress,
            selectionDecision(OWN_CACHE_ID, emptySet(), emptySet(), 1_000L, OperationStatus.AWAITING_CONSENT),
        )
        assertEquals(
            ResidueSelectionDecision.Refused.NothingToClean,
            selectionDecision(OWN_CACHE_ID, emptySet(), emptySet(), 0L, OperationStatus.IDLE),
        )
        assertEquals(
            ResidueSelectionDecision.Allowed(wasSelected = true),
            selectionDecision(OWN_CACHE_ID, emptySet(), setOf(OWN_CACHE_ID), 1_000L, OperationStatus.IDLE),
        )
    }

    // 16 ------------------------------------------------------------------
    // Unknown persisted action is rejected, not widened to a destructive default.
    @Test
    fun unknownActionWireValueIsRejected() {
        assertEquals(ResidueAction.CLEAR_OWN_CACHE, ResidueAction.fromWire("clear_own_cache"))
        assertEquals(ResidueAction.CLEANUP_SELECTED, ResidueAction.fromWire("cleanup_selected"))
        assertEquals(null, ResidueAction.fromWire("delete_everything"))
        assertEquals(null, ResidueAction.fromWire(""))
        assertEquals(null, ResidueAction.fromWire(null))
    }

    // 17 ------------------------------------------------------------------
    // Media rows must never be reported as executable in this surface.
    @Test
    fun mediaStoreHasNoExecutionAdapterHere() {
        assertFalse(ResidueTargetKind.MEDIA_STORE.executableHere)
        assertTrue(ResidueTargetKind.MEDIA_STORE.limitation.orEmpty().isNotBlank())
        assertTrue(ResidueTargetKind.APP_CACHE.executableHere)

        assertEquals(ResidueTargetKind.APP_CACHE, ResidueTargetKind.forItem(OWN_CACHE_ID))
        assertEquals(
            ResidueTargetKind.MEDIA_STORE,
            ResidueTargetKind.forItem("content://media/external/images/1"),
        )
    }

    // ---------------------------------------------------------------------
    // Source contracts for the two behaviours that need a real Context
    // ---------------------------------------------------------------------

    @Test
    fun residueScanSkipsMediaStoreInsteadOfQueryingThenMasking() {
        val source = source("DeviceReality.kt")
        assertTrue(
            "readDeviceFacts must take an includeMedia flag",
            source.contains("includeMedia: Boolean"),
        )
        assertTrue(
            "the media reader must be guarded by includeMedia, not called unconditionally",
            source.contains("if (includeMedia) readMedia(context) else MediaFacts()"),
        )
    }

    @Test
    fun residueScanNeverPublishesAFilteredSnapshotAsGlobalDeviceFacts() {
        val vm = source("ResidueSharedViewModel.kt")
        assertTrue(
            "the publish must be gated on MediaStore actually having been queried",
            vm.contains("if (includeMedia) {"),
        )
        // Gating on the permission flag is not equivalent: an excluded MediaStore
        // stage never asks for the permission, so that flag is false for a scan that
        // was merely narrowed - and true for reads the user never requested.
        assertFalse(
            "the publish must not be gated on the permission flag instead of the scope",
            vm.contains("if (facts.media.permissionGranted) {"),
        )
        assertFalse(
            "a residue-filtered snapshot must not be published wholesale",
            vm.contains("DeviceFactsCache.publish(facts.media.copy("),
        )
    }

    @Test
    fun residueScreensShareOneExplicitOwnerInsteadOfKeyOnlySharing() {
        val screens = source("ResidueScreens.kt")
        assertTrue(
            "the session owner must be an explicit composition local",
            screens.contains("internal val LocalResidueSessionOwner"),
        )
        assertTrue(
            "viewModel must be given that owner",
            screens.contains("viewModelStoreOwner = owner,"),
        )

        val activity = File(System.getProperty("user.dir")).absoluteFile
        val mainActivity = listOf(
            File(activity, "app/src/main/java/com/knoux/ai/MainActivity.kt"),
            File(activity, "src/main/java/com/knoux/ai/MainActivity.kt"),
        ).firstOrNull { it.isFile }?.readText().orEmpty()

        assertTrue(
            "the host must provide the owner around its navigation graph",
            mainActivity.contains("LocalResidueSessionOwner provides LocalViewModelStoreOwner.current"),
        )
    }

    private fun source(name: String): String {
        val workingDirectory = File(System.getProperty("user.dir")).absoluteFile
        val candidates = listOf(
            File(workingDirectory, "app/src/main/java/com/knoux/ai/ui/v2/$name"),
            File(workingDirectory, "src/main/java/com/knoux/ai/ui/v2/$name"),
        ).map { it.normalize() }
        val found = candidates.firstOrNull { it.isFile }
            ?: error("source file $name not found from $workingDirectory")
        return found.readText()
    }
}
