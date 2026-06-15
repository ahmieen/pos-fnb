package com.smartfnb.pos.order;

import com.smartfnb.pos.common.Counter;
import com.smartfnb.pos.common.Money;
import com.smartfnb.pos.common.config.PosPricingProperties;
import com.smartfnb.pos.common.exception.NotFoundException;
import com.smartfnb.pos.menu.MenuItem;
import com.smartfnb.pos.menu.MenuItemRepository;
import com.smartfnb.pos.order.dto.CreateOrderRequest;
import com.smartfnb.pos.order.dto.OrderItemResponse;
import com.smartfnb.pos.order.dto.OrderResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Order taking: builds orders, computes authoritative totals, assigns queue numbers (PRD 1.1/1.3). */
@Service
@RequiredArgsConstructor
public class OrderService {

  private static final String QUEUE_COUNTER = "order_queue";

  private final MenuItemRepository menuItemRepository;
  private final OrderRepository orderRepository;
  private final PosPricingProperties pricing;
  private final Clock clock;

  @PersistenceContext private EntityManager entityManager;

  @Transactional
  public OrderResponse createOrder(CreateOrderRequest request) {
    int queueNumber = nextQueueNumber();
    Order order = new Order(queueNumber, LocalDate.now(clock), pricing.currency());

    BigDecimal subtotal = BigDecimal.ZERO;
    for (CreateOrderRequest.Line line : request.items()) {
      MenuItem menuItem =
          menuItemRepository
              .findById(line.menuItemId())
              .orElseThrow(
                  () -> new NotFoundException("Menu item " + line.menuItemId() + " not found"));
      if (!menuItem.isAvailable()) {
        throw new IllegalArgumentException("Menu item '" + menuItem.getName() + "' is not available");
      }
      BigDecimal unitPrice = Money.normalize(menuItem.getPrice());
      BigDecimal lineTotal = Money.normalize(unitPrice.multiply(BigDecimal.valueOf(line.quantity())));
      order.addItem(
          new OrderItem(
              order, menuItem.getId(), menuItem.getName(), unitPrice, line.quantity(), lineTotal));
      subtotal = subtotal.add(lineTotal);
    }

    subtotal = Money.normalize(subtotal);
    BigDecimal serviceCharge = Money.normalize(subtotal.multiply(pricing.serviceChargeRate()));
    BigDecimal taxAmount =
        Money.normalize(subtotal.add(serviceCharge).multiply(pricing.taxRate()));
    BigDecimal grandTotal = Money.normalize(subtotal.add(serviceCharge).add(taxAmount));
    order.applyTotals(subtotal, serviceCharge, taxAmount, grandTotal);

    return toResponse(orderRepository.save(order));
  }

  @Transactional(readOnly = true)
  public OrderResponse getOrder(Long id) {
    return orderRepository
        .findWithItemsById(id)
        .map(this::toResponse)
        .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
  }

  private int nextQueueNumber() {
    Counter counter =
        entityManager.find(Counter.class, QUEUE_COUNTER, LockModeType.PESSIMISTIC_WRITE);
    if (counter == null) {
      throw new IllegalStateException("Missing counter row: " + QUEUE_COUNTER);
    }
    long next = counter.getValue() + 1;
    counter.setValue(next);
    return (int) next;
  }

  private OrderResponse toResponse(Order order) {
    List<OrderItemResponse> items = new ArrayList<>();
    for (OrderItem item : order.getItems()) {
      items.add(
          new OrderItemResponse(
              item.getMenuItemId(),
              item.getItemName(),
              Money.toCents(item.getUnitPrice()),
              item.getQuantity(),
              Money.toCents(item.getLineTotal())));
    }
    return new OrderResponse(
        order.getId(),
        order.getQueueNumber(),
        order.getStatus().name(),
        order.getCurrency(),
        Money.toCents(order.getSubtotal()),
        Money.toCents(order.getServiceCharge()),
        Money.toCents(order.getTaxAmount()),
        Money.toCents(order.getGrandTotal()),
        items);
  }
}
