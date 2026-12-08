package com.example.foodorder.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record CartItem(int itemId, String name, BigDecimal unitPrice, int quantity)
    implements Serializable {
  private static final long serialVersionUID = 1L;

  public CartItem {
    if (itemId <= 0) {
      throw new IllegalArgumentException("Cart item ID must be positive.");
    }
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Cart item name must not be blank.");
    }
    Objects.requireNonNull(unitPrice, "unitPrice must not be null");
    if (unitPrice.signum() < 0) {
      throw new IllegalArgumentException("Cart item price must not be negative.");
    }
    if (quantity < 1) {
      throw new IllegalArgumentException("Cart item quantity must be positive.");
    }
    unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
  }

  public BigDecimal getLineTotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
  }
}
