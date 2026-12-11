package org.odin.chatbridge.transfer

enum class TransferState {
    IDLE,
    CAPTURED,
    REVIEWED,
    DESTINATION_CONFIRMED,
    READY_TO_PASTE,
    AWAITING_USER_SEND,
    VERIFYING,
    VERIFIED,
    FAILED,
    UNCERTAIN
}

enum class TransferDirection {
    PHONE_TO_TABLET,
    TABLET_TO_PHONE
}

data class TransferSnapshot(
    val state: TransferState = TransferState.IDLE,
    val direction: TransferDirection? = null,
    val payload: String? = null,
    val destinationLabel: String? = null,
    val failureReason: String? = null
)

sealed class TransferResult {
    data class Success(val snapshot: TransferSnapshot) : TransferResult()
    data class Rejected(val reason: String, val snapshot: TransferSnapshot) : TransferResult()
}
