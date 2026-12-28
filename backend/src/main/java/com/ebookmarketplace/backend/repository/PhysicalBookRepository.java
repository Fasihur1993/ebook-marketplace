package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.PhysicalBook;
import com.ebookmarketplace.backend.entity.PhysicalBookStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PhysicalBookRepository extends JpaRepository<PhysicalBook, Long> {
    Optional<PhysicalBook> findBySlugAndStatus(String slug, PhysicalBookStatus status);
    boolean existsBySlug(String slug);
    boolean existsBySku(String sku);
    Page<PhysicalBook> findAllByStatus(PhysicalBookStatus status, Pageable pageable);
    Page<PhysicalBook> findAllByTitleContainingIgnoreCaseAndStatus(String title, PhysicalBookStatus status, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from PhysicalBook b where b.id = :id")
    Optional<PhysicalBook> findByIdForUpdate(@Param("id") Long id);
}
