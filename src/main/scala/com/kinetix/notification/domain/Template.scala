package com.kinetix.notification.domain

enum Template(val wireName: String):
  case OrderPaid extends Template("ORDER_PAID")
  case OrderPacked extends Template("ORDER_PACKED")
  case CourierAssigned extends Template("COURIER_ASSIGNED")
  case OrderDelivered extends Template("ORDER_DELIVERED")
  case CourierOffer extends Template("COURIER_OFFER")
  case ReturnOpened extends Template("RETURN_OPENED")
  case LiabilityStatement extends Template("LIABILITY_STATEMENT")
