package com.kinetix.notification.application

import cats.effect.IO

import com.kinetix.notification.BoundedSuite
import com.kinetix.notification.domain.*
import com.kinetix.notification.fakes.*

class SendCallWakeupSuite extends BoundedSuite:
  private val limit: DeviceLimit = DeviceLimit.fromInt(10).get
  private val caller: PrincipalId = PrincipalId.fromString("11111111-2222-4333-8444-555555555555").get
  private val recipient: PrincipalId = PrincipalId.fromString("22222222-3333-4444-8555-666666666666").get
  private val tokenA: DeviceToken = DeviceToken.fromString("android-token-a").get
  private val tokenB: DeviceToken = DeviceToken.fromString("android-token-b").get

  private def incoming(expiresOffsetSeconds: Long): CallWakeup =
    CallWakeup(
      recipient = recipient,
      kind = CallWakeupKind.Incoming,
      callId = "call-1",
      conversationId = "conv-1",
      orderNumber = "ORD-20261223-0001",
      caller = caller,
      expiresAt = Fixtures.at.plusSeconds(expiresOffsetSeconds)
    )

  test("delivers high-priority wakeup to every registered device and forgets dead tokens") {
    val deadToken = NotificationError.AddressGone(Channel.Push, "UNREGISTERED")

    for
      devices <- FakeDeviceRegistry.empty
      _ <- devices.register(recipient, tokenA, DevicePlatform.Android, limit)
      _ <- devices.register(recipient, tokenB, DevicePlatform.Android, limit)
      sender <- FakeCallWakeupSender.answering(List(Right(()), Left(deadToken)))
      useCase = SendCallWakeup[IO](devices, sender, FixedTime(Fixtures.at))
      outcome <- useCase(incoming(35L))
      remaining <- devices.tokensFor(recipient)
      sent <- sender.sent.get
    yield
      assertEquals(outcome, Right(1))
      assertEquals(sent.size, 2)
      assertEquals(remaining, Right(List(sent.head._1)))
  }

  test("rejects an already-expired wakeup without sending any push") {
    for
      devices <- FakeDeviceRegistry.empty
      _ <- devices.register(recipient, tokenA, DevicePlatform.Android, limit)
      sender <- FakeCallWakeupSender.working
      useCase = SendCallWakeup[IO](devices, sender, FixedTime(Fixtures.at))
      outcome <- useCase(incoming(0L))
      sent <- sender.sent.get
    yield
      assertEquals(outcome, Left(CallWakeupFailure.Expired))
      assertEquals(sent, Nil)
  }

  test("returns zero delivered devices when recipient has no registered handsets") {
    for
      devices <- FakeDeviceRegistry.empty
      sender <- FakeCallWakeupSender.working
      useCase = SendCallWakeup[IO](devices, sender, FixedTime(Fixtures.at))
      outcome <- useCase(incoming(35L))
    yield assertEquals(outcome, Right(0))
  }
