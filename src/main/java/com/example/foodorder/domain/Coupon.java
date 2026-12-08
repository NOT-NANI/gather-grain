package com.example.foodorder.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

public record Coupon(String code, Type type, BigDecimal value, BigDecimal minSubtotal) {
  public Coupon {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Coupon code must not be blank.");
    }
    code = code.trim().toUpperCase(Locale.ROOT);
    Objects.requireNonNull(type, "type must not be null");
    Objects.requireNonNull(value, "value must not be null");
    Objects.requireNonNull(minSubtotal, "minSubtotal must not be null");
    if (value.signum() <= 0 || minSubtotal.signum() < 0) {
      throw new IllegalArgumentException("Coupon value and minimum subtotal are invalid.");
    }
    if (type == Type.PERCENT && value.compareTo(new BigDecimal("100")) > 0) {
      throw new IllegalArgumentException("Percentage coupon value must not exceed 100.");
    }
    value = value.setScale(2, RoundingMode.HALF_UP);
    minSubtotal = minSubtotal.setScale(2, RoundingMode.HALF_UP);
  }

  public enum Type {
    PERCENT,
    FLAT
  }
}
