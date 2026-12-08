package com.example.foodorder.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.*;
import com.example.foodorder.exception.EmptyCartException;
import com.example.foodorder.exception.OutOfStockException;
import com.example.foodorder.repository.MenuRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class OrderServiceTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);

  private OrderService service(MenuRepository repository) {
    AppProperties properties = new AppProperties();
    properties.setTaxRate(new BigDecimal("0.05"));
    CouponService couponService = new CouponService(properties);
    BillingService billing = new BillingService(properties, couponService);
    MenuService menu = new MenuService(repository);
    CartService cartService = new CartService(menu, properties);
    return new OrderService(cartService, billing, new OrderNumberGenerator(clock), clock);
  }

  @Test
  void emptyCartCannotCheckout() {
    OrderService service = service(new com.example.foodorder.repository.InMemoryMenuRepository());
    assertThrows(EmptyCartException.class, () -> service.checkout(new Cart(), "token"));
  }

  @Test
  void repeatedTokenReturnsSameOrderAndOrderSnapshotIsImmutable() {
    OrderService service = service(new com.example.foodorder.repository.InMemoryMenuRepository());
    Cart cart = new Cart();
    new CartService(
            new MenuService(new com.example.foodorder.repository.InMemoryMenuRepository()),
            new AppProperties())
        .add(cart, 1, 2);
    OrderSummary first = service.checkout(cart, "same-token");
    OrderSummary repeated = service.checkout(cart, "same-token");
    assertEquals(first.orderNumber(), repeated.orderNumber());
    assertEquals(first, service.get(first.orderNumber()));
    assertTrue(cart.isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> first.items().clear());
    new CartService(
            new MenuService(new com.example.foodorder.repository.InMemoryMenuRepository()),
            new AppProperties())
        .add(cart, 2, 1);
    assertEquals(1, first.items().size());
    assertEquals(2, first.items().get(0).quantity());
  }

  @Test
  void checkoutRechecksCurrentStock() {
    MenuRepository repository = mock(MenuRepository.class);
    MenuItem available =
        new MenuItem(1, "Meal", "", Category.MAINS, new BigDecimal("120.00"), true);
    MenuItem unavailable =
        new MenuItem(1, "Meal", "", Category.MAINS, new BigDecimal("120.00"), false);
    when(repository.findById(1)).thenReturn(Optional.of(available), Optional.of(unavailable));
    OrderService service = service(repository);
    Cart cart = new Cart();
    new CartService(new MenuService(repository), new AppProperties()).add(cart, 1, 1);
    assertThrows(OutOfStockException.class, () -> service.checkout(cart, "stock-token"));
  }

  @Test
  void retainsOnlyTheMostRecentTwentyOrders() {
    OrderService service = service(new com.example.foodorder.repository.InMemoryMenuRepository());
    CartService carts =
        new CartService(
            new MenuService(new com.example.foodorder.repository.InMemoryMenuRepository()),
            new AppProperties());
    String oldest = null;
    String newest = null;
    for (int index = 0; index < 21; index++) {
      Cart cart = new Cart();
      carts.add(cart, 1, 1);
      OrderSummary placed = service.checkout(cart, "retention-" + index);
      if (index == 0) oldest = placed.orderNumber();
      newest = placed.orderNumber();
    }
    String firstOrderNumber = oldest;
    String lastOrderNumber = newest;
    assertThrows(
        com.example.foodorder.exception.OrderNotFoundException.class,
        () -> service.get(firstOrderNumber));
    assertEquals(lastOrderNumber, service.get(lastOrderNumber).orderNumber());
  }

  @Test
  void orderNumbersAreUniqueSequentialUnderConcurrentCalls() throws Exception {
    OrderNumberGenerator generator = new OrderNumberGenerator(clock);
    ExecutorService pool = Executors.newFixedThreadPool(8);
    try {
      List<Future<String>> futures = new ArrayList<>();
      for (int i = 0; i < 100; i++) futures.add(pool.submit(generator::next));
      Set<String> values = new TreeSet<>();
      for (Future<String> future : futures) values.add(future.get());
      assertEquals(100, values.size());
      assertTrue(values.contains("ORD-20261203-0001"));
      assertTrue(values.contains("ORD-20261203-0100"));
    } finally {
      pool.shutdownNow();
    }
  }
}
