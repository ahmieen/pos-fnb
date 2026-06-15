package com.smartfnb.pos.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An order header with its line items and server-computed totals (PRD 1.1). */
@Entity
@Table(name = "orders")
public class Order {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "queue_number", nullable = false)
  private int queueNumber;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OrderStatus status;

  @Column(nullable = false, length = 3)
  private String currency;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal subtotal;

  @Column(name = "service_charge", nullable = false, precision = 19, scale = 4)
  private BigDecimal serviceCharge;

  @Column(name = "tax_amount", nullable = false, precision = 19, scale = 4)
  private BigDecimal taxAmount;

  @Column(name = "grand_total", nullable = false, precision = 19, scale = 4)
  private BigDecimal grandTotal;

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<OrderItem> items = new ArrayList<>();

  protected Order() {
    // for JPA
  }

  public Order(int queueNumber, LocalDate businessDate, String currency) {
    this.queueNumber = queueNumber;
    this.businessDate = businessDate;
    this.currency = currency;
    this.status = OrderStatus.CREATED;
  }

  public void addItem(OrderItem item) {
    items.add(item);
  }

  public void applyTotals(
      BigDecimal subtotal, BigDecimal serviceCharge, BigDecimal taxAmount, BigDecimal grandTotal) {
    this.subtotal = subtotal;
    this.serviceCharge = serviceCharge;
    this.taxAmount = taxAmount;
    this.grandTotal = grandTotal;
  }

  public void markPaid() {
    this.status = OrderStatus.PAID;
  }

  public Long getId() {
    return id;
  }

  public int getQueueNumber() {
    return queueNumber;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public String getCurrency() {
    return currency;
  }

  public BigDecimal getSubtotal() {
    return subtotal;
  }

  public BigDecimal getServiceCharge() {
    return serviceCharge;
  }

  public BigDecimal getTaxAmount() {
    return taxAmount;
  }

  public BigDecimal getGrandTotal() {
    return grandTotal;
  }

  public List<OrderItem> getItems() {
    return Collections.unmodifiableList(items);
  }
}
