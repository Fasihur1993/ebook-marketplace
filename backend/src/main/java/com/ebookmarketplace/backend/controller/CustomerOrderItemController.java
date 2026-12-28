package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.ApiResponse;
import com.ebookmarketplace.backend.dto.RefundResponse;
import com.ebookmarketplace.backend.service.PhysicalOrderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/me/orders")
public class CustomerOrderItemController {
    private final PhysicalOrderService service;
    public CustomerOrderItemController(PhysicalOrderService service){this.service=service;}
    @PostMapping("/{orderId}/items/{itemId}/cancel") public ApiResponse<RefundResponse> cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable Long orderId,@PathVariable Long itemId){return ApiResponse.success("Physical item cancellation requested",service.requestCancellation(jwt,orderId,itemId));}
}
