-- V1__init.sql — initial schema for the Smart F&B POS.
-- InnoDB / utf8mb4. Money stored as DECIMAL(19,4) (CLAUDE.md §5). Timestamps DATETIME(6) UTC.

-- ---------------------------------------------------------------------------
-- Menu domain (PRD 1.1 / 4.2)
-- ---------------------------------------------------------------------------
CREATE TABLE menu_categories (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  name          VARCHAR(100) NOT NULL,
  display_order INT          NOT NULL DEFAULT 0,
  active        BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  created_by    VARCHAR(100) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_menu_categories_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE menu_items (
  id                  BIGINT        NOT NULL AUTO_INCREMENT,
  category_id         BIGINT        NOT NULL,
  name                VARCHAR(150)  NOT NULL,
  description         VARCHAR(500)  NULL,
  price               DECIMAL(19,4) NOT NULL,
  currency            VARCHAR(3)    NOT NULL DEFAULT 'MYR',
  -- Station routing for the KDS (PRD 3.2): BAR | COLD | GRILL | KITCHEN.
  station             VARCHAR(20)   NOT NULL DEFAULT 'KITCHEN',
  -- Target preparation time used for bottleneck alerts (PRD 3.3).
  target_prep_minutes INT           NOT NULL DEFAULT 10,
  available           BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  created_by          VARCHAR(100)  NULL,
  PRIMARY KEY (id),
  KEY idx_menu_items_category (category_id),
  KEY idx_menu_items_available (available),
  CONSTRAINT fk_menu_items_category FOREIGN KEY (category_id) REFERENCES menu_categories (id),
  CONSTRAINT chk_menu_items_price_nonneg CHECK (price >= 0),
  CONSTRAINT chk_menu_items_prep_pos CHECK (target_prep_minutes > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
