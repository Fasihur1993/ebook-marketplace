package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.RefundRecord;
import com.ebookmarketplace.backend.entity.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RefundRecordRepository extends JpaRepository<RefundRecord,Long> {
    Optional<RefundRecord> findByOrderItemId(Long orderItemId);
    List<RefundRecord> findAllByStatusOrderByCreatedAtAsc(RefundStatus status);
}
