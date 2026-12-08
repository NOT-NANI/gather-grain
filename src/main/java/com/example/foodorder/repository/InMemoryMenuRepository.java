package com.example.foodorder.repository;

import com.example.foodorder.domain.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryMenuRepository implements MenuRepository {
  private final List<MenuItem> items =
      List.of(
          new MenuItem(
              1,
              "Garlic Bread",
              "Toasted bread with garlic butter",
              Category.STARTERS,
              new BigDecimal("120.00"),
              true),
          new MenuItem(
              2,
              "Tomato Soup",
              "Classic tomato soup",
              Category.STARTERS,
              new BigDecimal("150.00"),
              true),
          new MenuItem(
              3,
              "Paneer Tikka",
              "Chargrilled paneer",
              Category.STARTERS,
              new BigDecimal("260.00"),
              true),
          new MenuItem(
              4,
              "Veg Spring Rolls",
              "Crispy vegetable rolls",
              Category.STARTERS,
              new BigDecimal("180.00"),
              false),
          new MenuItem(
              5,
              "Veg Biryani",
              "Fragrant rice and vegetables",
              Category.MAINS,
              new BigDecimal("320.00"),
              true),
          new MenuItem(
              6,
              "Butter Chicken",
              "Chicken in tomato gravy",
              Category.MAINS,
              new BigDecimal("420.00"),
              true),
          new MenuItem(
              7,
              "Margherita Pizza",
              "Tomato, basil and mozzarella",
              Category.MAINS,
              new BigDecimal("380.00"),
              true),
          new MenuItem(
              8,
              "Grilled Fish",
              "Herb grilled seasonal fish",
              Category.MAINS,
              new BigDecimal("520.00"),
              false),
          new MenuItem(
              9,
              "Sparkling Water",
              "Chilled sparkling water",
              Category.DRINKS,
              new BigDecimal("80.00"),
              true),
          new MenuItem(
              10,
              "Mango Lassi",
              "Yogurt and mango drink",
              Category.DRINKS,
              new BigDecimal("110.00"),
              true),
          new MenuItem(
              11,
              "Masala Chai",
              "Spiced Indian tea",
              Category.DRINKS,
              new BigDecimal("60.00"),
              true),
          new MenuItem(
              12,
              "Fresh Lime Soda",
              "Fresh lime and soda",
              Category.DRINKS,
              new BigDecimal("90.00"),
              false),
          new MenuItem(
              13,
              "Gulab Jamun",
              "Warm syrup-soaked dumplings",
              Category.DESSERTS,
              new BigDecimal("140.00"),
              true),
          new MenuItem(
              14,
              "Chocolate Brownie",
              "Chocolate brownie",
              Category.DESSERTS,
              new BigDecimal("190.00"),
              true),
          new MenuItem(
              15,
              "Kulfi",
              "Traditional frozen dessert",
              Category.DESSERTS,
              new BigDecimal("130.00"),
              true),
          new MenuItem(
              16,
              "Cheesecake",
              "Creamy baked cheesecake",
              Category.DESSERTS,
              new BigDecimal("240.00"),
              false));
  private final Map<Integer, MenuItem> itemsById =
      items.stream()
          .collect(
              java.util.stream.Collectors.toUnmodifiableMap(MenuItem::id, item -> item));

  @Override
  public Optional<MenuItem> findById(int id) {
    return Optional.ofNullable(itemsById.get(id));
  }

  @Override
  public List<MenuItem> findAll() {
    return items;
  }
}
