package org.odin.chatbridge.transfer

/**
 * Deterministic, in-memory transfer state machine.
 *
 * It deliberately has no Android, network, or Accessibility dependencies.
 * A new transfer starts only from IDLE, VERIFIED, or FAILED. UNCERTAIN must be
 * resolved explicitly before another transfer can begin.
 */
class TransferCoordinator {
    var snapshot: TransferSnapshot = TransferSnapshot()
        private set

    fun capture(direction: TransferDirection, visibleText: String): TransferResult {
        if (!canStart()) return reject("A previous transfer must be reset or resolved first.")
        if (visibleText.isBlank()) return reject("Nothing was captured.")
        snapshot = TransferSnapshot(
            state = TransferState.CAPTURED,
            direction = direction,
            payload = visibleText
        )
        return success()
    }

    fun review(approvedText: String): TransferResult {
        if (snapshot.state != TransferState.CAPTURED) return reject("Review requires a captured transfer.")
        if (approvedText.isBlank()) return reject("The reviewed message cannot be empty.")
        snapshot = snapshot.copy(state = TransferState.REVIEWED, payload = approvedText)
        return success()
    }

    fun confirmDestination(label: String, identityVerified: Boolean): TransferResult {
        if (snapshot.state != TransferState.REVIEWED) return reject("Review the content before choosing a destination.")
        if (!identityVerified || label.isBlank()) return reject("Destination identity is not verified.")
        snapshot = snapshot.copy(
            state = TransferState.DESTINATION_CONFIRMED,
            destinationLabel = label.trim()
        )
        return success()
    }

    fun preparePaste(destinationStillMatches: Boolean, composerIsSafe: Boolean): TransferResult {
        if (snapshot.state != TransferState.DESTINATION_CONFIRMED) {
            return reject("A confirmed destination is required.")
        }
        if (!destinationStillMatches) return reject("Destination changed or could not be verified.")
        if (!composerIsSafe) return reject("Composer contains a draft or cannot be safely edited.")
        snapshot = snapshot.copy(state = TransferState.READY_TO_PASTE)
        return success()
    }

    fun pasteCompleted(): TransferResult {
        if (snapshot.state != TransferState.READY_TO_PASTE) return reject("Transfer is not ready to paste.")
        snapshot = snapshot.copy(state = TransferState.AWAITING_USER_SEND)
        return success()
    }

    fun beginVerification(userConfirmedSend: Boolean): TransferResult {
        if (snapshot.state != TransferState.AWAITING_USER_SEND) {
            return reject("The transfer is not awaiting user confirmation.")
        }
        if (!userConfirmedSend) return reject("Only the user can authorize sending.")
        snapshot = snapshot.copy(state = TransferState.VERIFYING)
        return success()
    }

    fun markVerified(destinationMessageVisible: Boolean): TransferResult {
        if (snapshot.state != TransferState.VERIFYING) return reject("Verification has not started.")
        if (!destinationMessageVisible) return markUncertain("Delivery could not be confirmed.")
        snapshot = snapshot.copy(state = TransferState.VERIFIED)
        return success()
    }

    fun markFailed(reason: String): TransferResult {
        if (snapshot.state in setOf(TransferState.IDLE, TransferState.VERIFIED, TransferState.FAILED)) {
            return reject("There is no active transfer to fail.")
        }
        snapshot = snapshot.copy(
            state = TransferState.FAILED,
            failureReason = reason.ifBlank { "Transfer failed." }
        )
        return success()
    }

    fun markUncertain(reason: String): TransferResult {
        if (snapshot.state in setOf(TransferState.IDLE, TransferState.VERIFIED, TransferState.FAILED)) {
            return reject("There is no active transfer to mark uncertain.")
        }
        snapshot = snapshot.copy(
            state = TransferState.UNCERTAIN,
            failureReason = reason.ifBlank { "Transfer outcome is uncertain." }
        )
        return success()
    }

    fun resetAfterReviewOfOutcome(): TransferResult {
        if (snapshot.state !in setOf(TransferState.VERIFIED, TransferState.FAILED, TransferState.UNCERTAIN)) {
            return reject("An active transfer cannot be discarded.")
        }
        snapshot = TransferSnapshot()
        return success()
    }

    private fun canStart(): Boolean =
        snapshot.state in setOf(TransferState.IDLE, TransferState.VERIFIED, TransferState.FAILED)

    private fun success() = TransferResult.Success(snapshot)

    private fun reject(reason: String) = TransferResult.Rejected(reason, snapshot)
}
