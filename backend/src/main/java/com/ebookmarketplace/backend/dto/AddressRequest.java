package com.ebookmarketplace.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank @Size(max=150) String fullName,
        @NotBlank @Pattern(regexp="^(?:\\+91[ -]?)?[6-9][0-9]{9}$", message="Enter a valid Indian phone number") String phoneNumber,
        @NotBlank @Size(max=200) String addressLine1,
        @Size(max=200) String addressLine2,
        @Size(max=150) String landmark,
        @NotBlank @Size(max=100) String city,
        @NotBlank @Size(max=100) String state,
        @NotBlank @Pattern(regexp="^[1-9][0-9]{5}$", message="Enter a valid six-digit Indian PIN code") String postalCode,
        @NotBlank @Pattern(regexp="(?i)^(india|in)$", message="Shipping is currently available in India") String country,
        boolean defaultAddress) {}
