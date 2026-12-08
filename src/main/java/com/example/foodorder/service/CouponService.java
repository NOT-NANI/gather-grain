package com.example.foodorder.service;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.Coupon;
import com.example.foodorder.exception.InvalidCouponException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class CouponService {
  private final Map<String, Coupon> coupons;

  public CouponService(AppProperties properties) {
    Objects.requireNonNull(properties, "properties must not be null");
    Map<String, Coupon> configuredCoupons = new LinkedHashMap<>();
    properties.getCoupons().forEach(
        (rawCode, definition) -> {
          String code = normalize(rawCode);
          if (code.isEmpty() || definition == null) {
            throw new IllegalStateException("Coupon configuration contains an empty entry.");
          }
          Coupon coupon;
          try {
            coupon =
                new Coupon(
                    code,
                    Coupon.Type.valueOf(definition.getType().toUpperCase(Locale.ROOT)),
                    definition.getValue(),
                    definition.getMinSubtotal());
          } catch (RuntimeException exception) {
            throw new IllegalStateException("Invalid configuration for coupon " + code + ".", exception);
          }
          if (configuredCoupons.putIfAbsent(code, coupon) != null) {
            throw new IllegalStateException("Coupon codes must be unique, ignoring case: " + code);
          }
        });
    coupons = Map.copyOf(configuredCoupons);
  }

  /**
   * Validates a configured code and its minimum subtotal. @throws InvalidCouponException for
   * unknown or ineligible codes.
   */
  public Coupon validate(String raw, BigDecimal subtotal) {
    String code = normalize(raw);
    Coupon coupon = coupons.get(code);
    if (coupon == null) {
      throw new InvalidCouponException("Coupon code is not valid.");
    }
    Objects.requireNonNull(subtotal, "subtotal must not be null");
    if (subtotal.signum() < 0) {
      throw new IllegalArgumentException("Subtotal must not be negative.");
    }
    if (subtotal.compareTo(coupon.minSubtotal()) < 0) {
      throw new InvalidCouponException(
          "Coupon requires a minimum subtotal of "
              + coupon.minSubtotal().setScale(2, RoundingMode.HALF_UP)
              + ".");
    }
    return coupon;
  }

  /** Trims a code and converts it to locale-independent uppercase. */
  public String normalize(String raw) {
    return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
  }

  /** Calculates a two-place discount capped at the subtotal. */
  public BigDecimal discount(Coupon coupon, BigDecimal subtotal) {
    Objects.requireNonNull(coupon, "coupon must not be null");
    Objects.requireNonNull(subtotal, "subtotal must not be null");
    if (subtotal.signum() < 0) {
      throw new IllegalArgumentException("Subtotal must not be negative.");
    }
    BigDecimal amount =
        coupon.type() == Coupon.Type.PERCENT
            ? subtotal
                .multiply(coupon.value())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
            : coupon.value();
    return amount.min(subtotal).setScale(2, RoundingMode.HALF_UP);
  }
}
