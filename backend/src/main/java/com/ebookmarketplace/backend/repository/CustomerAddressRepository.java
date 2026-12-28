package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {
    List<CustomerAddress> findAllByUserIdOrderByDefaultAddressDescIdDesc(Long userId);
    Optional<CustomerAddress> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserId(Long userId);
}
