package com.eventtix.repository;

import com.eventtix.model.OrderStatus;
import com.eventtix.model.TicketOrder;
import com.eventtix.model.TicketType;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketOrderRepository extends JpaRepository<TicketOrder, Long> {
  List<TicketOrder> findAllByOrderByIdAsc();

  List<TicketOrder> findByEventIdAndTicketTypeAndStatusIn(Long eventId, TicketType ticketType, List<OrderStatus> statuses);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select item from TicketOrder item where item.id = ?1")
  Optional<TicketOrder> lockById(Long id);

  List<TicketOrder> findByStatusAndPaidDateBetween(OrderStatus status, LocalDate start, LocalDate end);
}
