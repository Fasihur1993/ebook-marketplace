
package com.ebookmarketplace.backend.entity;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAYMENT_SUBMITTED,
    PAID,
    CANCELLED,
    EXPIRED,
    PARTIALLY_FULFILLED,
    FULFILLED
}
