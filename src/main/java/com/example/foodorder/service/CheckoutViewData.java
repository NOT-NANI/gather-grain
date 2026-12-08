package com.example.foodorder.service;

import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.CartItem;
import java.util.List;

/** Immutable data required to render the checkout view. */
public record CheckoutViewData(List<CartItem> cartItems, BillBreakdown bill, String checkoutToken) {
  public CheckoutViewData {
    cartItems = List.copyOf(cartItems);
  }
}
