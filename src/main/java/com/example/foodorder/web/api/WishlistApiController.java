package com.example.foodorder.web.api;

import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.MenuItem;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.service.CartService;
import com.example.foodorder.service.MenuService;
import com.example.foodorder.web.CartSessionSupport;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistApiController {
  private static final String WISHLIST_KEY = "wishlistItemIds";
  private final MenuService menu;
  private final CartSessionSupport sessions;
  private final CartService carts;

  public WishlistApiController(MenuService menu, CartSessionSupport sessions, CartService carts) {
    this.menu = menu;
    this.sessions = sessions;
    this.carts = carts;
  }

  public record WishlistRequest(Integer itemId) {}

  public record WishlistSnapshot(
      List<Integer> itemIds,
      List<MenuItem> items,
      int count,
      boolean added,
      Integer cartItemCount,
      String message) {}

  @GetMapping
  public WishlistSnapshot getWishlist(HttpSession session) {
    synchronized (session) {
      Set<Integer> ids = getOrCreateIds(session);
      return buildSnapshot(ids, false, null, null);
    }
  }

  @PostMapping("/toggle")
  public WishlistSnapshot toggle(@RequestBody WishlistRequest req, HttpSession session) {
    if (req == null || req.itemId() == null) {
      throw new InvalidQuantityException("Select a dish to save.");
    }
    MenuItem item = menu.getItem(req.itemId());
    synchronized (session) {
      Set<Integer> ids = getOrCreateIds(session);
      boolean added;
      if (ids.contains(item.id())) {
        ids.remove(item.id());
        added = false;
      } else {
        ids.add(item.id());
        added = true;
      }
      return buildSnapshot(
          ids,
          added,
          null,
          added ? item.name() + " saved to your wishlist." : item.name() + " removed from wishlist.");
    }
  }

  @PostMapping("/remove")
  public WishlistSnapshot remove(@RequestBody WishlistRequest req, HttpSession session) {
    if (req == null || req.itemId() == null) {
      throw new InvalidQuantityException("Select a dish to remove.");
    }
    synchronized (session) {
      Set<Integer> ids = getOrCreateIds(session);
      ids.remove(req.itemId());
      return buildSnapshot(ids, false, null, "Removed from wishlist.");
    }
  }

  @PostMapping("/move-to-cart")
  public WishlistSnapshot moveToCart(@RequestBody WishlistRequest req, HttpSession session) {
    if (req == null || req.itemId() == null) {
      throw new InvalidQuantityException("Select a dish to add.");
    }
    Cart cart = sessions.get(session);
    carts.add(cart, req.itemId(), 1);
    synchronized (session) {
      Set<Integer> ids = getOrCreateIds(session);
      ids.remove(req.itemId());
      return buildSnapshot(ids, false, cart.itemCount(), "Moved to your cart.");
    }
  }

  @SuppressWarnings("unchecked")
  private Set<Integer> getOrCreateIds(HttpSession session) {
    Object attr = session.getAttribute(WISHLIST_KEY);
    if (attr instanceof Set<?> existing) {
      return (Set<Integer>) existing;
    }
    Set<Integer> created = new LinkedHashSet<>();
    session.setAttribute(WISHLIST_KEY, created);
    return created;
  }

  private WishlistSnapshot buildSnapshot(
      Set<Integer> ids, boolean added, Integer cartItemCount, String message) {
    List<MenuItem> items = new ArrayList<>();
    for (Integer id : ids) {
      try {
        items.add(menu.getItem(id));
      } catch (RuntimeException ignored) {
        // Ignore unknown IDs
      }
    }
    return new WishlistSnapshot(
        List.copyOf(ids), List.copyOf(items), items.size(), added, cartItemCount, message);
  }
}
