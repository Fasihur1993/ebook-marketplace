package com.ebookmarketplace.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import com.ebookmarketplace.backend.entity.PaymentMethod;

public record CheckoutRequest(@Positive Long addressId, @Valid AddressRequest shippingAddress, PaymentMethod paymentMethod) {}
