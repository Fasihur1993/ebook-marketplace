package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.service.CustomerAddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/me/addresses")
public class CustomerAddressController {
    private final CustomerAddressService service;
    public CustomerAddressController(CustomerAddressService service){this.service=service;}
    @GetMapping public List<AddressResponse> list(@AuthenticationPrincipal Jwt jwt){return service.list(jwt);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public AddressResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody AddressRequest request){return service.create(jwt,request);}
    @PutMapping("/{id}") public AddressResponse update(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody AddressRequest request){return service.update(jwt,id,request);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){service.delete(jwt,id);}
    @PostMapping("/{id}/default") public AddressResponse makeDefault(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.makeDefault(jwt,id);}
}
