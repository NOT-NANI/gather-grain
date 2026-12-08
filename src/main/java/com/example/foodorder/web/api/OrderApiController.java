package com.example.foodorder.web.api;

import com.example.foodorder.domain.OrderLiveStatus;
import com.example.foodorder.domain.OrderSummary;
import com.example.foodorder.service.OrderService;
import com.example.foodorder.service.OrderTrackingService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
public class OrderApiController {
  private final OrderService orders;
  private final OrderTrackingService tracking;

  public OrderApiController(OrderService orders, OrderTrackingService tracking) {
    this.orders = orders;
    this.tracking = tracking;
  }

  public record OrderDetailsResponse(OrderSummary order, OrderLiveStatus liveStatus) {}

  @GetMapping("/recent")
  public List<OrderDetailsResponse> recent() {
    return orders.recent().stream()
        .map(order -> new OrderDetailsResponse(order, tracking.getStatus(order)))
        .toList();
  }

  @GetMapping("/{orderNumber}")
  public OrderDetailsResponse getOrder(@PathVariable String orderNumber) {
    OrderSummary order = orders.get(orderNumber);
    return new OrderDetailsResponse(order, tracking.getStatus(order));
  }

  @GetMapping(value = "/{orderNumber}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter streamOrder(@PathVariable String orderNumber) {
    OrderSummary order = orders.get(orderNumber);
    return tracking.subscribe(order);
  }

  @PostMapping("/{orderNumber}/advance")
  public OrderLiveStatus advanceOrder(@PathVariable String orderNumber) {
    OrderSummary order = orders.get(orderNumber);
    return tracking.advance(order);
  }
}
