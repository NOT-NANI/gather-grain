package com.example.foodorder.web;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.*;
import com.example.foodorder.exception.*;
import com.example.foodorder.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CartController {
  private final CartSessionSupport sessions;
  private final CartService carts;
  private final BillingService billing;
  private final AppProperties properties;

  public CartController(CartSessionSupport s, CartService c, BillingService b, AppProperties properties) {
    sessions = s;
    carts = c;
    billing = b;
    this.properties = properties;
  }

  @GetMapping("/cart")
  public String cart(HttpSession http, Model model) {
    Cart c = sessions.get(http);
    synchronized (c) {
      model.addAttribute("cartItems", c.getItems().values());
      model.addAttribute("bill", billing.calculate(c));
      model.addAttribute("maxQuantityPerItem", properties.getMaxQuantityPerItem());
      model.addAttribute(
          "appliedCoupon", c.getAppliedCouponCode() == null ? "" : c.getAppliedCouponCode());
      model.addAttribute(
          "couponMessage",
          model.containsAttribute("couponMessage")
              ? model.getAttribute("couponMessage")
              : c.getCouponMessage());
    }
    return "cart";
  }

  @PostMapping("/cart/update")
  public String update(
      @Valid @ModelAttribute UpdateCartForm form,
      BindingResult errors,
      HttpSession http,
      RedirectAttributes f) {
    if (errors.hasErrors()) throw new InvalidQuantityException("Enter a valid item and quantity.");
    carts.update(sessions.get(http), form.getItemId(), form.getQuantity());
    f.addFlashAttribute("successMessage", "Cart updated.");
    return "redirect:/cart";
  }

  @PostMapping("/cart/remove")
  public String remove(@RequestParam int itemId, HttpSession http, RedirectAttributes f) {
    carts.remove(sessions.get(http), itemId);
    f.addFlashAttribute("successMessage", "Item removed.");
    return "redirect:/cart";
  }

  @PostMapping("/cart/coupon")
  public String apply(
      @Valid @ModelAttribute CouponForm form,
      BindingResult errors,
      HttpSession http,
      RedirectAttributes f) {
    if (errors.hasErrors()) throw new InvalidCouponException("Enter a coupon code.");
    Cart c = sessions.get(http);
    String message = billing.applyCoupon(c, form.getCode());
    f.addFlashAttribute("couponMessage", message);
    return "redirect:/cart";
  }

  @PostMapping("/cart/coupon/remove")
  public String clear(HttpSession http, RedirectAttributes f) {
    f.addFlashAttribute("couponMessage", billing.removeCoupon(sessions.get(http)));
    return "redirect:/cart";
  }
}
