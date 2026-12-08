package com.example.foodorder.web;

import com.example.foodorder.domain.Cart;
import com.example.foodorder.service.CheckoutService;
import com.example.foodorder.service.CheckoutViewData;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CheckoutController {
  public static final String TOKEN_KEY = "checkoutToken";
  public static final String COMPLETED_ORDER_KEY = "completedCheckoutOrder";

  private final CartSessionSupport sessions;
  private final CheckoutService checkout;

  public CheckoutController(CartSessionSupport sessions, CheckoutService checkout) {
    this.sessions = sessions;
    this.checkout = checkout;
  }

  @GetMapping("/checkout")
  public String checkout(HttpSession session, Model model) {
    synchronized (session) {
      Cart cart = sessions.get(session);
      String completedOrder = (String) session.getAttribute(COMPLETED_ORDER_KEY);
      CheckoutViewData data =
          checkout.prepare(cart, (String) session.getAttribute(TOKEN_KEY), completedOrder);
      if (completedOrder != null || session.getAttribute(TOKEN_KEY) == null) {
        session.setAttribute(TOKEN_KEY, data.checkoutToken());
      }
      if (completedOrder != null) {
        session.removeAttribute(COMPLETED_ORDER_KEY);
      }
      model.addAttribute("cartItems", data.cartItems());
      model.addAttribute("bill", data.bill());
      model.addAttribute("checkoutToken", data.checkoutToken());
    }
    return "checkout";
  }
}
