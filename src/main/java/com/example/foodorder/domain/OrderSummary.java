package com.example.foodorder.domain;

import java.time.Instant;
import java.util.*;

public record OrderSummary(
    String orderNumber,
    List<CartItem> items,
    BillBreakdown bill,
    String couponCode,
    Instant createdAt) {
  public OrderSummary {
    if (orderNumber == null || orderNumber.isBlank()) {
      throw new IllegalArgumentException("Order number must not be blank.");
    }
    items = List.copyOf(items);
    if (items.isEmpty()) {
      throw new IllegalArgumentException("An order must contain at least one item.");
    }
    Objects.requireNonNull(bill, "bill must not be null");
    Objects.requireNonNull(createdAt, "createdAt must not be null");
  }
}
