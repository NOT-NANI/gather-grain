package com.example.foodorder.domain;

public record OrderPreferences(
    String fulfillmentType, String paymentMethod, String kitchenNote, boolean ecoCutlery) {

  public static OrderPreferences defaults() {
    return new OrderPreferences("Dine-in Table", "UPI / Instant", "", true);
  }
}
