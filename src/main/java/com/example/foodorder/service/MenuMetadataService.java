package com.example.foodorder.service;

import com.example.foodorder.domain.DishMetadata;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class MenuMetadataService {
  private static final DishMetadata DEFAULT_META =
      new DishMetadata(
          10, 320, true, false, false, List.of(), "Prepared fresh to order in our open kitchen.");

  private final Map<Integer, DishMetadata> metadataById =
      Map.ofEntries(
          Map.entry(
              1,
              new DishMetadata(
                  7,
                  260,
                  true,
                  false,
                  false,
                  List.of("Gluten", "Dairy"),
                  "Stone-baked baguette brushed with roasted garlic & herb butter.")),
          Map.entry(
              2,
              new DishMetadata(
                  8,
                  180,
                  true,
                  false,
                  false,
                  List.of("Dairy"),
                  "Slow-simmered vine tomatoes finished with sweet basil cream.")),
          Map.entry(
              3,
              new DishMetadata(
                  14,
                  390,
                  true,
                  true,
                  true,
                  List.of("Dairy"),
                  "Charred over glowing embers with Kashmiri chili & mint chutney.",
                  "13% OFF",
                  new BigDecimal("300.00"))),
          Map.entry(
              4,
              new DishMetadata(
                  10,
                  290,
                  true,
                  false,
                  false,
                  List.of("Gluten", "Soy"),
                  "Crisp julienned vegetables wrapped in delicate pastry.")),
          Map.entry(
              5,
              new DishMetadata(
                  16,
                  520,
                  true,
                  true,
                  true,
                  List.of("Dairy"),
                  "Aged basmati layered with saffron, caramelized onions & raita.",
                  "16% OFF · SAVE10",
                  new BigDecimal("380.00"))),
          Map.entry(
              6,
              new DishMetadata(
                  18,
                  610,
                  false,
                  true,
                  false,
                  List.of("Dairy", "Tree Nuts"),
                  "24-hour marinated tandoori chicken in velvety fenugreek tomato gravy.",
                  "16% OFF · SAVE10",
                  new BigDecimal("500.00"))),
          Map.entry(
              7,
              new DishMetadata(
                  14,
                  540,
                  true,
                  false,
                  false,
                  List.of("Gluten", "Dairy"),
                  "Hand-stretched sourdough crust with San Marzano sauce & fior di latte.")),
          Map.entry(
              8,
              new DishMetadata(
                  16,
                  430,
                  false,
                  true,
                  false,
                  List.of("Fish"),
                  "Pan-seared catch of the day with lemon caper herb oil.")),
          Map.entry(
              9,
              new DishMetadata(
                  2,
                  0,
                  true,
                  false,
                  false,
                  List.of(),
                  "Chilled mineral sparkling water served with a twist of citrus.")),
          Map.entry(
              10,
              new DishMetadata(
                  4,
                  210,
                  true,
                  true,
                  false,
                  List.of("Dairy"),
                  "Alphonso mango blended with house-cultured yogurt & cardamom.")),
          Map.entry(
              11,
              new DishMetadata(
                  5,
                  110,
                  true,
                  false,
                  false,
                  List.of("Dairy"),
                  "Crushed green cardamom, ginger root & Assam leaf simmered to order.")),
          Map.entry(
              12,
              new DishMetadata(
                  3,
                  70,
                  true,
                  false,
                  false,
                  List.of(),
                  "Hand-pressed Gondhoraj lime with chilled soda & rock salt.")),
          Map.entry(
              13,
              new DishMetadata(
                  6,
                  310,
                  true,
                  false,
                  false,
                  List.of("Dairy", "Gluten"),
                  "Golden khoya dumplings steeped in warm rose-saffron syrup.")),
          Map.entry(
              14,
              new DishMetadata(
                  6,
                  380,
                  true,
                  true,
                  false,
                  List.of("Dairy", "Gluten", "Eggs"),
                  "70% dark Belgian chocolate fudge brownie with flaky sea salt.",
                  "14% OFF",
                  new BigDecimal("220.00"))),
          Map.entry(
              15,
              new DishMetadata(
                  3,
                  240,
                  true,
                  false,
                  false,
                  List.of("Dairy", "Tree Nuts"),
                  "Slow-reduced malai kulfi studded with roasted pistachio.")),
          Map.entry(
              16,
              new DishMetadata(
                  5,
                  420,
                  true,
                  true,
                  false,
                  List.of("Dairy", "Gluten", "Eggs"),
                  "Caramelized Basque-style baked cheesecake with vanilla bean.")));

  public DishMetadata getForItem(int itemId) {
    return metadataById.getOrDefault(itemId, DEFAULT_META);
  }

  public Map<Integer, DishMetadata> all() {
    return metadataById;
  }
}
