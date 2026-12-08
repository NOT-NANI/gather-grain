package com.example.foodorder.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.CartItem;
import com.example.foodorder.domain.OrderLiveStatus;
import com.example.foodorder.domain.OrderStatus;
import com.example.foodorder.domain.OrderSummary;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTrackingServiceTest {

  private static final Instant START = Instant.parse("2026-12-07T10:00:00Z");

  private OrderSummary sampleOrder() {
    return new OrderSummary(
        "ORD-20261207-0001",
        List.of(new CartItem(5, "Veg Biryani", new BigDecimal("320.00"), 2)),
        new BillBreakdown(
            new BigDecimal("640.00"),
            new BigDecimal("0.00"),
            new BigDecimal("640.00"),
            new BigDecimal("32.00"),
            new BigDecimal("672.00")),
        null,
        START);
  }

  @Test
  void advancesThroughAllKitchenStagesAndStopsAtCompleted() {
    OrderTrackingService tracking =
        new OrderTrackingService(Clock.fixed(START, ZoneOffset.UTC));
    try {
      OrderSummary order = sampleOrder();
      OrderLiveStatus initial = tracking.getStatus(order);
      assertEquals(OrderStatus.RECEIVED, initial.status());
      assertEquals(20, initial.progressPercent());
      assertFalse(initial.completed());

      assertEquals(OrderStatus.PREPARING, tracking.advance(order).status());
      assertEquals(OrderStatus.QUALITY_CHECK, tracking.advance(order).status());
      OrderLiveStatus ready = tracking.advance(order);
      assertEquals(OrderStatus.READY_FOR_PICKUP, ready.status());
      assertTrue(ready.completed());
      assertEquals(0, ready.estimatedMinutesRemaining());

      OrderLiveStatus done = tracking.advance(order);
      assertEquals(OrderStatus.COMPLETED, done.status());
      assertEquals(OrderStatus.COMPLETED, tracking.advance(order).status());
    } finally {
      tracking.shutdown();
    }
  }

  @Test
  void autoAdvancesDueOrdersWhenClockMovesForward() {
    MutableClock clock = new MutableClock(START);
    OrderTrackingService tracking = new OrderTrackingService(clock);
    try {
      OrderSummary order = sampleOrder();
      assertEquals(OrderStatus.RECEIVED, tracking.getStatus(order).status());
      clock.advanceSeconds(7);
      tracking.advanceDueOrders();
      assertEquals(OrderStatus.PREPARING, tracking.getStatus(order).status());
    } finally {
      tracking.shutdown();
    }
  }

  private static final class MutableClock extends Clock {
    private Instant instant;

    MutableClock(Instant instant) {
      this.instant = instant;
    }

    void advanceSeconds(long seconds) {
      instant = instant.plusSeconds(seconds);
    }

    @Override
    public ZoneOffset getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }
}
