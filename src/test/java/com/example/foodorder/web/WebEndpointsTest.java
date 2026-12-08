package com.example.foodorder.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.repository.InMemoryMenuRepository;
import com.example.foodorder.service.*;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.view.RedirectView;

class WebEndpointsTest {
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    AppProperties properties = new AppProperties();
    properties.setTaxRate(new java.math.BigDecimal("0.05"));
    AppProperties.CouponDefinition save10 = new AppProperties.CouponDefinition();
    save10.setType("PERCENT");
    save10.setValue(new java.math.BigDecimal("10.00"));
    save10.setMinSubtotal(new java.math.BigDecimal("300.00"));
    properties.setCoupons(java.util.Map.of("SAVE10", save10));
    var menuService = new MenuService(new InMemoryMenuRepository());
    var couponService = new CouponService(properties);
    var billing = new BillingService(properties, couponService);
    var cartService = new CartService(menuService, properties);
    var sessionSupport = new CartSessionSupport();
    var orderNumbers = new OrderNumberGenerator(java.time.Clock.systemUTC());
    var orders = new OrderService(cartService, billing, orderNumbers, java.time.Clock.systemUTC());
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new MenuController(menuService, sessionSupport, cartService, properties),
                new CartController(sessionSupport, cartService, billing, properties),
                new CheckoutController(sessionSupport, new CheckoutService(billing, orders)),
                new CheckoutConfirmController(sessionSupport, new CheckoutService(billing, orders)),
                new OrderController(orders),
                new UnexpectedTestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .setViewResolvers(new StubViewResolver())
            .build();
  }

  @Test
  void menuCartCouponCheckoutAndOrderViewsExposeTheirContracts() throws Exception {
    MockHttpSession session = new MockHttpSession();
    mockMvc
        .perform(get("/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/menu"));
    mockMvc
        .perform(get("/menu").session(session))
        .andExpect(status().isOk())
        .andExpect(view().name("menu"))
        .andExpect(model().attributeExists("menuByCategory", "selectedCategory", "cartItemCount"));
    mockMvc
        .perform(get("/menu").param("category", "STARTERS").session(session))
        .andExpect(status().isOk())
        .andExpect(
            model().attribute("selectedCategory", com.example.foodorder.domain.Category.STARTERS));
    mockMvc
        .perform(post("/cart/add").session(session).param("itemId", "5").param("quantity", "1"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/menu"))
        .andExpect(flash().attributeExists("successMessage"));
    mockMvc
        .perform(get("/cart").session(session))
        .andExpect(status().isOk())
        .andExpect(view().name("cart"))
        .andExpect(model().attributeExists("cartItems", "bill", "appliedCoupon", "couponMessage"));
    mockMvc
        .perform(post("/cart/coupon").session(session).param("code", " save10 "))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/cart"));
    var checkout =
        mockMvc
            .perform(get("/checkout").session(session))
            .andExpect(status().isOk())
            .andExpect(view().name("checkout"))
            .andExpect(model().attributeExists("cartItems", "bill", "checkoutToken"))
            .andReturn();
    String token = (String) checkout.getModelAndView().getModel().get("checkoutToken");
    String location =
        mockMvc
            .perform(post("/checkout/confirm").session(session).param("checkoutToken", token))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attributeExists("successMessage"))
            .andReturn()
            .getResponse()
            .getRedirectedUrl();
    String repeatedLocation =
        mockMvc
            .perform(post("/checkout/confirm").session(session).param("checkoutToken", token))
            .andExpect(status().is3xxRedirection())
            .andReturn()
            .getResponse()
            .getRedirectedUrl();
    org.junit.jupiter.api.Assertions.assertEquals(location, repeatedLocation);
    mockMvc
        .perform(get(location).session(session))
        .andExpect(status().isOk())
        .andExpect(view().name("order-summary"))
        .andExpect(model().attributeExists("order"));
    mockMvc
        .perform(get(location).session(session))
        .andExpect(status().isOk())
        .andExpect(view().name("order-summary"));
    mockMvc
        .perform(post("/cart/add").session(session).param("itemId", "5").param("quantity", "1"))
        .andExpect(status().is3xxRedirection());
    var secondCheckout = mockMvc.perform(get("/checkout").session(session)).andReturn();
    String secondToken = (String) secondCheckout.getModelAndView().getModel().get("checkoutToken");
    org.junit.jupiter.api.Assertions.assertNotEquals(token, secondToken);
  }

  @Test
  void invalidQuantityAndMissingOrderUseFriendlyFeedbackAnd404() throws Exception {
    MockHttpSession session = new MockHttpSession();
    mockMvc
        .perform(post("/cart/add").session(session).param("itemId", "1").param("quantity", "abc"))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("errorMessage"));
    mockMvc
        .perform(get("/order/ORD-not-real"))
        .andExpect(status().isNotFound())
        .andExpect(view().name("error"))
        .andExpect(model().attributeExists("errorMessage"));
  }

  @Test
  void cartUpdateRemovalCouponsOutOfStockAndSessionIsolationWork() throws Exception {
    MockHttpSession session = new MockHttpSession();
    mockMvc
        .perform(post("/cart/add").session(session).param("itemId", "5").param("quantity", "1"))
        .andExpect(status().is3xxRedirection());
    mockMvc
        .perform(post("/cart/update").session(session).param("itemId", "5").param("quantity", "2"))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("successMessage"));
    mockMvc
        .perform(post("/cart/coupon").session(session).param("code", "unknown"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/cart"))
        .andExpect(flash().attributeExists("errorMessage"));
    mockMvc
        .perform(post("/cart/coupon").session(session).param("code", "SAVE10"))
        .andExpect(status().is3xxRedirection());
    mockMvc
        .perform(post("/cart/coupon/remove").session(session))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("couponMessage"));
    mockMvc
        .perform(post("/cart/add").session(session).param("itemId", "4").param("quantity", "1"))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("errorMessage"));
    mockMvc
        .perform(post("/cart/remove").session(session).param("itemId", "5"))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("successMessage"));
    var emptyCart =
        mockMvc
            .perform(get("/cart").session(new MockHttpSession()))
            .andExpect(status().isOk())
            .andReturn();
    var emptyBill =
        (com.example.foodorder.domain.BillBreakdown)
            emptyCart.getModelAndView().getModel().get("bill");
    org.junit.jupiter.api.Assertions.assertEquals(
        new java.math.BigDecimal("0.00"), emptyBill.subtotal());
  }

  @Test
  void unexpectedErrorsReturnGeneric500View() throws Exception {
    mockMvc
        .perform(get("/test/unexpected"))
        .andExpect(status().isInternalServerError())
        .andExpect(view().name("error"))
        .andExpect(model().attribute("errorMessage", "Something went wrong. Please try again."));
  }

  @Test
  void invalidCheckoutTokenRedirectsWithoutCreatingAnOrder() throws Exception {
    MockHttpSession session = new MockHttpSession();
    mockMvc
        .perform(post("/checkout/confirm").session(session).param("checkoutToken", "wrong"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/checkout"))
        .andExpect(flash().attributeExists("errorMessage"));
  }

  @Test
  void emptyCheckoutRedirectsToCartWithError() throws Exception {
    mockMvc
        .perform(get("/checkout").session(new MockHttpSession()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/cart"))
        .andExpect(flash().attributeExists("errorMessage"));
  }

  @org.springframework.stereotype.Controller
  static class UnexpectedTestController {
    @org.springframework.web.bind.annotation.GetMapping("/test/unexpected")
    String fail() {
      throw new IllegalStateException("secret implementation detail");
    }
  }

  private static class StubViewResolver implements ViewResolver {
    @Override
    public View resolveViewName(String viewName, Locale locale) {
      if (viewName.startsWith("redirect:"))
        return new RedirectView(viewName.substring("redirect:".length()));
      return (model, request, response) -> {};
    }
  }
}
