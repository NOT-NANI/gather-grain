package com.example.foodorder.web;

import com.example.foodorder.config.AppProperties;
import com.example.foodorder.domain.*;
import com.example.foodorder.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MenuController {
  private final MenuService menu;
  private final CartSessionSupport sessions;
  private final CartService carts;
  private final AppProperties properties;
  private final MenuMetadataService metadata;

  public MenuController(MenuService m, CartSessionSupport s, CartService c, AppProperties properties) {
    this(m, s, c, properties, null);
  }

  @Autowired
  public MenuController(
      MenuService m,
      CartSessionSupport s,
      CartService c,
      AppProperties properties,
      MenuMetadataService metadata) {
    menu = m;
    sessions = s;
    carts = c;
    this.properties = properties;
    this.metadata = metadata;
  }

  @GetMapping("/")
  public String home() {
    return "redirect:/menu";
  }

  @GetMapping("/menu")
  public String menu(
      @RequestParam(required = false) Category category, Model model, HttpSession http) {
    model.addAttribute(
        "menuByCategory",
        category == null ? menu.byCategory() : java.util.Map.of(category, menu.getMenu(category)));
    model.addAttribute("selectedCategory", category == null ? "" : category);
    model.addAttribute("cartItemCount", sessions.get(http).itemCount());
    model.addAttribute("maxQuantityPerItem", properties.getMaxQuantityPerItem());
    if (metadata != null) {
      model.addAttribute("dishMeta", metadata.all());
      var offered =
          menu.byCategory().values().stream()
              .flatMap(java.util.List::stream)
              .filter(MenuItem::inStock)
              .filter(item -> metadata.getForItem(item.id()).hasOffer())
              .toList();
      model.addAttribute("offeredItems", offered);
    }
    return "menu";
  }

  @PostMapping("/cart/add")
  public String add(
      @Valid @ModelAttribute AddToCartForm form,
      BindingResult result,
      HttpSession http,
      RedirectAttributes flash) {
    if (result.hasErrors())
      throw new com.example.foodorder.exception.InvalidQuantityException(
          "Enter a valid item and quantity.");
    carts.add(sessions.get(http), form.getItemId(), form.getQuantity());
    flash.addFlashAttribute("successMessage", "Item added to your cart.");
    return "redirect:/menu";
  }
}
