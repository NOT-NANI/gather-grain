package com.example.foodorder.service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class OrderNumberGenerator {
  private final Clock clock;
  private LocalDate day;
  private int sequence;

  public OrderNumberGenerator(Clock clock) {
    this.clock = clock;
  }
  /** Generates a thread-safe daily sequential order number using the injected clock. */

  public synchronized String next() {
    LocalDate today = LocalDate.now(clock);
    if (!today.equals(day)) {
      day = today;
      sequence = 0;
    }
    if (sequence == Integer.MAX_VALUE) {
      throw new IllegalStateException("Daily order number capacity has been exhausted.");
    }
    sequence++;
    return "ORD-"
        + today.format(DateTimeFormatter.BASIC_ISO_DATE)
        + "-"
        + String.format(Locale.ROOT, "%04d", sequence);
  }
}
