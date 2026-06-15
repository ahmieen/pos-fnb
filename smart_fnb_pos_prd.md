# Smart F&B POS System — Comprehensive Project Specification

This document serves as a complete Product Requirement Document (PRD) and Technical Specification blueprint. It is designed to be fed directly into an AI code agent or development assistant to scaffold, design, and build the application architecture.

---

## Technical Stack Architecture

* **Frontend:** React (TypeScript) or Angular, built with a component-driven architecture, utilizing a responsive layout suitable for 10-inch tablets, desktop terminals, and mobile devices (QR ordering).
* **Backend:** Java / Kotlin + Spring Boot (v3.x), utilizing Spring WebFlux/Executor services for high-concurrency request handling, Spring Security for Role-Based Access Control (RBAC), and Hibernate/JPA.
* **Database:** MySQL (v8.0), optimized with transactional isolation layers and relational constraints for rigorous auditing.

---

## 1. Core Foundational Features

### 1.1 Order Taking Engine
* **Functional Requirement:** A fast, multi-category menu browsing interface with persistent state management for active carts. 
* **Technical Detail:** Implement support for item modifiers (e.g., sweetness levels, extra toppings) and dynamic pricing rules. The cart must support real-time total, tax, and service charge calculations on the frontend before hitting the server.

### 1.2 Cash Payment & Transaction Core
* **Functional Requirement:** Process standard cash transactions, calculate cash received, change/balance due, and trigger physical cash drawer opens.
* **Technical Detail:** Every payment must generate a unique, non-sequential, secure Transaction ID (e.g., Snowflake ID or UUIDv7 for time-sorting). The schema must explicitly store `amount_due`, `amount_tendered`, and `change_returned` to protect against financial discrepancies.

