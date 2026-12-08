package com.example.foodorder.exception;

public class OrderNotFoundException extends FoodOrderException {
  public OrderNotFoundException(String message) {
    super(message);
  }
}
