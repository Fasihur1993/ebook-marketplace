package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.service.PhysicalOrderService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/admin/refunds")
public class AdminRefundController {
    private final PhysicalOrderService service;
    public AdminRefundController(PhysicalOrderService service){this.service=service;}
    @GetMapping("/pending") public ApiResponse<List<RefundResponse>> pending(){return ApiResponse.success("Pending refunds retrieved",service.pendingRefunds());}
    @PostMapping("/{id}/confirm") public ApiResponse<RefundResponse> confirm(@PathVariable Long id,@RequestBody ConfirmRefundRequest request){return ApiResponse.success("Refund confirmed",service.confirmRefund(id,request.providerRefundId()));}
}
