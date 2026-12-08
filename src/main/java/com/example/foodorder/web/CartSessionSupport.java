package com.example.foodorder.web;

import com.example.foodorder.domain.Cart;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class CartSessionSupport {
  public static final String CART_KEY = "foodOrderCart";

  public Cart get(HttpSession s) {
    synchronized (s) {
      Cart cart = (Cart) s.getAttribute(CART_KEY);
      if (cart == null) {
        cart = new Cart();
        s.setAttribute(CART_KEY, cart);
      }
      return cart;
    }
  }
}
