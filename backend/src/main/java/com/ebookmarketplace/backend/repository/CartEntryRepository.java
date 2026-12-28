package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.CartEntry;
import com.ebookmarketplace.backend.entity.CartProductType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CartEntryRepository extends JpaRepository<CartEntry, Long> {
    List<CartEntry> findAllByUserIdOrderById(Long userId);
    Optional<CartEntry> findByUserIdAndProductTypeAndProductId(Long userId, CartProductType type, Long productId);
    void deleteAllByUserId(Long userId);
}
