package com.example.foodorder.web.api;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.BillBreakdown;
import com.example.foodorder.domain.Cart;
import com.example.foodorder.domain.CartItem;
import com.example.foodorder.exception.InvalidCouponException;
import com.example.foodorder.exception.InvalidQuantityException;
import com.example.foodorder.service.BillingService;
import com.example.foodorder.service.CartService;
import com.example.foodorder.web.CartSessionSupport;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {
  private final CartSessionSupport sessions;
  private final CartService carts;
  private final BillingService billing;
  private final AppProperties properties;

  public CartApiController(
      CartSessionSupport sessions,
      CartService carts,
      BillingService billing,
      AppProperties properties) {
    this.sessions = sessions;
    this.carts = carts;
    this.billing = billing;
    this.properties = properties;
  }

  public record CartItemRequest(Integer itemId, Integer quantity) {}

  public record CouponRequest(String code) {}

  public record CouponHint(
      String code,
      String type,
      BigDecimal value,
      BigDecimal minSubtotal,
      BigDecimal amountRemaining,
      boolean unlocked,
      boolean applied) {}

  public record CartSnapshot(
      List<CartItem> items,
      int itemCount,
      int maxQuantityPerItem,
      BillBreakdown bill,
      String appliedCoupon,
      String couponMessage,
      List<CouponHint> couponHints,
      String message) {}

  @GetMapping
  public CartSnapshot getCart(HttpSession session) {
    return snapshot(sessions.get(session), null);
  }

  @PostMapping("/add")
  public CartSnapshot add(@RequestBody CartItemRequest req, HttpSession session) {
    if (req == null || req.itemId() == null || req.quantity() == null) {
      throw new InvalidQuantityException("Enter a valid item and quantity.");
    }
    Cart cart = sessions.get(session);
    carts.add(cart, req.itemId(), req.quantity());
    return snapshot(cart, "Added to your cart.");
  }

  @PostMapping("/update")
  public CartSnapshot update(@RequestBody CartItemRequest req, HttpSession session) {
    if (req == null || req.itemId() == null || req.quantity() == null) {
      throw new InvalidQuantityException("Enter a valid item and quantity.");
    }
    Cart cart = sessions.get(session);
    carts.update(cart, req.itemId(), req.quantity());
    return snapshot(cart, "Cart updated.");
  }

  @PostMapping("/remove")
  public CartSnapshot remove(@RequestBody CartItemRequest req, HttpSession session) {
    if (req == null || req.itemId() == null) {
      throw new InvalidQuantityException("Select an item to remove.");
    }
    Cart cart = sessions.get(session);
    carts.remove(cart, req.itemId());
    return snapshot(cart, "Item removed.");
  }

  @PostMapping("/coupon")
  public CartSnapshot applyCoupon(@RequestBody CouponRequest req, HttpSession session) {
    if (req == null || req.code() == null || req.code().isBlank()) {
      throw new InvalidCouponException("Enter a coupon code.");
    }
    Cart cart = sessions.get(session);
    String couponMsg = billing.applyCoupon(cart, req.code());
    return snapshot(cart, couponMsg);
  }

  @PostMapping("/coupon/remove")
  public CartSnapshot removeCoupon(HttpSession session) {
    Cart cart = sessions.get(session);
    String couponMsg = billing.removeCoupon(cart);
    return snapshot(cart, couponMsg);
  }

  private CartSnapshot snapshot(Cart cart, String message) {
    synchronized (cart) {
      BillBreakdown bill = billing.calculate(cart);
      String applied = cart.getAppliedCouponCode() == null ? "" : cart.getAppliedCouponCode();
      List<CouponHint> hints = buildCouponHints(bill.subtotal(), applied);
      return new CartSnapshot(
          List.copyOf(cart.getItems().values()),
          cart.itemCount(),
          properties.getMaxQuantityPerItem(),
          bill,
          applied,
          cart.getCouponMessage() == null ? "" : cart.getCouponMessage(),
          hints,
          message);
    }
  }

  private List<CouponHint> buildCouponHints(BigDecimal subtotal, String appliedCoupon) {
    List<CouponHint> hints = new ArrayList<>();
    for (Map.Entry<String, AppProperties.CouponDefinition> entry :
        properties.getCoupons().entrySet()) {
      String code = entry.getKey();
      AppProperties.CouponDefinition def = entry.getValue();
      BigDecimal min =
          def.getMinSubtotal() == null
              ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
              : def.getMinSubtotal().setScale(2, RoundingMode.HALF_UP);
      BigDecimal remaining = min.subtract(subtotal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
      boolean unlocked = remaining.signum() == 0;
      hints.add(
          new CouponHint(
              code,
              def.getType(),
              def.getValue(),
              min,
              remaining,
              unlocked,
              code.equalsIgnoreCase(appliedCoupon)));
    }
    hints.sort(Comparator.comparing(CouponHint::minSubtotal));
    return hints;
  }
}
