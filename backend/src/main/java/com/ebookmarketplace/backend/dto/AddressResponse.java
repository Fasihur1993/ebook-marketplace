package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.CustomerAddress;

public record AddressResponse(Long id, String fullName, String phoneNumber, String addressLine1,
        String addressLine2, String landmark, String city, String state, String postalCode,
        String country, boolean defaultAddress) {
    public static AddressResponse from(CustomerAddress a) {
        return new AddressResponse(a.getId(), a.getFullName(), a.getPhoneNumber(), a.getAddressLine1(),
                a.getAddressLine2(), a.getLandmark(), a.getCity(), a.getState(), a.getPostalCode(),
                a.getCountry(), a.isDefaultAddress());
    }
}
