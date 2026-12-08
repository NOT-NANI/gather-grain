package com.example.foodorder.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.foodorder.config.*;
import com.example.foodorder.domain.*;
import java.math.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class BillingServiceTest {
  @Test
  void roundsCouponTaxExactly() {
    AppProperties p = new AppProperties();
    p.setTaxRate(new BigDecimal("0.05"));
    var d = new AppProperties.CouponDefinition();
    d.setType("PERCENT");
    d.setValue(new BigDecimal("10"));
    d.setMinSubtotal(new BigDecimal("300"));
    p.setCoupons(Map.of("SAVE10", d));
    CouponService cs = new CouponService(p);
    BillingService bs = new BillingService(p, cs);
    Cart c = new Cart();
    c.put(new CartItem(1, "meal", new BigDecimal("349.50"), 1));
    c.setAppliedCouponCode("save10");
    BillBreakdown b = bs.calculate(c);
    assertEquals(new BigDecimal("349.50"), b.subtotal());
    assertEquals(new BigDecimal("34.95"), b.discount());
    assertEquals(new BigDecimal("314.55"), b.taxableAmount());
    assertEquals(new BigDecimal("15.73"), b.tax());
    assertEquals(new BigDecimal("330.28"), b.total());
  }
}
