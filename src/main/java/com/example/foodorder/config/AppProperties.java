package com.example.foodorder.config;

import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app")
@Validated
public class AppProperties {
  @NotNull
  @DecimalMin(value = "0.0", message = "Tax rate must not be negative")
  private BigDecimal taxRate = new BigDecimal("0.05");

  @Min(value = 1, message = "Maximum quantity per item must be at least 1")
  private int maxQuantityPerItem = 10;

  @NotEmpty(message = "At least one coupon definition must be configured")
  private Map<@NotBlank String, @NotNull @Valid CouponDefinition> coupons = new LinkedHashMap<>();

  public BigDecimal getTaxRate() {
    return taxRate;
  }

  public void setTaxRate(BigDecimal v) {
    taxRate = v;
  }

  public int getMaxQuantityPerItem() {
    return maxQuantityPerItem;
  }

  public void setMaxQuantityPerItem(int v) {
    maxQuantityPerItem = v;
  }

  public Map<String, CouponDefinition> getCoupons() {
    return coupons;
  }

  public void setCoupons(Map<String, CouponDefinition> v) {
    coupons = v;
  }

  public static class CouponDefinition {
    @NotBlank
    @Pattern(regexp = "(?i)PERCENT|FLAT", message = "Coupon type must be PERCENT or FLAT")
    private String type;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false, message = "Coupon value must be positive")
    private BigDecimal value;

    @NotNull
    @DecimalMin(value = "0.0", message = "Coupon minimum subtotal must not be negative")
    private BigDecimal minSubtotal;

    public String getType() {
      return type;
    }

    public void setType(String v) {
      type = v;
    }

    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal v) {
      value = v;
    }

    public BigDecimal getMinSubtotal() {
      return minSubtotal;
    }

    public void setMinSubtotal(BigDecimal v) {
      minSubtotal = v;
    }
  }
}
