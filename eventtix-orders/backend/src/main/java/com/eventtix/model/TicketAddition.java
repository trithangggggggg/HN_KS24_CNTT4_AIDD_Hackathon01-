package com.eventtix.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "ticket_additions")
public class TicketAddition {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(nullable = false)
  private Long orderId;
  private int oldQuantity;
  private int newQuantity;
  private int addedTickets;
  private int fee;
  private LocalDate createdAt;

  protected TicketAddition() {}

  public TicketAddition(TicketOrder order, int addedTickets, int fee, LocalDate today) {
    this.orderId = order.getId();
    this.oldQuantity = order.getQuantity();
    this.newQuantity = oldQuantity + addedTickets;
    this.addedTickets = addedTickets;
    this.fee = fee;
    this.createdAt = today;
  }

  public Long getId() { return id; }
  public Long getOrderId() { return orderId; }
  public int getOldQuantity() { return oldQuantity; }
  public int getNewQuantity() { return newQuantity; }
  public int getAddedTickets() { return addedTickets; }
  public int getFee() { return fee; }
  public LocalDate getCreatedAt() { return createdAt; }
}
