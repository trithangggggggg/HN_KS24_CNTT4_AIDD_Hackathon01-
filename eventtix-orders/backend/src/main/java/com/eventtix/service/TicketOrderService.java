package com.eventtix.service;

import com.eventtix.dto.CreateOrderRequest;
import com.eventtix.exception.ApiException;
import com.eventtix.model.Event;
import com.eventtix.model.TicketAddition;
import com.eventtix.repository.TicketAdditionRepository;
import org.springframework.transaction.annotation.Isolation;
import com.eventtix.model.OrderStatus;
import com.eventtix.model.TicketOrder;
import com.eventtix.model.TicketType;
import com.eventtix.repository.EventRepository;
import com.eventtix.repository.TicketOrderRepository;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class TicketOrderService {
  public static final int MAX_TICKETS_PER_ORDER = 6;
  private static final List<OrderStatus> HOLDING_STATUSES = List.of(OrderStatus.PENDING, OrderStatus.PAID);

  private final TicketOrderRepository orderRepository;
  private final EventRepository eventRepository;
  private final TicketAdditionRepository additions;
  private final String configuredToday;

  public TicketOrderService(
      TicketOrderRepository orderRepository,
      EventRepository eventRepository,
      TicketAdditionRepository additions,
      @Value("${eventtix.today:2026-12-19}") String configuredToday) {
    this.additions = additions;
    this.orderRepository = orderRepository;
    this.eventRepository = eventRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  private TicketType parseTicketType(String rawTicketType) {
    try {
      return TicketType.valueOf(rawTicketType);
    } catch (IllegalArgumentException | NullPointerException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "ticketType must be STANDARD or VIP");
    }
  }

  public List<Event> listEvents() {
    return eventRepository.findAllByOrderByIdAsc();
  }

  private BigInteger positiveNumber(String raw, String field, int fallback) {
    if (raw == null) return BigInteger.valueOf(fallback);
    if (!raw.matches("[0-9]+") || new BigInteger(raw).signum() == 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, field + " must be a positive integer");
    }
    return new BigInteger(raw);
  }

  public Map<String, Object> listOrders(String statusFilter, String typeFilter, String rawPage, String rawSize) {
    BigInteger page = positiveNumber(rawPage, "page", 1);
    BigInteger requestedSize = positiveNumber(rawSize, "size", 10);
    if (requestedSize.compareTo(BigInteger.valueOf(50)) > 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "size must be between 1 and 50");
    }
    int size = requestedSize.intValue();
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    List<TicketOrder> orders = orderRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }

    if (typeFilter != null) {
      TicketType type = parseTicketType(typeFilter);
      orders = orders.stream().filter(order -> order.getTicketType() == type).toList();
    }
    int totalItems = orders.size();
    int totalPages = (int) Math.ceil((double) totalItems / size);
    List<TicketOrder> pageItems = List.of();
    if (page.compareTo(BigInteger.valueOf(totalPages)) <= 0) {
      int start = (page.intValue() - 1) * size;
      pageItems = orders.subList(start, start + Math.min(size, totalItems - start));
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("orders", pageItems);
    result.put("page", page);
    result.put("size", size);
    result.put("totalItems", totalItems);
    result.put("totalPages", totalPages);
    return result;
  }

  /** Tickets held by PENDING and PAID orders of one event and one ticket type. */
  private int countHeldTickets(Long eventId, TicketType ticketType) {
    return orderRepository.findByEventIdAndTicketTypeAndStatusIn(eventId, ticketType, HOLDING_STATUSES).stream()
        .mapToInt(TicketOrder::getQuantity)
        .sum();
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public TicketOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCustomerName() == null || request.getCustomerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "customerName is required");
    }
    if (request.getEventId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "eventId is required");
    }
    TicketType ticketType = parseTicketType(request.getTicketType());
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < 1 || quantity > MAX_TICKETS_PER_ORDER) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number from 1 to 6");
    }
    Event event = eventRepository.lockById(request.getEventId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found"));
    if (event.getEventDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The event is already over");
    }
    if (countHeldTickets(event.getId(), ticketType) + quantity > event.capacityFor(ticketType)) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough " + ticketType + " seats left for this event");
    }

    TicketOrder order = new TicketOrder();
    order.setEvent(event);
    order.setCustomerName(request.getCustomerName().trim());
    order.setTicketType(ticketType);
    order.setQuantity(quantity);
    order.setTicketAmount(quantity * event.priceFor(ticketType));
    order.setStatus(OrderStatus.PENDING);
    return orderRepository.save(order);
  }

  private TicketOrder lockOrder(Long id) {
    return orderRepository.lockById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
  }

  @Transactional
  public TicketOrder cancelOrder(Long id) {
    TicketOrder order = lockOrder(id);
    long days = ChronoUnit.DAYS.between(getToday(), order.getEvent().getEventDate());
    if (order.getStatus() == OrderStatus.PAID && order.getEvent().isRescheduled() && days > 0) {
      order.setRefundAmount(order.getFinalAmount());
    } else if (order.getStatus() != OrderStatus.PENDING || days < 3) {
      throw new ApiException(HttpStatus.CONFLICT, "Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày");
    }
    order.setStatus(OrderStatus.CANCELLED);
    return orderRepository.save(order);
  }

  @Transactional(readOnly = true)
  public Map<String, Object> getDetail(Long id) {
    TicketOrder order = orderRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    return Map.of("order", order, "history", additions.findByOrderIdOrderByIdAsc(id));
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Map<String, Object> addTickets(Long id, int count) {
    if (count < 1 || count > 6) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Số vé thêm phải là số nguyên từ 1 đến 6");
    }
    TicketOrder order = lockOrder(id);
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Chỉ thêm vé vào đơn chờ thanh toán");
    }
    Event event = eventRepository.lockById(order.getEvent().getId()).orElseThrow();
    LocalDate today = getToday();
    if (!event.getEventDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Chỉ thêm vé trước ngày sự kiện");
    }
    if (order.getAddCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT, "Đơn đã thêm vé hai lần");
    }
    TicketType type = order.getTicketType();
    if (countHeldTickets(event.getId(), type) + count > event.capacityFor(type)) {
      throw new ApiException(HttpStatus.CONFLICT, "Không đủ chỗ cho loại vé " + type);
    }

    int price = event.priceFor(type);
    int discountedPrice = (int) (price * 85L / 100);
    int fee = Math.min(count, 2) * price + Math.max(0, count - 2) * discountedPrice;
    additions.save(new TicketAddition(order, count, fee, today));
    order.setQuantity(order.getQuantity() + count);
    order.setAddCount(order.getAddCount() + 1);
    order.setAddedFee(order.getAddedFee() + fee);
    return Map.of("order", order, "fee", fee, "history", additions.findByOrderIdOrderByIdAsc(id));
  }

  @Transactional
  public TicketOrder pay(Long id, String code) {
    TicketOrder order = lockOrder(id);
    LocalDate today = getToday();
    if (order.getStatus() != OrderStatus.PENDING || order.getEvent().getEventDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Đơn không chờ thanh toán hoặc sự kiện đã qua");
    }
    int subtotal = order.getTicketAmount() + order.getAddedFee();
    int discount = 0;
    if (code != null && !code.isBlank()) {
      if (!"TIX10".equals(code) || order.getQuantity() < 2) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ chấp nhận TIX10 cho đơn từ 2 vé");
      }
      discount = Math.min(subtotal / 10, 150_000);
    } else {
      code = null;
    }
    order.setDiscountCode(code);
    order.setDiscount(discount);
    order.setFinalAmount(subtotal - discount);
    order.setStatus(OrderStatus.PAID);
    order.setPaidDate(today);
    return orderRepository.save(order);
  }

  private LocalDate parseDate(String value) {
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày không hợp lệ, cần định dạng YYYY-MM-DD");
    }
  }

  public Map<String, Object> report(String from, String to) {
    LocalDate start = parseDate(from);
    LocalDate end = parseDate(to);
    if (start.isAfter(end)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
    }
    List<TicketOrder> paid = orderRepository.findByStatusAndPaidDateBetween(OrderStatus.PAID, start, end);
    long discounted = paid.stream().filter(order -> order.getDiscount() > 0).count();
    long revenue = paid.stream().mapToLong(TicketOrder::getFinalAmount).sum();
    long rate = paid.isEmpty() ? 0 : Math.round(100.0 * discounted / paid.size());
    return Map.of("paidOrders", paid.size(), "discountedOrders", discounted,
        "discountRate", rate, "revenue", revenue);
  }
}
