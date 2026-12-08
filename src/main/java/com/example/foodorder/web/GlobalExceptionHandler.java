package com.example.foodorder.web;

import com.example.foodorder.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.*;
import org.springframework.http.*;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(OrderNotFoundException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public String missing(OrderNotFoundException e, Model m) {
    m.addAttribute("errorMessage", e.getMessage());
    return "error";
  }

  @ExceptionHandler(FoodOrderException.class)
  public String business(FoodOrderException e, HttpServletRequest req, RedirectAttributes f) {
    log.warn("Rejected food order operation: {}", e.getMessage());
    f.addFlashAttribute("errorMessage", e.getMessage());
    String uri = req.getRequestURI();
    if (e instanceof EmptyCartException) return "redirect:/cart";
    return uri.startsWith("/cart")
        ? "redirect:/cart"
        : uri.startsWith("/checkout") ? "redirect:/checkout" : "redirect:/menu";
  }

  @ExceptionHandler({
    MethodArgumentTypeMismatchException.class,
    BindException.class,
    MissingServletRequestParameterException.class
  })
  public String badRequest(Exception e, HttpServletRequest req, RedirectAttributes f) {
    log.warn("Rejected malformed request for {}", req.getRequestURI());
    f.addFlashAttribute("errorMessage", "Please enter valid information.");
    return req.getRequestURI().startsWith("/cart")
        ? "redirect:/cart"
        : req.getRequestURI().startsWith("/checkout") ? "redirect:/checkout" : "redirect:/menu";
  }

  @ExceptionHandler(NoResourceFoundException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public String missingStatic(NoResourceFoundException e, Model m) {
    m.addAttribute("errorMessage", "That page or resource could not be found.");
    return "error";
  }

  @ExceptionHandler(AsyncRequestTimeoutException.class)
  public ResponseEntity<Void> asyncTimeout() {
    return ResponseEntity.noContent().build();
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public String unexpected(Exception e, Model m) {
    log.error("Unexpected food order failure", e);
    m.addAttribute("errorMessage", "Something went wrong. Please try again.");
    return "error";
  }
}
