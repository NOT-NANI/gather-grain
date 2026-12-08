package com.example.foodorder.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.Category;
import com.example.foodorder.domain.MenuItem;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.exception.OutOfStockException;
import com.example.foodorder.repository.InMemoryMenuRepository;
import com.example.foodorder.repository.MenuRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class CartServiceTest {
  private CartService carts;
  private Cart cart;

  @BeforeEach
  void setUp() {
    AppProperties properties = new AppProperties();
    properties.setMaxQuantityPerItem(10);
    carts = new CartService(new MenuService(new InMemoryMenuRepository()), properties);
    cart = new Cart();
  }

  @Test
  void acceptsBoundaryQuantitiesAndMergesRepeatedItems() {
    carts.add(cart, 1, 1);
    carts.add(cart, 1, 9);
    assertEquals(10, cart.getItems().get(1).quantity());
    assertEquals(1, cart.getItems().size());
    assertThrows(InvalidQuantityException.class, () -> carts.add(cart, 1, 1));
  }

  @Test
  void rejectsZeroNegativeAndAboveMaximumQuantities() {
    assertThrows(InvalidQuantityException.class, () -> carts.add(cart, 1, 0));
    assertThrows(InvalidQuantityException.class, () -> carts.add(cart, 1, -1));
    assertThrows(InvalidQuantityException.class, () -> carts.add(cart, 1, 11));
    carts.add(cart, 1, 1);
    assertThrows(InvalidQuantityException.class, () -> carts.update(cart, 1, 0));
  }

  @Test
  void rejectsOutOfStockItemsAtAddAndUpdate() {
    assertThrows(OutOfStockException.class, () -> carts.add(cart, 4, 1));
    MenuRepository repository = mock(MenuRepository.class);
    MenuItem available =
        new MenuItem(2, "Meal", "", Category.MAINS, new BigDecimal("120.00"), true);
    MenuItem unavailable =
        new MenuItem(2, "Meal", "", Category.MAINS, new BigDecimal("120.00"), false);
    when(repository.findById(2)).thenReturn(Optional.of(available), Optional.of(unavailable));
    CartService changingStock = new CartService(new MenuService(repository), new AppProperties());
    changingStock.add(cart, 2, 1);
    assertThrows(OutOfStockException.class, () -> changingStock.update(cart, 2, 2));
  }

  @Test
  void removalIsSeparateFromUpdate() {
    carts.add(cart, 1, 2);
    carts.remove(cart, 1);
    assertTrue(cart.isEmpty());
  }
}
