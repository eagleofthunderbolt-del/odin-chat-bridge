package org.odin.chatbridge.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.odin.chatbridge.capture.DraftTargetPolicy

class TransferCoordinatorTest {
    @Test fun completesUserApprovedTransfer() {
        val coordinator = TransferCoordinator()
        coordinator.capture(TransferDirection.PHONE_TO_TABLET, "hello")
        coordinator.review("hello, reviewed")
        coordinator.confirmDestination("ChatGPT chat on tablet", true)
        coordinator.preparePaste(destinationStillMatches = true, composerIsSafe = true)
        coordinator.pasteCompleted()
        coordinator.beginVerification(userConfirmedSend = true)
        val result = coordinator.markVerified(destinationMessageVisible = true)
        assertTrue(result is TransferResult.Success)
        assertEquals(TransferState.VERIFIED, coordinator.snapshot.state)
        assertEquals("hello, reviewed", coordinator.snapshot.payload)
    }

    @Test fun rejectsUnverifiedDestination() {
        val coordinator = reviewedTransfer()
        val result = coordinator.confirmDestination("Maybe this chat", identityVerified = false)
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.REVIEWED, coordinator.snapshot.state)
    }

    @Test fun rejectsBlankDestinationLabel() {
        val coordinator = reviewedTransfer()
        val result = coordinator.confirmDestination("   ", identityVerified = true)
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.REVIEWED, coordinator.snapshot.state)
    }

    @Test fun rejectsChangedDestinationAndDoesNotPaste() {
        val coordinator = destinationConfirmedTransfer()
        val result = coordinator.preparePaste(destinationStillMatches = false, composerIsSafe = true)
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.DESTINATION_CONFIRMED, coordinator.snapshot.state)
    }

    @Test fun rejectsUnsafeComposerToPreserveDrafts() {
        val coordinator = destinationConfirmedTransfer()
        val result = coordinator.preparePaste(destinationStillMatches = true, composerIsSafe = false)
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.DESTINATION_CONFIRMED, coordinator.snapshot.state)
    }

    @Test fun cannotSendWithoutExplicitUserConfirmation() {
        val coordinator = readyToSendTransfer()
        coordinator.pasteCompleted()
        val result = coordinator.beginVerification(userConfirmedSend = false)
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.AWAITING_USER_SEND, coordinator.snapshot.state)
    }

    @Test fun uncertainDeliveryBlocksNewTransferUntilResolved() {
        val coordinator = readyToSendTransfer()
        coordinator.pasteCompleted()
        coordinator.beginVerification(userConfirmedSend = true)
        coordinator.markUncertain("Could not see sent message")
        val result = coordinator.capture(TransferDirection.TABLET_TO_PHONE, "second")
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.UNCERTAIN, coordinator.snapshot.state)
    }

    @Test fun failedTransferCanBeRestarted() {
        val coordinator = TransferCoordinator()
        coordinator.capture(TransferDirection.PHONE_TO_TABLET, "first")
        coordinator.markFailed("user cancelled")
        val result = coordinator.capture(TransferDirection.TABLET_TO_PHONE, "second")
        assertTrue(result is TransferResult.Success)
        assertEquals(TransferState.CAPTURED, coordinator.snapshot.state)
        assertEquals("second", coordinator.snapshot.payload)
    }

    @Test fun uncertainTransferRequiresExplicitResolutionBeforeRestart() {
        val coordinator = TransferCoordinator()
        coordinator.capture(TransferDirection.PHONE_TO_TABLET, "first")
        coordinator.markUncertain("send outcome unknown")
        assertTrue(coordinator.capture(TransferDirection.TABLET_TO_PHONE, "second") is TransferResult.Rejected)
        assertTrue(coordinator.resetAfterReviewOfOutcome() is TransferResult.Success)
        assertTrue(coordinator.capture(TransferDirection.TABLET_TO_PHONE, "second") is TransferResult.Success)
    }

    @Test fun emptyCaptureIsRejected() {
        val coordinator = TransferCoordinator()
        val result = coordinator.capture(TransferDirection.PHONE_TO_TABLET, "  ")
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.IDLE, coordinator.snapshot.state)
    }

    @Test fun emptyReviewIsRejectedWithoutChangingCapturedPayload() {
        val coordinator = TransferCoordinator()
        coordinator.capture(TransferDirection.PHONE_TO_TABLET, "original")
        val result = coordinator.review("   ")
        assertTrue(result is TransferResult.Rejected)
        assertEquals(TransferState.CAPTURED, coordinator.snapshot.state)
        assertEquals("original", coordinator.snapshot.payload)
    }

    @Test fun insertsOnlyIntoFocusedEnabledVisibleEmptyChatGptComposer() {
        assertTrue(DraftTargetPolicy.canInsert(true, true, true, true, true, true))
    }

    @Test fun rejectsNonChatGptWindow() {
        assertTrue(!DraftTargetPolicy.canInsert(false, true, true, true, true, true))
    }

    @Test fun rejectsUnfocusedComposer() {
        assertTrue(!DraftTargetPolicy.canInsert(true, false, true, true, true, true))
    }

    @Test fun rejectsNonEditableTarget() {
        assertTrue(!DraftTargetPolicy.canInsert(true, true, false, true, true, true))
    }

    @Test fun rejectsComposerContainingExistingDraft() {
        assertTrue(!DraftTargetPolicy.canInsert(true, true, true, false, true, true))
    }

    @Test fun rejectsDisabledOrInvisibleTarget() {
        assertTrue(!DraftTargetPolicy.canInsert(true, true, true, true, false, true))
        assertTrue(!DraftTargetPolicy.canInsert(true, true, true, true, true, false))
    }

    private fun reviewedTransfer(): TransferCoordinator {
        val coordinator = TransferCoordinator()
        coordinator.capture(TransferDirection.PHONE_TO_TABLET, "hello")
        coordinator.review("hello")
        return coordinator
    }

    private fun destinationConfirmedTransfer(): TransferCoordinator {
        val coordinator = reviewedTransfer()
        coordinator.confirmDestination("ChatGPT tablet chat", true)
        return coordinator
    }

    private fun readyToSendTransfer(): TransferCoordinator {
        val coordinator = destinationConfirmedTransfer()
        coordinator.preparePaste(destinationStillMatches = true, composerIsSafe = true)
        return coordinator
    }
}
