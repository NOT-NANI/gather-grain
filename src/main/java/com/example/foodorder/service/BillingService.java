package com.example.foodorder.service;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.CartItem;
import com.example.foodorder.exception.InvalidCouponException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class BillingService {
  private final AppProperties properties;
  private final CouponService coupons;

  public BillingService(AppProperties properties, CouponService coupons) {
    this.properties = properties;
    this.coupons = coupons;
  }

  /**
   * Calculates each rounded bill and drops an applied coupon that no longer qualifies. The dropped
   * coupon is recorded on the cart for the view.
   */
  public BillBreakdown calculate(Cart cart) {
    synchronized (cart) {
      return calculateLocked(cart);
    }
  }

  private BillBreakdown calculateLocked(Cart cart) {
    BigDecimal subtotal =
        cart.getItems().values().stream()
            .map(CartItem::getLineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

    BigDecimal discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    String couponCode = cart.getAppliedCouponCode();
    if (couponCode != null) {
      try {
        discount = coupons.discount(coupons.validate(couponCode, subtotal), subtotal);
      } catch (InvalidCouponException exception) {
        cart.setAppliedCouponCode(null);
        cart.setCouponMessage(
            "Coupon was removed because the cart no longer meets its minimum subtotal.");
      }
    } else if (cart.getCouponMessage() == null) {
      cart.setCouponMessage("");
    }

    BigDecimal taxableAmount = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
    BigDecimal tax =
        taxableAmount.multiply(properties.getTaxRate()).setScale(2, RoundingMode.HALF_UP);
    BigDecimal total = taxableAmount.add(tax).setScale(2, RoundingMode.HALF_UP);
    return new BillBreakdown(subtotal, discount, taxableAmount, tax, total);
  }

  /**
   * Applies a configured coupon to the cart after checking the current subtotal.
   *
   * @throws InvalidCouponException when the code is unknown or the minimum subtotal is not met
   */
  public String applyCoupon(Cart cart, String rawCode) {
    synchronized (cart) {
      BigDecimal subtotal = calculateLocked(cart).subtotal();
      var coupon = coupons.validate(rawCode, subtotal);
      cart.setAppliedCouponCode(coupon.code());
      String message = "Coupon " + coupon.code() + " applied.";
      cart.setCouponMessage(message);
      return message;
    }
  }

  /** Removes the cart's coupon and records a user-facing confirmation message. */
  public String removeCoupon(Cart cart) {
    synchronized (cart) {
      cart.setAppliedCouponCode(null);
      cart.setCouponMessage("Coupon removed.");
      return cart.getCouponMessage();
    }
  }
}
