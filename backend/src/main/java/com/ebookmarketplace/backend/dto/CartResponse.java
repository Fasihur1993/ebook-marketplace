package com.ebookmarketplace.backend.dto;

import java.util.List;

public record CartResponse(List<CartItemResponse> items) {}
