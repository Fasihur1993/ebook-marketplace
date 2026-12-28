package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.ApiResponse;
import com.ebookmarketplace.backend.dto.CreateOrderRequest;
import com.ebookmarketplace.backend.dto.CheckoutRequest;
import com.ebookmarketplace.backend.dto.OrderResponse;
import com.ebookmarketplace.backend.service.OrderService;
import com.ebookmarketplace.backend.service.CheckoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final CheckoutService checkoutService;

    public OrderController(OrderService orderService, CheckoutService checkoutService) {
        this.orderService = orderService;
        this.checkoutService = checkoutService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orderService.createOrder(jwt, request);

        return ApiResponse.success(
                "Order created successfully",
                response);
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> checkout(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CheckoutRequest request) {
        return ApiResponse.success("Checkout order created", checkoutService.create(jwt, request));
    }

    @GetMapping("/checkout/summary")
    public ApiResponse<com.ebookmarketplace.backend.dto.CheckoutSummaryResponse> checkoutSummary(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Checkout summary", checkoutService.summary(jwt));
    }
}
