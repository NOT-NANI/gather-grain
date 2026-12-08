package com.example.foodorder.web.api;

import com.example.foodorder.domain.Category;
import com.example.foodorder.domain.DishMetadata;
import com.example.foodorder.domain.MenuItem;
import com.example.foodorder.service.MenuMetadataService;
import com.example.foodorder.service.MenuService;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu")
public class MenuApiController {
  private final MenuService menu;
  private final MenuMetadataService metadata;

  public MenuApiController(MenuService menu) {
    this(menu, new MenuMetadataService());
  }

  @Autowired
  public MenuApiController(MenuService menu, MenuMetadataService metadata) {
    this.menu = menu;
    this.metadata = metadata;
  }

  public record DishDetailsResponse(MenuItem item, DishMetadata metadata) {}

  @GetMapping
  public List<MenuItem> list(
      @RequestParam(required = false) Category category,
      @RequestParam(required = false) String q,
      @RequestParam(required = false, defaultValue = "featured") String sort,
      @RequestParam(required = false, defaultValue = "false") boolean inStockOnly,
      @RequestParam(required = false) String dietary) {
    Stream<MenuItem> stream =
        (category == null
            ? menu.byCategory().values().stream().flatMap(List::stream)
            : menu.getMenu(category).stream());

    if (inStockOnly) {
      stream = stream.filter(MenuItem::inStock);
    }
    if (dietary != null && !dietary.isBlank() && !"all".equalsIgnoreCase(dietary)) {
      String d = dietary.trim().toLowerCase(Locale.ROOT);
      stream =
          stream.filter(
              item -> {
                DishMetadata m = metadata.getForItem(item.id());
                return switch (d) {
                  case "veg", "vegetarian" -> m.vegetarian();
                  case "special", "chef" -> m.chefSpecial();
                  case "spicy" -> m.spicy();
                  default -> true;
                };
              });
    }
    if (q != null && !q.isBlank()) {
      String query = q.trim().toLowerCase(Locale.ROOT);
      stream =
          stream.filter(
              item ->
                  item.name().toLowerCase(Locale.ROOT).contains(query)
                      || item.description().toLowerCase(Locale.ROOT).contains(query)
                      || item.category().name().toLowerCase(Locale.ROOT).contains(query));
    }

    if ("price-asc".equalsIgnoreCase(sort)) {
      stream = stream.sorted(Comparator.comparing(MenuItem::price));
    } else if ("price-desc".equalsIgnoreCase(sort)) {
      stream = stream.sorted(Comparator.comparing(MenuItem::price).reversed());
    } else if ("name".equalsIgnoreCase(sort)) {
      stream = stream.sorted(Comparator.comparing(MenuItem::name));
    }

    return stream.toList();
  }

  @GetMapping("/{id}")
  public DishDetailsResponse detail(@PathVariable int id) {
    MenuItem item = menu.getItem(id);
    return new DishDetailsResponse(item, metadata.getForItem(id));
  }
}
