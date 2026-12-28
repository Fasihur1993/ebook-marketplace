package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.InventoryReservation;
import com.ebookmarketplace.backend.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, Long> {
    List<InventoryReservation> findAllByOrderItemOrderId(Long orderId);
    Optional<InventoryReservation> findByOrderItemId(Long orderItemId);
    List<InventoryReservation> findAllByStatusAndExpiresAtBefore(ReservationStatus status, Instant now);
}
