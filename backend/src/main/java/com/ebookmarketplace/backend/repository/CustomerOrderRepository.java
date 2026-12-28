
package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.CustomerOrder;
import com.ebookmarketplace.backend.entity.OrderStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import com.ebookmarketplace.backend.entity.FulfillmentStatus;
import com.ebookmarketplace.backend.entity.CartProductType;

public interface CustomerOrderRepository
        extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByIdAndUserId(
            Long id,
            Long userId);

    Page<CustomerOrder> findAllByUserIdOrderByCreatedAtDesc(
            Long userId,
            Pageable pageable);

    Page<CustomerOrder> findAllByStatusOrderByCreatedAtDesc(
            OrderStatus status,
            Pageable pageable);

    @Query("select distinct o from CustomerOrder o join fetch o.items i where i.productType = :type and i.fulfillmentStatus in :fulfillmentStatuses and o.status in :orderStatuses order by o.createdAt desc")
    List<CustomerOrder> findPhysicalOrdersForFulfillment(CartProductType type, List<FulfillmentStatus> fulfillmentStatuses, List<OrderStatus> orderStatuses);
}
