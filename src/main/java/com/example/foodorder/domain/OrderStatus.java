package com.example.foodorder.domain;

public enum OrderStatus {
  RECEIVED("Order received", "Your ticket just landed in the kitchen.", 0, 20),
  PREPARING("Cooking now", "Freshly firing on the stove & prepping garnishes.", 1, 50),
  QUALITY_CHECK("Plating & quality check", "Checking temperatures, garnish, and packaging.", 2, 80),
  READY_FOR_PICKUP("Ready for pickup", "Packed warm and waiting at the counter!", 3, 100),
  COMPLETED("Completed", "Enjoy your meal! Thanks for dining with us.", 4, 100);

  private final String label;
  private final String description;
  private final int stepIndex;
  private final int progressPercent;

  OrderStatus(String label, String description, int stepIndex, int progressPercent) {
    this.label = label;
    this.description = description;
    this.stepIndex = stepIndex;
    this.progressPercent = progressPercent;
  }

  public String label() {
    return label;
  }

  public String description() {
    return description;
  }

  public int stepIndex() {
    return stepIndex;
  }

  public int progressPercent() {
    return progressPercent;
  }

  public OrderStatus next() {
    return switch (this) {
      case RECEIVED -> PREPARING;
      case PREPARING -> QUALITY_CHECK;
      case QUALITY_CHECK -> READY_FOR_PICKUP;
      case READY_FOR_PICKUP -> COMPLETED;
      case COMPLETED -> COMPLETED;
    };
  }
}
