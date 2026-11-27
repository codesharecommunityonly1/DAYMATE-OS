package com.daymate.core

/** Receipt validity window used by the canonical in-memory authority. */
const val DEFAULT_RECEIPT_MAX_AGE_MILLIS: Long = 60_000L

/**
 * Single trust boundary for validation receipts.
 *
 * A receipt is issued only by the canonical core after validation. Dispatch
 * consumes it exactly once and binds it to the same typed action.
 */
interface ValidationReceiptAuthority {
    fun issue(action: DaymateAction, nowMillis: Long): ValidationReceipt

    /** Explicit expiry override; implementations may ignore it if policy forbids it. */
    fun issue(action: DaymateAction, nowMillis: Long, maxAgeMillis: Long): ValidationReceipt = issue(action, nowMillis)

    fun consume(receipt: ValidationReceipt, action: DaymateAction, nowMillis: Long): Boolean

    /**
     * Identifier-only consumption used by platform adapters that hold a plan
     * rather than the full typed action. Implementations must still verify the
     * issued record, expiry and one-time use. The default denies all callers.
     */
    fun consume(receipt: ValidationReceipt, requestId: String, actionTypeId: String, nowMillis: Long): Boolean = false

    fun find(receiptId: String): IssuedReceiptRecord?

    fun expire(nowMillis: Long): List<String>
}

/** Default authority used outside the canonical core; it never trusts a receipt. */
object DenyAllValidationReceiptAuthority : ValidationReceiptAuthority {
    override fun issue(action: DaymateAction, nowMillis: Long): ValidationReceipt =
        throw IllegalStateException("validation receipts can only be issued by the canonical core")

    override fun consume(receipt: ValidationReceipt, action: DaymateAction, nowMillis: Long): Boolean = false

    override fun consume(
        receipt: ValidationReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean = false

    override fun find(receiptId: String): IssuedReceiptRecord? = null

    override fun expire(nowMillis: Long): List<String> = emptyList()
}

/** An issued receipt and the exact action it was issued for. */
data class IssuedReceiptRecord(
    val receipt: ValidationReceipt,
    val action: DaymateAction,
    val consumed: Boolean,
)

/** In-memory authority owned by the canonical core. No caller-supplied receipt is trusted. */
class InMemoryValidationReceiptAuthority(
    private val defaultMaxAgeMillis: Long = DEFAULT_RECEIPT_MAX_AGE_MILLIS,
) : ValidationReceiptAuthority {
    private var sequence = 0L
    private val records = LinkedHashMap<String, IssuedReceiptRecord>()

    init {
        require(defaultMaxAgeMillis > 0L) { "receipt max age must be positive" }
    }

    override fun issue(action: DaymateAction, nowMillis: Long): ValidationReceipt =
        issue(action, nowMillis, defaultMaxAgeMillis)

    override fun issue(
        action: DaymateAction,
        nowMillis: Long,
        maxAgeMillis: Long,
    ): ValidationReceipt {
        require(maxAgeMillis > 0L) { "receipt max age must be positive" }
        sequence++
        val receipt = ValidationReceipt(
            requestId = action.requestId,
            actionTypeId = action.typeId,
            issuedAtMillis = nowMillis,
            receiptId = "receipt-$sequence",
            issuerId = "daymate.core",
            expiresAtMillis = nowMillis + maxAgeMillis,
        )
        records[receipt.receiptId] = IssuedReceiptRecord(receipt, action, false)
        return receipt
    }

    override fun consume(receipt: ValidationReceipt, action: DaymateAction, nowMillis: Long): Boolean {
        val record = records[receipt.receiptId] ?: return false
        if (record.consumed) return false
        if (nowMillis > record.receipt.expiresAtMillis) {
            records[receipt.receiptId] = record.copy(consumed = true)
            return false
        }
        val accepted = record.receipt == receipt && record.action == action
        if (!accepted) return false
        records[receipt.receiptId] = record.copy(consumed = true)
        return true
    }

    override fun consume(
        receipt: ValidationReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean {
        val record = records[receipt.receiptId] ?: return false
        if (record.consumed) return false
        if (nowMillis > record.receipt.expiresAtMillis) {
            records[receipt.receiptId] = record.copy(consumed = true)
            return false
        }
        val accepted = record.receipt == receipt &&
            record.action.requestId == requestId &&
            record.action.typeId == actionTypeId &&
            receipt.requestId == requestId &&
            receipt.actionTypeId == actionTypeId
        if (!accepted) return false
        records[receipt.receiptId] = record.copy(consumed = true)
        return true
    }

    override fun find(receiptId: String): IssuedReceiptRecord? = records[receiptId]

    override fun expire(nowMillis: Long): List<String> {
        val expired = records.filterValues { !it.consumed && nowMillis > it.receipt.expiresAtMillis }
            .keys
            .toList()
        expired.forEach { id -> records[id] = requireNotNull(records[id]).copy(consumed = true) }
        return expired
    }

    fun issuedCount(): Int = records.size

    fun unconsumedCount(): Int = records.values.count { !it.consumed }
}

/** Result of a confirmation issuance request. */
sealed class ConfirmationIssue {
    data class Issued(val confirmation: UserConfirmation) : ConfirmationIssue()
    data class Rejected(val error: ActionError) : ConfirmationIssue()
}

/** Result of consuming or cancelling an issued confirmation. */
sealed class ConfirmationConsumption {
    data class Accepted(val receipt: ValidationReceipt) : ConfirmationConsumption()
    data class Rejected(val error: ActionError) : ConfirmationConsumption()
}

/** A confirmation record bound to one request, action, requester and receipt. */
data class IssuedConfirmationRecord(
    val confirmation: UserConfirmation,
    val receipt: ValidationReceipt,
    val action: DaymateAction,
    val consumed: Boolean,
)

/** Single trust boundary for confirmations. */
interface ConfirmationAuthority {
    fun issue(
        action: DaymateAction,
        receipt: ValidationReceipt,
        nowMillis: Long,
        timeoutMillis: Long,
    ): ConfirmationIssue

    fun consume(
        token: String,
        action: DaymateAction,
        receipt: ValidationReceipt,
        response: ConfirmationResponse,
        nowMillis: Long,
    ): ConfirmationConsumption

    fun cancel(token: String, requester: Requester, nowMillis: Long): ConfirmationConsumption

    fun find(token: String): IssuedConfirmationRecord?

    fun tokens(): Set<String>

    fun expire(nowMillis: Long): List<String>
}

/** Default authority used outside the canonical core; it denies every operation. */
object DenyAllConfirmationAuthority : ConfirmationAuthority {
    private val denied = ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation authority is unavailable")

    override fun issue(
        action: DaymateAction,
        receipt: ValidationReceipt,
        nowMillis: Long,
        timeoutMillis: Long,
    ): ConfirmationIssue = ConfirmationIssue.Rejected(denied)

    override fun consume(
        token: String,
        action: DaymateAction,
        receipt: ValidationReceipt,
        response: ConfirmationResponse,
        nowMillis: Long,
    ): ConfirmationConsumption = ConfirmationConsumption.Rejected(denied)

    override fun cancel(token: String, requester: Requester, nowMillis: Long): ConfirmationConsumption =
        ConfirmationConsumption.Rejected(denied)

    override fun find(token: String): IssuedConfirmationRecord? = null

    override fun tokens(): Set<String> = emptySet()

    override fun expire(nowMillis: Long): List<String> = emptyList()
}

/**
 * In-memory confirmation ledger. Tokens are correlation identifiers, not
 * secrets, but they are accepted only when this authority issued them.
 */
class InMemoryConfirmationAuthority(
    private val tokenGenerator: ConfirmationTokenGenerator,
) : ConfirmationAuthority {
    private var sequence = 0L
    private val records = LinkedHashMap<String, IssuedConfirmationRecord>()

    override fun issue(
        action: DaymateAction,
        receipt: ValidationReceipt,
        nowMillis: Long,
        timeoutMillis: Long,
    ): ConfirmationIssue {
        if (timeoutMillis <= 0L) {
            return ConfirmationIssue.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation timeout is invalid"),
            )
        }
        sequence++
        val token = tokenGenerator.next(action.requestId, sequence)
        if (token.isBlank() || records.containsKey(token)) {
            return ConfirmationIssue.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation token is unavailable"),
            )
        }
        val confirmation = UserConfirmation(
            token = token,
            actionRequestId = action.requestId,
            actionType = action.typeId,
            prompt = "Allow DAYMATE to perform the requested action?",
            createdAtMillis = nowMillis,
            expiresAtMillis = nowMillis + timeoutMillis,
        )
        records[token] = IssuedConfirmationRecord(confirmation, receipt, action, false)
        return ConfirmationIssue.Issued(confirmation)
    }

