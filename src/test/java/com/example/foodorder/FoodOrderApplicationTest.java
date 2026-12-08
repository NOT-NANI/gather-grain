package com.example.foodorder;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.foodorder.domain.Category;
import com.example.foodorder.service.CouponService;
import com.example.foodorder.service.MenuService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FoodOrderApplicationTest {
  @Autowired private MenuService menu;
  @Autowired private CouponService coupons;

  @Test
  void applicationContextStartsWithSeedMenu() {
    assertThat(menu.getMenu(null)).hasSize(16);
    assertThat(menu.byCategory())
        .containsKeys(Category.STARTERS, Category.MAINS, Category.DRINKS, Category.DESSERTS)
        .allSatisfy((category, items) -> assertThat(items).hasSizeGreaterThanOrEqualTo(4));
    assertThat(menu.getMenu(null).stream().filter(item -> !item.inStock()).count())
        .isGreaterThanOrEqualTo(3);
    assertThat(menu.getMenu(null))
        .allSatisfy(item -> assertThat(item.price().scale()).isEqualTo(2));
    assertThat(coupons.validate("save10", new BigDecimal("300.00")).code()).isEqualTo("SAVE10");
  }
}
