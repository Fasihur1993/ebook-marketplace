
package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.Purchase;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseRepository
        extends JpaRepository<Purchase, Long> {

    boolean existsByUserIdAndEbookId(
            Long userId,
            Long ebookId);

    Optional<Purchase> findByUserIdAndEbookId(
            Long userId,
            Long ebookId);

    @Query("select p.ebook.id from Purchase p where p.user.id = :userId")
    List<Long> findEbookIdsByUserId(@Param("userId") Long userId);

    Page<Purchase> findAllByUserIdOrderByPurchasedAtDesc(
            Long userId,
            Pageable pageable);
}
