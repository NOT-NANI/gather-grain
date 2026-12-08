package com.example.foodorder.exception;

public class EmptyCartException extends FoodOrderException {
  public EmptyCartException(String message) {
    super(message);
  }
}
