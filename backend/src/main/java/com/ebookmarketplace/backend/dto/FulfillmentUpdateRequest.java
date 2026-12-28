package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.FulfillmentStatus;

public record FulfillmentUpdateRequest(FulfillmentStatus status, String courierName, String trackingNumber, String trackingUrl) {}
