package com.example.foodorder.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.repository.InMemoryMenuRepository;
import com.example.foodorder.service.BillingService;
import com.example.foodorder.service.CartService;
import com.example.foodorder.service.CouponService;
import com.example.foodorder.service.MenuService;
import com.example.foodorder.service.OrderNumberGenerator;
import com.example.foodorder.service.OrderService;
import com.example.foodorder.service.OrderTrackingService;
import com.example.foodorder.web.api.ApiExceptionHandler;
import com.example.foodorder.web.api.CartApiController;
import com.example.foodorder.web.api.MenuApiController;
import com.example.foodorder.web.api.OrderApiController;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ApiEndpointsTest {
  private MockMvc mockMvc;
  private OrderTrackingService tracking;

  @BeforeEach
  void setUp() {
    AppProperties properties = new AppProperties();
    properties.setTaxRate(new BigDecimal("0.05"));
    AppProperties.CouponDefinition save10 = new AppProperties.CouponDefinition();
    save10.setType("PERCENT");
    save10.setValue(new BigDecimal("10.00"));
    save10.setMinSubtotal(new BigDecimal("300.00"));
    properties.setCoupons(Map.of("SAVE10", save10));

    MenuService menuService = new MenuService(new InMemoryMenuRepository());
    CouponService couponService = new CouponService(properties);
    BillingService billing = new BillingService(properties, couponService);
    CartService cartService = new CartService(menuService, properties);
    CartSessionSupport sessionSupport = new CartSessionSupport();
    OrderService orders =
        new OrderService(
            cartService, billing, new OrderNumberGenerator(Clock.systemUTC()), Clock.systemUTC());
    tracking = new OrderTrackingService(Clock.systemUTC());

    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new MenuApiController(menuService),
                new CartApiController(sessionSupport, cartService, billing, properties),
                new OrderApiController(orders, tracking))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();
  }

  @AfterEach
  void tearDown() {
    if (tracking != null) {
      tracking.shutdown();
    }
  }

  @Test
  void menuAndCartApisSupportSearchAddUpdateCouponAndRemove() throws Exception {
    MockHttpSession session = new MockHttpSession();

    mockMvc
        .perform(get("/api/menu").param("q", "biryani").param("inStockOnly", "true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Veg Biryani"));

    mockMvc
        .perform(
            post("/api/cart/add")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":5,\"quantity\":1}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itemCount").value(1))
        .andExpect(jsonPath("$.bill.subtotal").value(320.0));

    mockMvc
        .perform(
            post("/api/cart/coupon")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"SAVE10\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.appliedCoupon").value("SAVE10"))
        .andExpect(jsonPath("$.bill.discount").value(32.0));

    mockMvc
        .perform(
            post("/api/cart/add")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":4,\"quantity\":1}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));
  }
}
