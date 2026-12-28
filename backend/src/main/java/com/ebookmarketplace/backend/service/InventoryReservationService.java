package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.repository.InventoryReservationRepository;
import com.ebookmarketplace.backend.repository.PhysicalBookRepository;
import com.ebookmarketplace.backend.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class InventoryReservationService {
    private final InventoryReservationRepository reservations;
    private final PhysicalBookRepository books;
    private final PaymentRepository payments;
    private final int ttlMinutes;
    public InventoryReservationService(InventoryReservationRepository reservations,PhysicalBookRepository books,PaymentRepository payments,
            @Value("${inventory.reservation-ttl-minutes:30}") int ttlMinutes){this.reservations=reservations;this.books=books;this.payments=payments;this.ttlMinutes=ttlMinutes;}
    @Transactional public void reserveOrder(CustomerOrder order){Instant expires=Instant.now().plus(ttlMinutes,ChronoUnit.MINUTES);for(OrderItem item:order.getItems()){if(item.getPhysicalBook()==null)continue;PhysicalBook book=books.findByIdForUpdate(item.getPhysicalBook().getId()).orElseThrow(()->new IllegalStateException("Physical book is unavailable"));book.reserve(item.getQuantity());InventoryReservation reservation=reservations.findByOrderItemId(item.getId()).orElse(null);if(reservation==null)reservations.save(new InventoryReservation(item,book,item.getQuantity(),expires));else reservation.reactivate(expires);}}
    @Transactional public void commitOrder(Long orderId){reservations.findAllByOrderItemOrderId(orderId).forEach(r->{if(r.getStatus()==ReservationStatus.ACTIVE)r.commit();});}
    @Transactional public void releaseOrder(Long orderId,ReservationStatus status){reservations.findAllByOrderItemOrderId(orderId).forEach(r->r.release(status));}
    @Scheduled(fixedDelayString="${inventory.reservation-scan-ms:60000}")
    @Transactional public void expireReservations(){for(InventoryReservation reservation:reservations.findAllByStatusAndExpiresAtBefore(ReservationStatus.ACTIVE,Instant.now())){CustomerOrder order=reservation.getOrderItem().getOrder();if(order.getStatus()==OrderStatus.PAYMENT_SUBMITTED||order.getStatus()==OrderStatus.PENDING_PAYMENT){releaseOrder(order.getId(),ReservationStatus.EXPIRED);payments.findTopByOrderIdOrderByCreatedAtDesc(order.getId()).ifPresent(Payment::expire);order.expire();}}}
}
