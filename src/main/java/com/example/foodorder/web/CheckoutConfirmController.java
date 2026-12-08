package com.example.foodorder.web;

import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.OrderPreferences;
import com.example.foodorder.service.CheckoutService;
import com.example.foodorder.service.OrderTrackingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CheckoutConfirmController {
  private final CartSessionSupport sessions;
  private final CheckoutService checkout;
  private final OrderTrackingService tracking;

  public CheckoutConfirmController(CartSessionSupport sessions, CheckoutService checkout) {
    this(sessions, checkout, null);
  }

  @Autowired
  public CheckoutConfirmController(
      CartSessionSupport sessions, CheckoutService checkout, OrderTrackingService tracking) {
    this.sessions = sessions;
    this.checkout = checkout;
    this.tracking = tracking;
  }

  @PostMapping("/checkout/confirm")
  public String confirm(
      @RequestParam String checkoutToken,
      @RequestParam(required = false, defaultValue = "Dine-in Table") String fulfillmentType,
      @RequestParam(required = false, defaultValue = "UPI / Instant") String paymentMethod,
      @RequestParam(required = false, defaultValue = "") String kitchenNote,
      @RequestParam(required = false, defaultValue = "true") boolean ecoCutlery,
      HttpSession session,
      RedirectAttributes flash) {
    synchronized (session) {
      Cart cart = sessions.get(session);
      var order =
          checkout.confirm(
              cart,
              (String) session.getAttribute(CheckoutController.TOKEN_KEY),
              checkoutToken,
              (String) session.getAttribute(CheckoutController.COMPLETED_ORDER_KEY));
      session.setAttribute(CheckoutController.COMPLETED_ORDER_KEY, order.orderNumber());
      if (tracking != null) {
        tracking.savePreferences(
            order.orderNumber(),
            new OrderPreferences(
                fulfillmentType,
                paymentMethod,
                kitchenNote == null ? "" : kitchenNote.trim(),
                ecoCutlery));
      }
      flash.addFlashAttribute("successMessage", "Order placed successfully.");
      return "redirect:/order/" + order.orderNumber();
    }
  }
}
