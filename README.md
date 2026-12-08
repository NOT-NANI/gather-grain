# Gather & Grain

Food Ordering and Bill Management Website (Spring MVC)

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen)
![Build](https://img.shields.io/badge/Build-Maven-blue)
![Academic Project](https://img.shields.io/badge/3rd%20Semester%20Java%20Project-Successfully%20Completed-success)
[![Java CI with Maven](https://github.com/NOT-NANI/gather-grain/actions/workflows/ci.yml/badge.svg)](https://github.com/NOT-NANI/gather-grain/actions/workflows/ci.yml)

> **Academic Milestone:** Designed and built as the **3rd Semester Faculty-Assigned Java Project** — **successfully completed** with full-stack Spring MVC + REST/SSE architecture, automated JUnit 5 tests, and an 85% JaCoCo service coverage gate.

---

## Overview

Gather & Grain is a server-rendered and real-time **food ordering and bill management web application** built with Java 17, Spring Boot 3.3.5, Spring Web MVC, Thymeleaf, and vanilla JavaScript. It simulates a complete restaurant ordering workflow—browsing categorized dishes, managing a session-isolated cart with live bill calculations, applying promotional coupons, placing idempotent orders, and tracking live kitchen stages via Server-Sent Events (SSE).

---

## Screenshot Gallery

The screenshots below follow the complete end-to-end ordering journey in sequence:

| 1. Hero & Menu Landing (Light) | 2. Highlighted Offers & Deals |
|---|---|
| ![Menu Desktop](docs/screenshots/menu-desktop.png) | ![Highlighted Offers](docs/screenshots/menu-offers-grid.png) |
| *Dark Espresso hero banner, Chef's Signature card, and Filter Dock.* | *Top offers spotlight with discount ribbons, strike-through prices, and wishlist hearts.* |

| 3. Menu Categories (4-Column Grid) | 4. Dish Quick-View Modal |
|---|---|
| ![Menu Categories](docs/screenshots/menu-categories.png) | ![Dish Quick View](docs/screenshots/dish-quick-view.png) |
| *Mains and Drinks sections with dietary tags, prep times, and sold-out badges.* | *Prep time, calories, allergens, chef's note, and live quantity stepper.* |

| 5. Meal Builder (1-Click Combos) | 6. Wishlist Drawer (Saved Favourites) |
|---|---|
| ![Meal Builder](docs/screenshots/meal-builder.png) | ![Wishlist Drawer](docs/screenshots/wishlist.png) |
| *Curated combos with animated dish previews that auto-apply `SAVE10`.* | *Session-saved favourites with 1-click `Add +` move-to-cart.* |

| 7. Cart & Live Coupon Ledger | 8. Checkout & Fulfillment Options |
|---|---|
| ![Cart with Coupon](docs/screenshots/cart-coupon.png) | ![Checkout](docs/screenshots/checkout.png) |
| *Itemized bill with `SAVE10` applied and `FLAT50` unlocked chip.* | *Order review with fulfillment mode (`Dine-in`, `Pickup`, `Delivery`) and notes.* |

| 9. Interactive Payment Simulation | 10. Order Placed & Official Receipt |
|---|---|
| ![Payment Section](docs/screenshots/payment-section.png) | ![Order Placed Receipt](docs/screenshots/order-placed.png) |
| *UPI, Card (Virtual Demo Card preview), and Counter payment options.* | *Confirmed order receipt with coupon, fulfillment tags, and tax breakdown.* |

| 11. Order Summary & Live Tracker | 12. Live Kitchen Tracking (SSE) |
|---|---|
| ![Order Summary](docs/screenshots/order-summary.png) | ![Live Kitchen Tracking](docs/screenshots/live-kitchen-tracking.png) |
| *Order confirmation ticket `ORD-yyyyMMdd-NNNN` and initial kitchen stage.* | *Real-time SSE kitchen progression (`Cooking now`) with live ETA.* |

### 13. Dark Theme

![Dark Theme](docs/screenshots/dark-theme.png)
*Midnight Charcoal & Saffron dark mode persisted in `localStorage`.*

---

## Features

- **Menu Browsing & Filtering**: Browse 16 dishes across 4 categories (`STARTERS`, `MAINS`, `DRINKS`, `DESSERTS`) with highlighted offers, quick-view nutrition/allergen modal, live search, dietary chips (`All`, `Veg`, `Chef's`, `Spicy`), in-stock toggle, and sorting (`Featured`, `Price: Low to high`, `Price: High to low`, `Name: A to Z`).
- **1-Click Meal Builder**: Curated combo presets that add multiple dishes to the cart and apply `SAVE10` in one action.
- **Session-Isolated Cart & Live Drawer**: Cart state lives in `HttpSession` with `−` / `+` quantity steppers, stock validation, and a slide-over live cart drawer.
- **Demo Promo Codes & Revalidation**: Supports `SAVE10` (10% off at ₹300.00+) and `FLAT50` (₹50.00 off at ₹500.00+) as **demo promo codes**, automatically revalidating eligibility on every cart change.
- **Precision Bill Breakdown**: Calculates `subtotal`, `discount`, `taxableAmount`, `tax` (5% default), and `total` using `BigDecimal` with `HALF_UP` rounding to 2 decimal places.
- **Idempotent Checkout**: Uses a session-scoped `UUID` `checkoutToken` and Post/Redirect/Get so repeated form submissions return the original order instead of creating duplicates.
- **Checkout Preferences (Simulation)**: Supports choosing fulfillment (`Dine-in Table`, `Counter Pickup`, `Express Delivery`), simulated payment method (`UPI / Instant`, `Card`, `Pay at Counter`), special kitchen notes, and eco-cutlery preference.
- **Live Kitchen Tracking (SSE)**: Streams real-time order progress (`RECEIVED` -> `PREPARING` -> `QUALITY_CHECK` -> `READY_FOR_PICKUP` -> `COMPLETED`) over `EventSource` (`GET /api/orders/{orderNumber}/stream`) with printable receipts and 1-click reorder.
- **Wishlist**: Session-backed saved favourites (`/api/wishlist/**`) with dish card heart toggles and 1-click move-to-cart.
- **Theme & Visuals**: Light and dark themes persisted in `localStorage`, custom SVG dish illustrations (`1.svg`–`16.svg`, `fallback.svg`) and brand emblem (`favicon.svg`).
- **Dual Web + REST API**: Full Thymeleaf MVC views alongside JSON endpoints under `/api/**`.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3.5 (Spring Web MVC, Bean Validation) |
| Templating | Thymeleaf |
| Frontend | HTML5, CSS3, Vanilla JavaScript (`fetch`, `EventSource`) |
| Real-time | Spring `SseEmitter` + `ScheduledExecutorService` |
| Build & Coverage | Maven, JaCoCo (`0.8.13`, 85% service line coverage gate) |
| Testing | JUnit 5, Spring Test (`MockMvc`) |

---

## Architecture Overview

```text
Browser (Thymeleaf + app.js)
  │
  ├── MVC HTTP requests / HTML views ──► MVC Controllers (@Controller)
  │                                            │
  └── AJAX / SSE (/api/**) ────────────► REST Controllers (@RestController)
                                               │
                                               ▼
                                        Services Layer
                                  (MenuService, CartService,
                                   BillingService, CouponService,
                                   CheckoutService, OrderService,
                                   OrderTrackingService)
                                               │
                                               ▼
                                  In-Memory Stores & Session
                             (InMemoryMenuRepository, HttpSession)
```

- **Controllers (`com.example.foodorder.web`, `com.example.foodorder.web.api`)**: Bind request data, delegate to services, and return Thymeleaf views or JSON/SSE responses.
- **Services (`com.example.foodorder.service`)**: Enforce quantity, stock, coupon, billing, idempotent checkout, and kitchen tracking rules.
- **SSE Tracking**: `OrderTrackingService` registers active orders and advances stages every `6` seconds via a daemon `ScheduledExecutorService`, broadcasting `status` events to all `SseEmitter` subscribers on `GET /api/orders/{orderNumber}/stream`. See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for deeper concurrency and SSE notes.

---

## Engineering & OOP Highlights

- **Layered OOP & Dependency Injection**: Strict separation between controllers, domain records (`MenuItem`, `CartItem`, `BillBreakdown`, `OrderSummary`), services, and repository interfaces (`MenuRepository`), wired via constructor injection.
- **Financial Precision**: All prices, discounts, taxes, and totals use `BigDecimal` with `RoundingMode.HALF_UP` to 2 decimal places—avoiding floating-point rounding drift.
- **Thread Safety**: Per-session `Cart` synchronization, synchronized daily sequential order numbering (`OrderNumberGenerator`), and `ConcurrentHashMap` / `CopyOnWriteArrayList` in `OrderTrackingService`.
- **Idempotent Checkout**: One-time `UUID` `checkoutToken` prevents duplicate orders on double-clicks or browser refreshes.
- **Real-Time SSE Streaming**: Live 5-stage kitchen progression pushed over `SseEmitter` without client polling.

### Quick API Try-It (`curl`)

```sh
# Search in-stock spicy dishes
curl "http://localhost:8080/api/menu?dietary=spicy&inStockOnly=true"

# Add a dish to your session cart & apply SAVE10
curl -c cookies.txt -b cookies.txt -X POST http://localhost:8080/api/cart/add \
  -H "Content-Type: application/json" -d '{"itemId":5,"quantity":1}'
curl -c cookies.txt -b cookies.txt -X POST http://localhost:8080/api/cart/coupon \
  -H "Content-Type: application/json" -d '{"code":"SAVE10"}'
```

---

## Business Rules

| Rule | Value / Behavior (from code & `application.yml`) |
|---|---|
| Fixed menu size | 16 dishes total: 4 per category (`STARTERS`, `MAINS`, `DRINKS`, `DESSERTS`), with 4 marked out of stock (`inStock = false`) |
| Quantity per item | `1` through `app.max-quantity-per-item` (default `10`); adding an existing item merges quantities up to the cap |
| Out-of-stock handling | Rejected on add, update, and checkout (`OutOfStockException` -> HTTP `409` on API, redirect with error flash on MVC) |
| Demo coupons | `SAVE10`: `10.00%` off, min subtotal `300.00`; `FLAT50`: `50.00` flat off, min subtotal `500.00` (trimmed, case-insensitive) |
| Coupon revalidation | Re-checked on every `BillingService.calculate(cart)` call; ineligible coupons are cleared with a message; discount capped at subtotal |
| Tax & rounding | `app.tax-rate: 0.05` (5%), `BigDecimal` with `RoundingMode.HALF_UP` to 2 decimal places (`subtotal -> discount -> taxableAmount -> tax -> total`) |
| Order numbers | `ORD-yyyyMMdd-NNNN` sequential per day using injected `Clock` (`OrderNumberGenerator`) |
| Order retention | Latest `20` orders retained in memory (`OrderService`); oldest evicted FIFO along with its used checkout token |

---

## Endpoints

### Web Pages (MVC)

| Method | Path | Description |
|---|---|---|
| `GET` | `/` | Redirects to `/menu` |
| `GET` | `/menu` | Menu page (optional `?category=STARTERS\|MAINS\|DRINKS\|DESSERTS`) |
| `POST` | `/cart/add` | Adds/merges item in session cart; redirects to `/menu` |
| `GET` | `/cart` | Cart and itemized bill view |
| `POST` | `/cart/update` | Updates item quantity; redirects to `/cart` |
| `POST` | `/cart/remove` | Removes item; redirects to `/cart` |
| `POST` | `/cart/coupon` | Applies demo coupon; redirects to `/cart` |
| `POST` | `/cart/coupon/remove` | Removes applied coupon; redirects to `/cart` |
| `GET` | `/checkout` | Checkout page (redirects to `/cart` if empty) |
| `POST` | `/checkout/confirm` | Validates `checkoutToken`, places order, redirects to `/order/{orderNumber}` |
| `GET` | `/order/{orderNumber}` | Order summary, receipt, and live kitchen tracker (`404` `error` view if not found) |

### REST & SSE API (`/api/**`)

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/menu` | List/filter/sort menu (`category`, `q`, `sort`, `inStockOnly`, `dietary`) |
| `GET` | `/api/menu/{id}` | Dish details and `DishMetadata` |
| `GET` | `/api/cart` | Current session cart snapshot, bill breakdown, and coupon hints |
| `POST` | `/api/cart/add` | Add `{ itemId, quantity }` to session cart |
| `POST` | `/api/cart/update` | Update `{ itemId, quantity }` in session cart |
| `POST` | `/api/cart/remove` | Remove `{ itemId }` from session cart |
| `POST` | `/api/cart/coupon` | Apply `{ code }` to session cart |
| `POST` | `/api/cart/coupon/remove` | Remove active coupon |
| `GET` | `/api/wishlist` | Get saved wishlist items for the session |
| `POST` | `/api/wishlist/toggle` | Toggle `{ itemId }` in wishlist |
| `POST` | `/api/wishlist/remove` | Remove `{ itemId }` from wishlist |
| `POST` | `/api/wishlist/move-to-cart` | Add `{ itemId }` (qty 1) to cart and remove from wishlist |
| `GET` | `/api/orders/recent` | List retained orders with live kitchen status |
| `GET` | `/api/orders/{orderNumber}` | Get order summary and live status |
| `GET` | `/api/orders/{orderNumber}/stream` | `text/event-stream` SSE stream pushing `status` events |
| `POST` | `/api/orders/{orderNumber}/advance` | Manually advance the order to the next kitchen stage |

---

## Getting Started

### Prerequisites
- **JDK 17+** (`java -version`)
- **Maven 3.9+** (or Maven Wrapper; see note below)

### Clone & Run

```sh
git clone https://github.com/NOT-NANI/gather-grain.git
cd gather-grain
```

If Maven Wrapper (`mvnw` / `mvnw.cmd`) has been generated in the repo:

```sh
# macOS / Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

If `mvnw` is not yet present on your machine and you have Maven installed, generate it once or run Maven directly:

```sh
mvn -N wrapper:wrapper
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

### Run Tests & Coverage

```sh
./mvnw clean verify
```

---

## Configuration

Settings live in [src/main/resources/application.yml](src/main/resources/application.yml):

```yaml
app:
  tax-rate: 0.05
  max-quantity-per-item: 10
  coupons:
    SAVE10:
      type: PERCENT
      value: 10.00
      min-subtotal: 300.00
    FLAT50:
      type: FLAT
      value: 50.00
      min-subtotal: 500.00
```

- `app.tax-rate`: Decimal tax rate applied after discounts (default `0.05` = 5%).
- `app.max-quantity-per-item`: Maximum quantity allowed per cart line (default `10`).
- `app.coupons.<CODE>`: Define `type` (`PERCENT` or `FLAT`), `value`, and `min-subtotal`.

---

## Testing

Unit and `MockMvc` endpoint tests live under `src/test/java/com/example/foodorder/`:
- `FoodOrderApplicationTest`
- `service/`: `BillingServiceTest`, `CartServiceTest`, `CouponServiceTest`, `OrderServiceTest`, `OrderTrackingServiceTest`
- `web/`: `WebEndpointsTest`, `ApiEndpointsTest`

Running `./mvnw clean verify` (or `mvn clean verify`) enforces the JaCoCo rule in [pom.xml](pom.xml) requiring at least **85% line coverage** (`0.85`) on `com.example.foodorder.service` and generates the report at `target/site/jacoco/index.html`.

---

## Data and Limitations

- **No database**: Menu items are hardcoded in `InMemoryMenuRepository`; orders and tracking state live in memory and **reset when the application restarts**.
- **Session-only cart and wishlist**: Carts, checkout tokens, and wishlists are bound to the visitor's `HttpSession`.
- **Simulation only**: No user authentication, accounts, or real payment processing—the checkout payment options (`UPI / Instant`, `Card`, `Pay at Counter`) are UI simulations.

---

## Project Structure

```text
.
├── .gitignore
├── README.md
├── pom.xml
├── docs/
│   ├── ARCHITECTURE.md
│   └── screenshots/
└── src/
    ├── main/
    │   ├── java/com/example/foodorder/
    │   │   ├── config/          # AppProperties, ClockConfig
    │   │   ├── domain/          # Records & entities (Cart, MenuItem, OrderSummary, etc.)
    │   │   ├── exception/       # Domain exceptions
    │   │   ├── repository/      # MenuRepository & InMemoryMenuRepository
    │   │   ├── service/         # Cart, Billing, Coupon, Checkout, Order & Tracking services
    │   │   └── web/             # MVC controllers & REST/SSE controllers under api/
    │   └── resources/
    │       ├── application.yml
    │       ├── static/          # css/, js/, images/dishes/, images/favicon.svg
    │       └── templates/       # menu.html, cart.html, checkout.html, order-summary.html, error.html
    └── test/
        ├── java/com/example/foodorder/
        └── resources/
```

---

## Future Improvements

- Persist menu, orders, and user wishlists to PostgreSQL with Spring Data JPA and Flyway migrations.
- Add user accounts/authentication and order history across sessions.
- Integrate a real payment gateway (such as Razorpay or Stripe test mode) for checkout.
- Generate and commit the Maven Wrapper (`mvn -N wrapper:wrapper`) from a machine with Maven installed.

---

## License & Author

- **License**: Not yet selected (add a `LICENSE` file once chosen).
- **Author**: CHIRIVELU REVANTH KUMAR — [GitHub (@NOT-NANI)](https://github.com/NOT-NANI) · `[Your College]`
