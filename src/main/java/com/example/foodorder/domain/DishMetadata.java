package com.example.foodorder.domain;

import java.math.BigDecimal;
import java.util.List;

public record DishMetadata(
    int prepMinutes,
    int calories,
    boolean vegetarian,
    boolean chefSpecial,
    boolean spicy,
    List<String> allergens,
    String chefNote,
    String offerBadge,
    BigDecimal compareAtPrice) {

  public DishMetadata(
      int prepMinutes,
      int calories,
      boolean vegetarian,
      boolean chefSpecial,
      boolean spicy,
      List<String> allergens,
      String chefNote) {
    this(prepMinutes, calories, vegetarian, chefSpecial, spicy, allergens, chefNote, "", null);
  }

  public boolean hasOffer() {
    return offerBadge != null && !offerBadge.isBlank() && compareAtPrice != null;
  }
}
