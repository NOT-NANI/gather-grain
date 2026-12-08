package com.example.foodorder.exception;

public class OutOfStockException extends FoodOrderException {
  public OutOfStockException(String message) {
    super(message);
  }
}
