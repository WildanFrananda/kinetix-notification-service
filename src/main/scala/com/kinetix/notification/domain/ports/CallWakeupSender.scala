package com.kinetix.notification.domain.ports

import com.kinetix.notification.domain.{CallWakeup, DeviceToken, NotificationError}

trait CallWakeupSender[F[_]]:
  def sendCallWakeup(
    token: DeviceToken,
    wakeup: CallWakeup
  ): F[Either[NotificationError, Unit]]
