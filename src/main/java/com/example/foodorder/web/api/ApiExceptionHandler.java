package com.example.foodorder.web.api;

import com.example.foodorder.exception.FoodOrderException;
import com.example.foodorder.exception.OrderNotFoundException;
import com.example.foodorder.exception.OutOfStockException;
import java.time.Instant;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.example.foodorder.web.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

  public record ApiError(String error, String code, Instant timestamp) {}

  @ExceptionHandler(OrderNotFoundException.class)
  public ResponseEntity<ApiError> handleNotFound(OrderNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError(ex.getMessage(), "ORDER_NOT_FOUND", Instant.now()));
  }

  @ExceptionHandler(OutOfStockException.class)
  public ResponseEntity<ApiError> handleOutOfStock(OutOfStockException ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError(ex.getMessage(), "OUT_OF_STOCK", Instant.now()));
  }

  @ExceptionHandler(FoodOrderException.class)
  public ResponseEntity<ApiError> handleBusiness(FoodOrderException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(new ApiError(ex.getMessage(), "BAD_REQUEST", Instant.now()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(new ApiError("Enter a valid item and quantity.", "VALIDATION_ERROR", Instant.now()));
  }
}
