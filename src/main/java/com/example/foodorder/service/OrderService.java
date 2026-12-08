package com.example.foodorder.service;

import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.OrderSummary;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.exception.OrderNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
  private static final Logger log = LoggerFactory.getLogger(OrderService.class);
  private static final int RETAINED_ORDERS = 20;
  private final CartService carts;
  private final BillingService billing;
  private final OrderNumberGenerator numbers;
  private final Clock clock;
  private final Map<String, OrderSummary> orders = new LinkedHashMap<>();
  private final Map<String, String> usedTokens = new HashMap<>();

  public OrderService(
      CartService carts, BillingService billing, OrderNumberGenerator numbers, Clock clock) {
    this.carts = carts;
    this.billing = billing;
    this.numbers = numbers;
    this.clock = clock;
  }

  /**
   * Creates one order for a token, validates stock, snapshots cart data, and clears the cart.
   *
   * @throws InvalidQuantityException when the checkout token is blank
   * @throws com.example.foodorder.exception.EmptyCartException when the cart is empty
   * @throws com.example.foodorder.exception.OutOfStockException when any item is unavailable
   */
  public synchronized OrderSummary checkout(Cart cart, String token) {
    synchronized (cart) {
      if (token == null || token.isBlank()) {
        throw new InvalidQuantityException("Checkout session expired. Please try again.");
      }
      String priorOrderNumber = usedTokens.get(token);
      if (priorOrderNumber != null) {
        return get(priorOrderNumber);
      }

      carts.validateStock(cart);
      BillBreakdown bill = billing.calculate(cart);
      OrderSummary order =
          new OrderSummary(
              numbers.next(),
              new ArrayList<>(cart.getItems().values()),
              bill,
              cart.getAppliedCouponCode(),
              Instant.now(clock));
      orders.put(order.orderNumber(), order);
      evictOldOrders();
      usedTokens.put(token, order.orderNumber());
      cart.clear();
      log.info("Created order {} with {} lines", order.orderNumber(), order.items().size());
      return order;
    }
  }

  /**
   * Finds a retained order.
   *
   * @throws OrderNotFoundException when the number is unknown or the order aged out of the 20-order
   *     window
   */
  public synchronized OrderSummary get(String orderNumber) {
    OrderSummary order = orders.get(orderNumber);
    if (order == null) {
      throw new OrderNotFoundException("Order was not found.");
    }
    return order;
  }

  /** Returns retained orders newest-first. */
  public synchronized List<OrderSummary> recent() {
    List<OrderSummary> result = new ArrayList<>(orders.values());
    Collections.reverse(result);
    return List.copyOf(result);
  }

  private void evictOldOrders() {
    while (orders.size() > RETAINED_ORDERS) {
      String expiredOrder = orders.keySet().iterator().next();
      orders.remove(expiredOrder);
      usedTokens.entrySet().removeIf(entry -> entry.getValue().equals(expiredOrder));
    }
  }
}