### 1.3 High-Resilience Queue Number System (Server Crash Prevention)
* **Functional Requirement:** Prevent server failure during sudden traffic spikes (e.g., lunch crowds or viral marketing rushes) by throttling backend hits.
* **Technical Detail:** Do not process order writing synchronously to the main thread. Implement an asynchronous message broker or internal memory queue (like Spring Boot's internal `ThreadPoolTaskExecutor` or Redis backing) to issue immediate sequentially generated queuing numbers to customers. The server drops orders into a database ingestion worker queue, acknowledging the receipt to the client immediately and decoupling database writes from the client request loop.

### 1.4 Receipt Structure Requirements
* **Functional Requirement:** A layout schema optimized for standard 80mm thermal receipt printers.
* **Technical Detail:** Data payload must strictly output JSON formatting structured with:
    * `restaurant_name`, `branch_location`, `tax_id`.
    * `transaction_id`, `timestamp`, `cashier_id`.
    * Line items array: `[{item_name, quantity, unit_price, total_price}]`.
    * Summary blocks: `subtotal`, `service_charge`, `tax_amount`, `grand_total`.
    * Payment blocks: `payment_method` (Cash), `payment_received`, `payment_balance`.

### 1.5 Advanced Bill Splitting
* **Functional Requirement:** Allow customers seated at a single table to divide their bills flexibly.
* **Technical Detail:** Provide two backend algorithms:
    * *Split by Amount:* Divide the total bill equally by $N$ individuals.
    * *Split by Item:* Selectively move specific order items to distinct sub-receipts. The backend must ensure that the sum of all sub-receipt balances matches the parent transaction total exactly before allowing any single sub-bill to complete processing.

### 1.6 Integrated Booking & Reservation System
* **Functional Requirement:** Manage future table bookings, prevent double-booking conflicts, and handle customer check-ins.
* **Technical Detail:** Maintain a reservation table with indexed `reservation_date`, `time_slot`, and `assigned_table_id` parameters. Implement a database row-level locking mechanism (`SELECT ... FOR UPDATE`) during slot allocation to guarantee zero double-booking occurrences during high concurrent API calls.

---

## 2. Table Turnover & Pacing Features

### 2.1 Dynamic Floor Plan & Status Tracking
* **Functional Requirement:** A visual representation of the restaurant layout tracking table lifecycles.
* **Technical Detail:** Store table coordinates and states in MySQL. Define an explicit state-machine enum for table states: `EMPTY`, `OCCUPIED`, `ORDERED`, `BILL_REQUESTED`, `CLEANING`. Frontends must poll via WebSockets or long-polling to instantly change table highlights across all active staff devices.

### 2.2 Live Waitlist with Automated Notifications
* **Functional Requirement:** Manage walk-in queues when tables are filled.
* **Technical Detail:** When a table transitions from `BILL_REQUESTED` to `CLEANING`, the system evaluates the waitlist queue. It handles integration hooks for third-party communication gateways (e.g., Twilio or WhatsApp Business API) to send an automated webhook payload notifying the next matching customer party size.

### 2.3 Self-Service QR Order & Pay
* **Functional Requirement:** Customers order from their own mobile browsers without waiting for staff.
* **Technical Detail:** Build a public, lightweight web route that reads encoded parameters within a table-specific URL (e.g., `/order?table=B3&token=secure_hash`). The token validates that the user is physically present at the venue. Orders flow into the table's active session database state automatically.

---

## 3. Kitchen Efficiency & Optimization

### 3.1 Digital Kitchen Display System (KDS)
* **Functional Requirement:** Eliminate paper tickets with an interactive status screen for kitchen preparation lines.
* **Technical Detail:** The backend emits real-time order payloads over a WebSocket connection (`/topic/kitchen`). The KDS groups items by order time and visualizes preparation timers.

### 3.2 Intelligent Course Pacing & Station Routing
* **Functional Requirement:** Split single orders automatically to appropriate preparation areas while calculating optimal production times.
* **Technical Detail:** The system must evaluate the structural tags of menu items. Drinks are routed to the bar KDS, appetizers to the cold station, and steaks to the grill. Implement an algorithm that checks target prep durations; for instance, do not dispatch a 3-minute salad to the prep screen until a 15-minute steak on the same ticket has been cooking for 12 minutes, aligning table service pacing.

### 3.3 Target Threshold & Bottleneck Alerts
* **Functional Requirement:** Flags orders that are exceeding standard kitchen preparation times.
* **Technical Detail:** Every item type holds a `target_prep_minutes` property. A background cron job or event listener checks unfulfilled KDS tickets. If current time minus order creation time exceeds the target threshold, the KDS UI shifts status to an urgent state and fires an administrative webhook notification to the floor supervisor terminal.

---

## 4. Market Competitiveness Features

### 4.1 Omnichannel Delivery Aggregator Middleware
* **Functional Requirement:** Consolidate external orders (e.g., GrabFood, Foodpanda) into a single screen, removing the need for multiple device tablets.
* **Technical Detail:** Design an open-facing endpoint controller `/api/v1/orders/webhook/{provider}` capable of sanitizing and standardizing incoming third-party JSON order schemas into your system's native unified database schema format before pushing it to the KDS pipeline.

### 4.2 Recipe-Level Inventory Management
* **Functional Requirement:** Automated deduction of raw ingredients based on live item consumption.
* **Technical Detail:** Design a many-to-many relationship linking menu items to raw materials via a `Recipe` lookup table:
    * `MenuItem (ID, Name)` -> `Recipe (MenuItem_ID, Ingredient_ID, Quantity_Used)` -> `Inventory (Ingredient_ID, Stock_Qty, Unit, Reorder_Level)`.
    * Every completed order execution executes a transactional database trigger to deduct the raw quantities. If `Stock_Qty` falls below `Reorder_Level`, flag a reactive notification warning to management.

### 4.3 Digital Wallet & Localized QR Gateway Integration
* **Functional Requirement:** Support credit cards, debit cards, and unified local QR scanning (e.g., DuitNow / TNG / regional e-wallets).
* **Technical Detail:** Implement standard payment gateway webhooks (e.g., Stripe, Adyen, or localized providers). The payment flow status machine must process from `PENDING_PAYMENT` to `SUCCESS` via an asynchronous callback verification loop before executing receipt finalization logic.

### 4.4 Advanced Management Reporting & Analytics
* **Functional Requirement:** Comprehensive data dashboard charting financial health, performance bottlenecks, and sales trends.
* **Technical Detail:** Write optimized SQL aggregation queries using native grouping methods (`GROUP BY`, `SUM`, `AVG`) to compute hourly sales performance, staff turnover speed, and high-margin vs. high-volume matrix patterns. Expose these metrics via restricted, administrative backend endpoints.

### 4.5 Offline Fallback Resilience (Critical)
* **Functional Requirement:** Protect restaurant functionality against active internet connectivity failures.
* **Technical Detail:** Implement an offline architecture strategy on client devices:
    * Use browser **IndexedDB** or local client storage to hold current active menus and cache generated offline orders.
    * Equip the frontend client with an automated connectivity checker. While network status is dead, append a flag `is_offline = true` to generated transactions and print locally over LAN to the kitchen via direct TCP/IP network protocol wrapper logic.
    * Upon connection re-establishment, a synchronization loop executes to resolve, bulk-insert, and sync the offline client cache datasets into the centralized cloud MySQL server using idempotent keys to eliminate duplicated rows.

---

## 5. Master Entity Database ERD Outline

When designing the schema, prioritize these relationships:

* `users` / `employees` (RBAC controls for Cashier, Waiter, Kitchen Staff, Admin).
* `tables` (Capacity, layout position, status).
* `reservations` (Linked to `tables` and customer contact fields).
* `menu_items` (Linked via categories, modifiers, and recipe components).
* `orders` -> `order_items` (Main transactional headers tracking state and queue numbers).
* `transactions` (Linked directly to finalized orders, capturing detailed auditing metrics).
* `inventory` (Tracking raw ingredients, unit measurements, and alert levels).
