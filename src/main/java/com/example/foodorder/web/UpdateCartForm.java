package com.example.foodorder.web;

import jakarta.validation.constraints.*;

public class UpdateCartForm {
  @NotNull @Positive private Integer itemId;

  @NotNull
  @Min(1)
  private Integer quantity;

  public Integer getItemId() {
    return itemId;
  }

  public void setItemId(Integer v) {
    itemId = v;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public void setQuantity(Integer v) {
    quantity = v;
  }
}
