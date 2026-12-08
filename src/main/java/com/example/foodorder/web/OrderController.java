package com.example.foodorder.web;

import com.example.foodorder.domain.OrderSummary;
import com.example.foodorder.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class OrderController {
  private final OrderService orders;
  private final OrderTrackingService tracking;

  public OrderController(OrderService o) {
    this(o, null);
  }

  @Autowired
  public OrderController(OrderService o, OrderTrackingService tracking) {
    this.orders = o;
    this.tracking = tracking;
  }

  @GetMapping("/order/{orderNumber}")
  public String order(@PathVariable String orderNumber, Model model) {
    OrderSummary order = orders.get(orderNumber);
    model.addAttribute("order", order);
    if (tracking != null) {
      model.addAttribute("liveStatus", tracking.getStatus(order));
      model.addAttribute("orderPreferences", tracking.getPreferences(orderNumber));
    }
    return "order-summary";
  }
}
