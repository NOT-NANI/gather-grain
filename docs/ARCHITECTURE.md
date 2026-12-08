# Architecture Notes

This document supplements [the README](../README.md) with internal design details for concurrency, idempotency, and real-time Server-Sent Events (SSE) tracking.

## Concurrency & Session Isolation

- **Per-session Cart & Wishlist**: Each visitor's `Cart` and `wishlistItemIds` (`Set<Integer>`) live in `HttpSession`. Mutating operations in `CartService`, `BillingService`, and `WishlistApiController` synchronize on the `Cart` or `HttpSession` instance.
- **Process-wide Order Store**: `OrderService` retains the latest 20 `OrderSummary` records in a synchronized `LinkedHashMap` and evicts the oldest entry (along with its used checkout token) when capacity exceeds 20.
- **Daily Order Number Sequence**: `OrderNumberGenerator` is synchronized and formats `ORD-yyyyMMdd-NNNN` using the injected `java.time.Clock`, resetting the sequence when `LocalDate.now(clock)` advances.

## Idempotent Checkout Flow

1. `GET /checkout` calls `CheckoutService.prepare(...)`, which requires a non-empty cart and generates a `UUID` `checkoutToken` stored in `HttpSession`.
2. `POST /checkout/confirm` validates that the submitted `checkoutToken` matches the session token.
3. `OrderService.checkout(cart, token)` checks `usedTokens`. If the token was already used, it returns the previously created `OrderSummary` rather than creating a duplicate order.
4. Once `OrderSummary` is stored, the cart is cleared and `completedCheckoutOrder` is saved in the session; the next `GET /checkout` rotates the token.

## Real-Time Kitchen Tracking (SSE)

`OrderTrackingService` manages a 5-stage kitchen lifecycle (`RECEIVED` -> `PREPARING` -> `QUALITY_CHECK` -> `READY_FOR_PICKUP` -> `COMPLETED`):

- A single-threaded daemon `ScheduledExecutorService` runs every `6` seconds (`AUTO_ADVANCE_SECONDS = 6L`) and advances any active order whose `updatedAt` is at least 6 seconds behind `Instant.now(clock)`.
- `GET /api/orders/{orderNumber}/stream` registers a `SseEmitter` (180-second timeout) in `CopyOnWriteArrayList` per order number and immediately pushes the current `status` event.
- Whenever a stage advances (either automatically or via `POST /api/orders/{orderNumber}/advance`), `OrderTrackingService.broadcast(...)` pushes a `status` event to all active subscribers and completes the emitter once `COMPLETED` is reached.

## Exception Handling Separation

- `ApiExceptionHandler` (`@RestControllerAdvice(basePackages = "com.example.foodorder.web.api")`, `@Order(Ordered.HIGHEST_PRECEDENCE)`) returns JSON `ApiError(error, code, timestamp)` payloads with `400`, `404`, or `409` status codes.
- `GlobalExceptionHandler` handles MVC routes with flash redirects (`EmptyCartException` -> `/cart`, etc.) or HTML `error` views, and maps `NoResourceFoundException` to `404` and `AsyncRequestTimeoutException` (SSE timeouts) to `204 No Content`.
