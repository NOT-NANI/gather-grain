package com.example.foodorder.service;

import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.OrderSummary;
import com.example.foodorder.exception.EmptyCartException;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.exception.OrderNotFoundException;
import com.example.foodorder.exception.OutOfStockException;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CheckoutService {
  private final BillingService billing;
  private final OrderService orders;

  public CheckoutService(BillingService billing, OrderService orders) {
    this.billing = billing;
    this.orders = orders;
  }

  /**
   * Builds checkout data, requiring a non-empty cart and issuing a fresh token after a completed
   * order.
   *
   * @throws com.example.foodorder.exception.EmptyCartException when the cart is empty
   */
  public CheckoutViewData prepare(Cart cart, String pendingToken, String completedOrderNumber) {
    synchronized (cart) {
      if (cart.isEmpty()) {
        throw new EmptyCartException("Your cart is empty.");
      }
      String token =
          completedOrderNumber != null || pendingToken == null
              ? UUID.randomUUID().toString()
              : pendingToken;
      return new CheckoutViewData(
          new ArrayList<>(cart.getItems().values()), billing.calculate(cart), token);
    }
  }

  /**
   * Validates the session token and creates one order; replay after success returns the same recent
   * order.
   *
   * @throws InvalidQuantityException when the submitted token is invalid
   * @throws EmptyCartException when no items are in the cart
   * @throws OutOfStockException when any item is unavailable
   * @throws OrderNotFoundException when a replayed order is no longer retained
   */
  public OrderSummary confirm(
      Cart cart, String expectedToken, String submittedToken, String completedOrderNumber) {
    if (expectedToken == null || submittedToken == null || !expectedToken.equals(submittedToken)) {
      throw new InvalidQuantityException("Checkout session expired. Please try again.");
    }
    if (completedOrderNumber != null) {
      return orders.get(completedOrderNumber);
    }
    return orders.checkout(cart, submittedToken);
  }
}
