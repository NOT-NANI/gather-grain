package com.example.foodorder.web;

import jakarta.validation.constraints.*;

public class CouponForm {
  @NotBlank private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String v) {
    code = v;
  }
}
