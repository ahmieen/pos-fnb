-- V2__orders_and_payments.sql — order taking, queue numbers, and payment transactions.
-- PRD 1.1 / 1.2 / 1.3 / 4.3. Money DECIMAL(19,4). Timestamps DATETIME(6) UTC.

-- Simple named counters (e.g. the daily order queue) updated under a pessimistic row lock.
CREATE TABLE counters (
  name  VARCHAR(50) NOT NULL,
  value BIGINT      NOT NULL,
  PRIMARY KEY (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO counters (name, value) VALUES ('order_queue', 0);

CREATE TABLE orders (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  queue_number   INT           NOT NULL,
  business_date  DATE          NOT NULL,
  status         VARCHAR(20)   NOT NULL,
  currency       VARCHAR(3)    NOT NULL DEFAULT 'MYR',
  subtotal       DECIMAL(19,4) NOT NULL,
  service_charge DECIMAL(19,4) NOT NULL,
  tax_amount     DECIMAL(19,4) NOT NULL,
  grand_total    DECIMAL(19,4) NOT NULL,
  created_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  created_by     VARCHAR(100)  NULL,
  PRIMARY KEY (id),
  KEY idx_orders_business_date (business_date),
  KEY idx_orders_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE order_items (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  order_id     BIGINT        NOT NULL,
  menu_item_id BIGINT        NOT NULL,
  item_name    VARCHAR(150)  NOT NULL,
  unit_price   DECIMAL(19,4) NOT NULL,
  quantity     INT           NOT NULL,
  line_total   DECIMAL(19,4) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_order_items_order (order_id),
  KEY idx_order_items_menu_item (menu_item_id),
  CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
  CONSTRAINT fk_order_items_menu_item FOREIGN KEY (menu_item_id) REFERENCES menu_items (id),
  CONSTRAINT chk_order_items_qty_pos CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE transactions (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  txn_ref         VARCHAR(40)   NOT NULL,
  order_id        BIGINT        NOT NULL,
  status          VARCHAR(20)   NOT NULL,
  payment_method  VARCHAR(20)   NOT NULL,
  amount_due      DECIMAL(19,4) NOT NULL,
  amount_tendered DECIMAL(19,4) NULL,
  change_returned DECIMAL(19,4) NULL,
  gateway_ref     VARCHAR(100)  NULL,
  is_offline      BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  created_by      VARCHAR(100)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_transactions_ref (txn_ref),
  KEY idx_transactions_order (order_id),
  CONSTRAINT fk_transactions_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
