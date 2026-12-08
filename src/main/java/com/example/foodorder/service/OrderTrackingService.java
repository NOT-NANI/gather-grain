package com.example.foodorder.service;

import com.example.foodorder.domain.OrderLiveStatus;
import com.example.foodorder.domain.OrderPreferences;
import com.example.foodorder.domain.OrderStatus;
import com.example.foodorder.domain.OrderSummary;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class OrderTrackingService {
  private static final long AUTO_ADVANCE_SECONDS = 6L;
  private final Clock clock;
  private final Map<String, TrackedOrder> tracked = new ConcurrentHashMap<>();
  private final Map<String, OrderPreferences> preferencesByOrder = new ConcurrentHashMap<>();
  private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
  private final ScheduledExecutorService scheduler =
      Executors.newSingleThreadScheduledExecutor(
          runnable -> {
            Thread thread = new Thread(runnable, "order-kitchen-tracker");
            thread.setDaemon(true);
            return thread;
          });

  public OrderTrackingService(Clock clock) {
    this.clock = clock;
    this.scheduler.scheduleAtFixedRate(
        this::advanceDueOrders, AUTO_ADVANCE_SECONDS, AUTO_ADVANCE_SECONDS, TimeUnit.SECONDS);
  }

  /** Returns the current live status for an order, registering it if not yet tracked. */
  public OrderLiveStatus getStatus(OrderSummary order) {
    TrackedOrder state =
        tracked.computeIfAbsent(
            order.orderNumber(),
            key -> {
              int totalItems = order.items().stream().mapToInt(item -> item.quantity()).sum();
              int baseMinutes = Math.min(18, Math.max(6, 5 + totalItems * 2));
              return new TrackedOrder(
                  order.orderNumber(), OrderStatus.RECEIVED, baseMinutes, Instant.now(clock));
            });
    return state.toLiveStatus();
  }

  /** Advances an order to its next kitchen stage and broadcasts to active SSE subscribers. */
  public OrderLiveStatus advance(OrderSummary order) {
    getStatus(order);
    Instant now = Instant.now(clock);
    TrackedOrder updated =
        tracked.computeIfPresent(
            order.orderNumber(), (key, current) -> advanceState(current, now));
    OrderLiveStatus live = updated.toLiveStatus();
    broadcast(order.orderNumber(), live);
    return live;
  }

  /** Saves fulfillment & kitchen preferences for a placed order. */
  public void savePreferences(String orderNumber, OrderPreferences preferences) {
    if (orderNumber != null && !orderNumber.isBlank() && preferences != null) {
      preferencesByOrder.put(orderNumber, preferences);
    }
  }

  /** Returns the fulfillment & kitchen preferences for an order. */
  public OrderPreferences getPreferences(String orderNumber) {
    return preferencesByOrder.getOrDefault(orderNumber, OrderPreferences.defaults());
  }

  /** Subscribes a client to real-time kitchen status updates for an order via SSE. */
  public SseEmitter subscribe(OrderSummary order) {
    SseEmitter emitter = new SseEmitter(180_000L);
    List<SseEmitter> list =
        emitters.computeIfAbsent(order.orderNumber(), key -> new CopyOnWriteArrayList<>());
    list.add(emitter);
    Runnable cleanup = () -> list.remove(emitter);
    emitter.onCompletion(cleanup);
    emitter.onTimeout(cleanup);
    emitter.onError(ex -> cleanup.run());

    try {
      emitter.send(SseEmitter.event().name("status").data(getStatus(order)));
    } catch (IOException e) {
      list.remove(emitter);
      emitter.completeWithError(e);
    }
    return emitter;
  }

  void advanceDueOrders() {
    Instant now = Instant.now(clock);
    for (Map.Entry<String, TrackedOrder> entry : tracked.entrySet()) {
      TrackedOrder current = entry.getValue();
      if (current.status == OrderStatus.COMPLETED) {
        continue;
      }
      if (current.updatedAt.plusSeconds(AUTO_ADVANCE_SECONDS).isBefore(now)
          || current.updatedAt.plusSeconds(AUTO_ADVANCE_SECONDS).equals(now)) {
        TrackedOrder updated = advanceState(current, now);
        tracked.put(current.orderNumber, updated);
        broadcast(current.orderNumber, updated.toLiveStatus());
      }
    }
  }

  private TrackedOrder advanceState(TrackedOrder current, Instant now) {
    if (current.status == OrderStatus.COMPLETED) {
      return current;
    }
    OrderStatus nextStatus = current.status.next();
    int nextEta =
        switch (nextStatus) {
          case RECEIVED -> current.etaMinutes;
          case PREPARING -> Math.max(4, current.etaMinutes - 2);
          case QUALITY_CHECK -> 2;
          case READY_FOR_PICKUP, COMPLETED -> 0;
        };
    return new TrackedOrder(current.orderNumber, nextStatus, nextEta, now);
  }

  private void broadcast(String orderNumber, OrderLiveStatus status) {
    List<SseEmitter> list = emitters.get(orderNumber);
    if (list == null || list.isEmpty()) {
      return;
    }
    for (SseEmitter emitter : list) {
      try {
        emitter.send(SseEmitter.event().name("status").data(status));
        if (status.status() == OrderStatus.COMPLETED) {
          emitter.complete();
        }
      } catch (IOException | IllegalStateException e) {
        list.remove(emitter);
      }
    }
  }

  @PreDestroy
  public void shutdown() {
    scheduler.shutdownNow();
  }

  private record TrackedOrder(
      String orderNumber, OrderStatus status, int etaMinutes, Instant updatedAt) {
    OrderLiveStatus toLiveStatus() {
      return OrderLiveStatus.from(orderNumber, status, etaMinutes, updatedAt);
    }
  }
}
