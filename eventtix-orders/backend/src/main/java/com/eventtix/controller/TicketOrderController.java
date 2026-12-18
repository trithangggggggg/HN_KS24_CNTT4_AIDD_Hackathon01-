package com.eventtix.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.eventtix.dto.CreateOrderRequest;
import com.eventtix.model.TicketOrder;
import com.eventtix.exception.ApiException;
import com.eventtix.service.TicketOrderService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class TicketOrderController {
  private final TicketOrderService orderService;

  public TicketOrderController(TicketOrderService orderService) {
    this.orderService = orderService;
  }

  @GetMapping
  public Map<String, Object> listOrders(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String ticketType,
      @RequestParam(required = false) String page,
      @RequestParam(required = false) String size) {
    return orderService.listOrders(status, ticketType, page, size);
  }

  @PostMapping
  public ResponseEntity<Map<String, TicketOrder>> createOrder(@RequestBody CreateOrderRequest request) {
    TicketOrder created = orderService.createOrder(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("order", created));
  }

  @PostMapping("/{id}/cancel")
  public Map<String, TicketOrder> cancel(@PathVariable Long id) {
    return Map.of("order", orderService.cancelOrder(id));
  }

  @GetMapping("/{id}")
  public Map<String, Object> detail(@PathVariable Long id) {
    return orderService.getDetail(id);
  }

  @PostMapping("/{id}/add-tickets")
  public Map<String, Object> addTickets(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    JsonNode count = body == null ? null : body.path("addedTickets");
    return orderService.addTickets(id, count != null && count.isInt() ? count.intValue() : 0);
  }

  @PostMapping("/{id}/pay")
  public Map<String, TicketOrder> pay(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    if (body != null && !body.isObject()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid payment request");
    }
    JsonNode code = body == null ? null : body.get("discountCode");
    if (code != null && !code.isNull() && !code.isTextual()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid discountCode");
    }
    return Map.of("order", orderService.pay(id, code == null ? null : code.textValue()));
  }

  @GetMapping("/report")
  public Map<String, Object> report(@RequestParam(defaultValue = "") String from,
                                    @RequestParam(defaultValue = "") String to) {
    return orderService.report(from, to);
  }
}
