package com.deskhub.repository;

import com.deskhub.model.ExtensionHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExtensionHistoryRepository extends JpaRepository<ExtensionHistory, Long> {
  List<ExtensionHistory> findByBookingIdOrderByIdAsc(Long bookingId);
}
