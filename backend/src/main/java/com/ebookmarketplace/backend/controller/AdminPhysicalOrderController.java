package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.service.PhysicalOrderService;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/admin/orders")
public class AdminPhysicalOrderController {
    private final PhysicalOrderService service;
    public AdminPhysicalOrderController(PhysicalOrderService service){this.service=service;}
    @GetMapping("/fulfillment") public ApiResponse<java.util.List<AdminPhysicalOrderResponse>> fulfillment(){return ApiResponse.success("Fulfillment queue",service.fulfillmentQueue());}
    @PatchMapping("/{orderId}/items/{itemId}/fulfillment") public ApiResponse<OrderItemResponse> update(@PathVariable Long orderId,@PathVariable Long itemId,@RequestBody FulfillmentUpdateRequest request){return ApiResponse.success("Fulfillment updated",service.updateFulfillment(orderId,itemId,request));}
}
