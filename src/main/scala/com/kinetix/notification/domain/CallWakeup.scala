package com.kinetix.notification.domain

import java.time.Instant

enum CallWakeupKind(val wireName: String):
  case Incoming extends CallWakeupKind("CALL_INCOMING")
  case Cancelled extends CallWakeupKind("CALL_CANCELLED")

final case class CallWakeup(
  recipient: PrincipalId,
  kind: CallWakeupKind,
  callId: String,
  conversationId: String,
  orderNumber: String,
  caller: PrincipalId,
  expiresAt: Instant
)

enum CallWakeupFailure:
  case Invalid(message: String)
  case Expired
  case StoreUnavailable(error: NotificationError)

object CallWakeup:
  private val MaxIdentifierLength: Int = 64

  def create(
    recipientRaw: String,
    kind: Option[CallWakeupKind],
    callIdRaw: String,
    conversationIdRaw: String,
    orderNumberRaw: String,
    callerRaw: String,
    expiresAtMs: Long
  ): Either[String, CallWakeup] =
    for
      recipient <- PrincipalId
        .fromString(recipientRaw)
        .toRight("recipient_principal_id is required")
      resolvedKind <- kind.toRight("kind must be INCOMING or CANCELLED")
      callId <- identifier("call_id", callIdRaw)
      conversationId <- identifier("conversation_id", conversationIdRaw)
      orderNumber <- identifier("order_number", orderNumberRaw)
      caller <- PrincipalId
        .fromString(callerRaw)
        .toRight("caller_principal_id is required")
      _ <- Either.cond(
        recipient != caller,
        (),
        "caller and recipient cannot be identical"
      )
      _ <- Either.cond(
        expiresAtMs > 0L,
        (),
        "expires_at_ms must be a positive epoch millisecond timestamp"
      )
    yield CallWakeup(
      recipient = recipient,
      kind = resolvedKind,
      callId = callId,
      conversationId = conversationId,
      orderNumber = orderNumber,
      caller = caller,
      expiresAt = Instant.ofEpochMilli(expiresAtMs)
    )

  private def identifier(field: String, raw: String): Either[String, String] =
    val trimmed = raw.trim
    val valid =
      trimmed.nonEmpty &&
        trimmed.length <= MaxIdentifierLength &&
        trimmed.forall(c => c >= 0x20 && c <= 0x7e)
    Either.cond(
      valid,
      trimmed,
      s"$field must be 1 to $MaxIdentifierLength printable ASCII characters"
    )
