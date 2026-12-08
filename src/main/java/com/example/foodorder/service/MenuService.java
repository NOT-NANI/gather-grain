package com.example.foodorder.service;

import com.example.foodorder.domain.Category;
import com.example.foodorder.domain.MenuItem;
import com.example.foodorder.exception.ItemNotFoundException;
import com.example.foodorder.repository.MenuRepository;
import java.util.EnumMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class MenuService {
  private final MenuRepository repository;

  public MenuService(MenuRepository repository) {
    this.repository = repository;
  }

  /** Returns all menu items or the items in the requested category. */
  public List<MenuItem> getMenu(Category category) {
    return repository.findAll().stream()
        .filter(item -> category == null || item.category() == category)
        .toList();
  }

  /** Finds a menu item by ID. @throws ItemNotFoundException when the ID is unknown. */
  public MenuItem getItem(int id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ItemNotFoundException("Menu item was not found."));
  }

  /** Returns the menu grouped by category. */
  public Map<Category, List<MenuItem>> byCategory() {
    EnumMap<Category, List<MenuItem>> grouped = getMenu(null).stream()
        .collect(
            Collectors.groupingBy(
                MenuItem::category, () -> new EnumMap<>(Category.class), Collectors.toList()));
    grouped.replaceAll((category, items) -> List.copyOf(items));
    return Collections.unmodifiableMap(grouped);
  }
}
