package com.example.foodorder.exception;

public class ItemNotFoundException extends FoodOrderException {
  public ItemNotFoundException(String message) {
    super(message);
  }
}
