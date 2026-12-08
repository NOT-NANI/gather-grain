package com.example.foodorder.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public record BillBreakdown(
    BigDecimal subtotal,
    BigDecimal discount,
    BigDecimal taxableAmount,
    BigDecimal tax,
    BigDecimal total) {
  public BillBreakdown {
    subtotal = money(subtotal, "subtotal");
    discount = money(discount, "discount");
    taxableAmount = money(taxableAmount, "taxableAmount");
    tax = money(tax, "tax");
    total = money(total, "total");
    if (discount.compareTo(subtotal) > 0
        || taxableAmount.compareTo(subtotal.subtract(discount)) != 0
        || total.compareTo(taxableAmount.add(tax)) != 0) {
      throw new IllegalArgumentException("Bill amounts do not reconcile.");
    }
  }

  private static BigDecimal money(BigDecimal amount, String name) {
    Objects.requireNonNull(amount, name + " must not be null");
    if (amount.signum() < 0) {
      throw new IllegalArgumentException(name + " must not be negative.");
    }
    return amount.setScale(2, RoundingMode.HALF_UP);
  }
}
