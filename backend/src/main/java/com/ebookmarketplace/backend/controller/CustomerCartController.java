package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.CartProductType;
import com.ebookmarketplace.backend.service.CustomerCartService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/me/cart")
public class CustomerCartController {
    private final CustomerCartService service;
    public CustomerCartController(CustomerCartService service){this.service=service;}
    @GetMapping public CartResponse get(@AuthenticationPrincipal Jwt jwt){return service.get(jwt);}
    @DeleteMapping public void clear(@AuthenticationPrincipal Jwt jwt){service.clearForUser(jwt);}
    @PostMapping("/items") public CartResponse add(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CartItemRequest request){return service.add(jwt,request);}
    @PutMapping("/items/{type}/{productId}") public CartResponse set(@AuthenticationPrincipal Jwt jwt,@PathVariable CartProductType type,@PathVariable Long productId,@Valid @RequestBody CartQuantityRequest request){return service.set(jwt,type,productId,request.quantity());}
    @DeleteMapping("/items/{type}/{productId}") public CartResponse remove(@AuthenticationPrincipal Jwt jwt,@PathVariable CartProductType type,@PathVariable Long productId){return service.remove(jwt,type,productId);}
    @PostMapping("/merge") public CartResponse merge(@AuthenticationPrincipal Jwt jwt,@RequestBody List<@Valid CartItemRequest> items){return service.merge(jwt,items);}
}
