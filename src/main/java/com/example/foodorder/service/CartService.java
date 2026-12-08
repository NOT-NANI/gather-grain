package com.example.foodorder.service;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.CartItem;
import com.example.foodorder.domain.MenuItem;
import com.example.foodorder.exception.EmptyCartException;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.exception.ItemNotFoundException;
import com.example.foodorder.exception.OutOfStockException;
import org.springframework.stereotype.Service;

@Service
public class CartService {
  private final MenuService menu;
  private final AppProperties properties;

  public CartService(MenuService menu, AppProperties properties) {
    this.menu = menu;
    this.properties = properties;
  }

  /**
   * Adds or merges an item after checking quantity, current stock, and the merged line limit.
   *
   * @throws InvalidQuantityException when quantity is outside the configured range
   * @throws ItemNotFoundException when the menu ID is unknown
   * @throws OutOfStockException when the item is unavailable
   */
  public void add(Cart cart, int itemId, int quantity) {
    synchronized (cart) {
      validateQuantity(quantity);
      MenuItem item = menu.getItem(itemId);
      validateInStock(item);
      CartItem existing = cart.getItems().get(itemId);
      int currentQuantity = existing == null ? 0 : existing.quantity();
      int maximum = properties.getMaxQuantityPerItem();
      if (quantity > maximum - currentQuantity) {
        throw quantityLimitExceeded(maximum);
      }
      int mergedQuantity = quantity + currentQuantity;
      cart.put(new CartItem(item.id(), item.name(), item.price(), mergedQuantity));
    }
  }

  /**
   * Replaces a cart line quantity after checking the line exists and remains in stock.
   *
   * @throws InvalidQuantityException when quantity is outside the configured positive range
   * @throws ItemNotFoundException when the item is not in the cart or menu
   * @throws OutOfStockException when the item is unavailable
   */
  public void update(Cart cart, int itemId, int quantity) {
    synchronized (cart) {
      validateQuantity(quantity);
      if (!cart.getItems().containsKey(itemId)) {
        throw new ItemNotFoundException("That item is not in your cart.");
      }
      MenuItem item = menu.getItem(itemId);
      validateInStock(item);
      cart.put(new CartItem(item.id(), item.name(), item.price(), quantity));
    }
  }

  /**
   * Removes one item line from the cart.
   *
   * @throws ItemNotFoundException when the item is not in the cart
   */
  public void remove(Cart cart, int itemId) {
    synchronized (cart) {
      if (cart.remove(itemId) == null) {
        throw new ItemNotFoundException("That item is not in your cart.");
      }
    }
  }

  /**
   * Rejects an empty cart and rechecks the current stock of every line before checkout.
   *
   * @throws EmptyCartException when no items are present
   * @throws OutOfStockException when any item became unavailable
   */
  public void validateStock(Cart cart) {
    synchronized (cart) {
      if (cart.isEmpty()) {
        throw new EmptyCartException("Your cart is empty.");
      }
      for (CartItem line : cart.getItems().values()) {
        validateInStock(menu.getItem(line.itemId()));
      }
    }
  }

  private void validateQuantity(int quantity) {
    if (quantity < 1 || quantity > properties.getMaxQuantityPerItem()) {
      throw quantityLimitExceeded(properties.getMaxQuantityPerItem());
    }
  }

  private InvalidQuantityException quantityLimitExceeded(int maximum) {
    return new InvalidQuantityException("Quantity must be between 1 and " + maximum + ".");
  }

  private void validateInStock(MenuItem item) {
    if (!item.inStock()) {
      throw new OutOfStockException(item.name() + " is currently out of stock.");
    }
  }
}
