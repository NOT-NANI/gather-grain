package com.example.foodorder.domain;

import java.io.Serializable;
import java.util.*;

public class Cart implements Serializable {
  private static final long serialVersionUID = 1L;
  private final LinkedHashMap<Integer, CartItem> items = new LinkedHashMap<>();
  private String appliedCouponCode;
  private String couponMessage;

  public synchronized Map<Integer, CartItem> getItems() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(items));
  }

  public synchronized String getAppliedCouponCode() {
    return appliedCouponCode;
  }

  public synchronized String getCouponMessage() {
    return couponMessage;
  }

  public synchronized void setCouponMessage(String v) {
    couponMessage = v;
  }

  public synchronized void setAppliedCouponCode(String v) {
    appliedCouponCode = v;
  }

  public synchronized void put(CartItem item) {
    items.put(item.itemId(), item);
  }

  public synchronized CartItem remove(int id) {
    return items.remove(id);
  }

  public synchronized void clear() {
    items.clear();
    appliedCouponCode = null;
    couponMessage = null;
  }

  public synchronized int itemCount() {
    return items.values().stream().mapToInt(CartItem::quantity).sum();
  }

  public synchronized boolean isEmpty() {
    return items.isEmpty();
  }
}
