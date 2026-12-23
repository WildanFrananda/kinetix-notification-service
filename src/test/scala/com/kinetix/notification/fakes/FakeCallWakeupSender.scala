package com.kinetix.notification.fakes

import cats.effect.{IO, Ref}
import cats.syntax.all.*

import com.kinetix.notification.domain.{CallWakeup, DeviceToken, NotificationError}
import com.kinetix.notification.domain.ports.CallWakeupSender

final class FakeCallWakeupSender(
  answers: Ref[IO, List[Either[NotificationError, Unit]]],
  val sent: Ref[IO, List[(DeviceToken, CallWakeup)]]
) extends CallWakeupSender[IO]:
  def sendCallWakeup(
    token: DeviceToken,
    wakeup: CallWakeup
  ): IO[Either[NotificationError, Unit]] =
    for
      _ <- sent.update(_ :+ (token, wakeup))
      answer <- answers.modify(remaining => (remaining.drop(1), remaining.headOption))
    yield answer.getOrElse(().asRight)

object FakeCallWakeupSender:
  def working: IO[FakeCallWakeupSender] = answering(Nil)

  def answering(answers: List[Either[NotificationError, Unit]]): IO[FakeCallWakeupSender] =
    for
      queue <- Ref.of[IO, List[Either[NotificationError, Unit]]](answers)
      sent <- Ref.of[IO, List[(DeviceToken, CallWakeup)]](Nil)
    yield FakeCallWakeupSender(queue, sent)
