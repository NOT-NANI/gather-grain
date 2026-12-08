package com.example.foodorder.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.CartItem;
import com.example.foodorder.exception.InvalidCouponException;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CouponServiceTest {
  private AppProperties properties;
  private CouponService coupons;
  private BillingService billing;

  @BeforeEach
  void setUp() {
    properties = new AppProperties();
    properties.setTaxRate(new BigDecimal("0.05"));
    AppProperties.CouponDefinition percent = new AppProperties.CouponDefinition();
    percent.setType("PERCENT");
    percent.setValue(new BigDecimal("10.00"));
    percent.setMinSubtotal(new BigDecimal("300.00"));
    AppProperties.CouponDefinition flat = new AppProperties.CouponDefinition();
    flat.setType("FLAT");
    flat.setValue(new BigDecimal("50.00"));
    flat.setMinSubtotal(new BigDecimal("500.00"));
    properties.setCoupons(Map.of("SAVE10", percent, "FLAT50", flat));
    coupons = new CouponService(properties);
    billing = new BillingService(properties, coupons);
  }

  @Test
  void couponCodesAreTrimmedAndCaseInsensitive() {
    assertEquals("SAVE10", coupons.validate("  save10 ", new BigDecimal("300.00")).code());
  }

  @Test
  void rejectsUnknownAndBelowMinimumCoupons() {
    assertThrows(
        InvalidCouponException.class, () -> coupons.validate("NOPE", new BigDecimal("900.00")));
    assertThrows(
        InvalidCouponException.class, () -> coupons.validate("SAVE10", new BigDecimal("299.99")));
    assertThrows(
        InvalidCouponException.class, () -> coupons.validate("FLAT50", new BigDecimal("499.99")));
  }

  @Test
  void flatDiscountCannotExceedSubtotalAndCouponDropsWhenCartFallsBelowMinimum() {
    assertEquals(
        new BigDecimal("20.00"),
        coupons.discount(
            coupons.validate("FLAT50", new BigDecimal("500.00")), new BigDecimal("20.00")));
    Cart cart = new Cart();
    cart.put(new CartItem(1, "Meal", new BigDecimal("350.00"), 1));
    cart.setAppliedCouponCode("SAVE10");
    billing.calculate(cart);
    cart.put(new CartItem(1, "Meal", new BigDecimal("100.00"), 1));
    BillBreakdown result = billing.calculate(cart);
    assertNull(cart.getAppliedCouponCode());
    assertEquals(new BigDecimal("0.00"), result.discount());
    assertTrue(cart.getCouponMessage().contains("removed"));
  }

  @Test
  void flatCouponProducesExpectedBill() {
    Cart cart = new Cart();
    cart.put(new CartItem(1, "Meal", new BigDecimal("520.00"), 1));
    cart.setAppliedCouponCode(" FLAT50 ");
    BillBreakdown bill = billing.calculate(cart);
    assertEquals(new BigDecimal("50.00"), bill.discount());
    assertEquals(new BigDecimal("470.00"), bill.taxableAmount());
    assertEquals(new BigDecimal("23.50"), bill.tax());
    assertEquals(new BigDecimal("493.50"), bill.total());
  }
}
