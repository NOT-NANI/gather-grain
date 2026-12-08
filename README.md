# Food Ordering and Bill Management Website

A Java 17 / Spring Boot 3 backend for a server-rendered food ordering simulation. Thymeleaf is included so a later frontend can use the view contract below, but this project intentionally contains no templates, HTML, CSS, or JavaScript.

There is no database, authentication, or payment processing. The menu is fixed in memory, orders are retained in memory for the life of the application, and each visitor's cart and checkout state live in their HTTP session.

## Architecture

```text
Browser
  │ HTTP requests / view responses
  ▼
MVC controllers ──► services ──► in-memory menu repository
                         │
                         ├── session cart rules and billing
                         └── thread-safe recent-order store
```

Controllers bind request data, call services, and prepare view models. Business rules are implemented in services. Dependencies use constructor injection.

## Run

With Maven and a Java 17+ runtime available on `PATH`:

```sh
mvn spring-boot:run
mvn clean test
mvn clean verify
```

`mvn clean verify` also writes the JaCoCo report to `target/site/jacoco/index.html` and enforces at least 85% line coverage in the service package.

## Business rules

- The fixed menu contains four items in each category and four unavailable items.
- Carts are isolated by HTTP session. Quantities are from 1 through `app.max-quantity-per-item` (default 10); adding a repeated item merges into its existing line.
- Out-of-stock items are rejected when added, updated, or checked out. Removing an item is a separate action.
- Coupon codes are trimmed and case-insensitive. `SAVE10` takes 10% off at a 300.00 minimum; `FLAT50` takes 50.00 off at a 500.00 minimum. Codes and values are configurable under `app.coupons` in `application.yml`.
- Coupons are revalidated for every bill. If a cart change makes a coupon ineligible, it is removed and a message is exposed to the view. Discounts cannot exceed the subtotal.
- Billing order is subtotal, discount, taxable amount, tax, then total. Money uses `BigDecimal` and `HALF_UP` rounding to two decimal places; the default tax rate is 5% (`app.tax-rate`).
- Checkout uses a session token and Post/Redirect/Get. Repeated confirmation with the same token returns to the original recent order. A new checkout gets a new token.
- Order numbers use `ORD-yyyyMMdd-NNNN`, with a daily sequence driven by the injected `Clock`. The application retains the latest 20 orders.

## Endpoints

| Method | Path | Request fields | Result |
|---|---|---|---|
| GET | `/` | — | Redirect to `/menu` |
| GET | `/menu` | Optional `category` | `menu` view |
| POST | `/cart/add` | `itemId`, `quantity` | Add/merge item; redirect to `/menu` |
| GET | `/cart` | — | `cart` view |
| POST | `/cart/update` | `itemId`, `quantity` | Update line; redirect to `/cart` |
| POST | `/cart/remove` | `itemId` | Remove line; redirect to `/cart` |
| POST | `/cart/coupon` | `code` | Apply coupon; redirect to `/cart` |
| POST | `/cart/coupon/remove` | — | Remove coupon; redirect to `/cart` |
| GET | `/checkout` | — | `checkout` view, or redirect an empty cart to `/cart` |
| POST | `/checkout/confirm` | `checkoutToken` | Place one order; redirect to its order URL |
| GET | `/order/{orderNumber}` | — | `order-summary` view or 404 `error` view |

## View contract

| View | Model attributes | Flash attributes |
|---|---|---|
| `menu` | `menuByCategory`, `selectedCategory` (blank when unfiltered), `cartItemCount`, `maxQuantityPerItem` | `successMessage`, `errorMessage` |
| `cart` | `cartItems`, `bill`, `appliedCoupon` (blank when none), `couponMessage`, `maxQuantityPerItem` | `successMessage`, `errorMessage`, `couponMessage` |
| `checkout` | `cartItems`, `bill`, `checkoutToken` | `errorMessage` |
| `order-summary` | `order` | `successMessage` after a successful checkout |
| `error` | `errorMessage` | none |

`BillBreakdown` contains `subtotal`, `discount`, `taxableAmount`, `tax`, and `total`. `OrderSummary` contains `orderNumber`, the immutable item snapshot, `bill`, `couponCode`, and `createdAt`.

## Assumptions

Checkout session state retains the completed order number long enough for repeated confirmation to redirect to the same order; the next checkout rotates the token. Recent order storage is shared by the running application process, while cart and checkout state are per session. A restart clears all orders.