    override fun consume(
        token: String,
        action: DaymateAction,
        receipt: ValidationReceipt,
        response: ConfirmationResponse,
        nowMillis: Long,
    ): ConfirmationConsumption {
        val record = records[token]
            ?: return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation token is not pending"),
            )
        if (record.consumed) {
            return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation token was already used"),
            )
        }
        if (nowMillis > record.confirmation.expiresAtMillis) {
            records[token] = record.copy(consumed = true)
            return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.EXPIRED_CONFIRMATION, "confirmation token has expired"),
            )
        }
        if (response.token != token ||
            record.action != action ||
            record.receipt != receipt ||
            record.confirmation.actionRequestId != action.requestId ||
            record.confirmation.actionType != action.typeId
        ) {
            return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation does not match its request"),
            )
        }
        records[token] = record.copy(consumed = true)
        return ConfirmationConsumption.Accepted(record.receipt)
    }

    override fun cancel(token: String, requester: Requester, nowMillis: Long): ConfirmationConsumption {
        val record = records[token]
            ?: return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation token is not pending"),
            )
        if (record.consumed || nowMillis > record.confirmation.expiresAtMillis) {
            return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.EXPIRED_CONFIRMATION, "confirmation token has expired"),
            )
        }
        if (record.action.requester != requester) {
            return ConfirmationConsumption.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMER, "requester cannot cancel this confirmation"),
            )
        }
        records[token] = record.copy(consumed = true)
        return ConfirmationConsumption.Accepted(record.receipt)
    }

    override fun find(token: String): IssuedConfirmationRecord? = records[token]?.takeUnless { it.consumed }

    override fun tokens(): Set<String> = records.filterValues { !it.consumed }.keys.toSet()

    override fun expire(nowMillis: Long): List<String> {
        val expired = records.filterValues { record -> !record.consumed && nowMillis > record.confirmation.expiresAtMillis }
            .keys
            .toList()
        expired.forEach { token -> records[token] = requireNotNull(records[token]).copy(consumed = true) }
        return expired
    }
}
