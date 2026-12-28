package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.RefundRecord;
import java.math.BigDecimal;
import java.time.Instant;

public record RefundResponse(Long id,Long orderId,Long orderItemId,String itemTitle,BigDecimal amount,String status,String paymentMethod,String providerRefundId,Instant createdAt) {
    public static RefundResponse from(RefundRecord r){return new RefundResponse(r.getId(),r.getOrderItem().getOrder().getId(),r.getOrderItem().getId(),r.getOrderItem().getEbookTitle(),r.getAmount(),r.getStatus().name(),r.getPayment().getPaymentMethod().name(),r.getProviderRefundId(),r.getCreatedAt());}
}
