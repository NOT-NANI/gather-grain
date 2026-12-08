package com.example.foodorder.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record MenuItem(
    int id,
    String name,
    String description,
    Category category,
    BigDecimal price,
    boolean inStock) {
  public MenuItem {
    if (id <= 0) {
      throw new IllegalArgumentException("Menu item ID must be positive.");
    }
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Menu item name must not be blank.");
    }
    description = Objects.requireNonNullElse(description, "");
    Objects.requireNonNull(category, "category must not be null");
    Objects.requireNonNull(price, "price must not be null");
    if (price.signum() < 0) {
      throw new IllegalArgumentException("Menu item price must not be negative.");
    }
    price = price.setScale(2, RoundingMode.HALF_UP);
  }
}
