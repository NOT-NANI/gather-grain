package com.example.foodorder.domain;

import java.time.Instant;

public record OrderLiveStatus(
    String orderNumber,
    OrderStatus status,
    String label,
    String description,
    int stepIndex,
    int totalSteps,
    int progressPercent,
    int estimatedMinutesRemaining,
    Instant updatedAt,
    boolean completed) {

  public static OrderLiveStatus from(
      String orderNumber, OrderStatus status, int estimatedMinutesRemaining, Instant updatedAt) {
    return new OrderLiveStatus(
        orderNumber,
        status,
        status.label(),
        status.description(),
        status.stepIndex(),
        OrderStatus.values().length,
        status.progressPercent(),
        Math.max(0, estimatedMinutesRemaining),
        updatedAt,
        status == OrderStatus.COMPLETED || status == OrderStatus.READY_FOR_PICKUP);
  }
}
