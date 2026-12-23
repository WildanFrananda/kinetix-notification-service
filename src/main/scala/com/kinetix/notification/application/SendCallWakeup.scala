package com.kinetix.notification.application

import cats.Monad
import cats.syntax.all.*

import com.kinetix.notification.domain.{CallWakeup, CallWakeupFailure, DeviceToken, NotificationError}
import com.kinetix.notification.domain.ports.{CallWakeupSender, DeviceRegistry, TimeSource}

final class SendCallWakeup[F[_]: Monad](
  devices: DeviceRegistry[F],
  sender: CallWakeupSender[F],
  time: TimeSource[F]
):
  def apply(wakeup: CallWakeup): F[Either[CallWakeupFailure, Int]] =
    time.now.flatMap: now =>
      if !wakeup.expiresAt.isAfter(now) then Monad[F].pure(Left(CallWakeupFailure.Expired))
      else
        devices.tokensFor(wakeup.recipient).flatMap:
          case Left(error)   => Monad[F].pure(Left(CallWakeupFailure.StoreUnavailable(error)))
          case Right(Nil)    => Monad[F].pure(Right(0))
          case Right(tokens) => deliverAll(tokens, wakeup).map(Right(_))

  private def deliverAll(tokens: List[DeviceToken], wakeup: CallWakeup): F[Int] =
    tokens.foldLeftM(0): (delivered, token) =>
      sender.sendCallWakeup(token, wakeup).flatMap:
        case Right(_) =>
          Monad[F].pure(delivered + 1)
        case Left(NotificationError.AddressGone(_, _)) =>
          devices.forget(token).as(delivered)
        case Left(_) =>
          Monad[F].pure(delivered)
