package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.AddressRequest;
import com.ebookmarketplace.backend.dto.AddressResponse;
import com.ebookmarketplace.backend.entity.CustomerAddress;
import com.ebookmarketplace.backend.entity.User;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.CustomerAddressRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CustomerAddressService {
    private final CustomerAddressRepository addresses;
    private final CurrentUserService currentUser;
    public CustomerAddressService(CustomerAddressRepository addresses, CurrentUserService currentUser){this.addresses=addresses;this.currentUser=currentUser;}
    @Transactional(readOnly=true) public List<AddressResponse> list(Jwt jwt){User user=currentUser.getRequiredUser(jwt);return addresses.findAllByUserIdOrderByDefaultAddressDescIdDesc(user.getId()).stream().map(AddressResponse::from).toList();}
    @Transactional public AddressResponse create(Jwt jwt,AddressRequest request){User user=currentUser.getRequiredUser(jwt);boolean makeDefault=request.defaultAddress()||!addresses.existsByUserId(user.getId());if(makeDefault)clearDefault(user.getId());CustomerAddress address=addresses.save(new CustomerAddress(user,clean(request.fullName()),clean(request.phoneNumber()),clean(request.addressLine1()),clean(request.addressLine2()),clean(request.landmark()),clean(request.city()),clean(request.state()),clean(request.postalCode()),makeDefault));return AddressResponse.from(address);}
    @Transactional public AddressResponse update(Jwt jwt,Long id,AddressRequest request){User user=currentUser.getRequiredUser(jwt);CustomerAddress address=owned(id,user.getId());if(request.defaultAddress())clearDefault(user.getId());address.update(clean(request.fullName()),clean(request.phoneNumber()),clean(request.addressLine1()),clean(request.addressLine2()),clean(request.landmark()),clean(request.city()),clean(request.state()),clean(request.postalCode()));address.setDefaultAddress(request.defaultAddress());return AddressResponse.from(address);}
    @Transactional public void delete(Jwt jwt,Long id){User user=currentUser.getRequiredUser(jwt);CustomerAddress address=owned(id,user.getId());boolean wasDefault=address.isDefaultAddress();addresses.delete(address);if(wasDefault)addresses.findAllByUserIdOrderByDefaultAddressDescIdDesc(user.getId()).stream().findFirst().ifPresent(next->next.setDefaultAddress(true));}
    @Transactional public AddressResponse makeDefault(Jwt jwt,Long id){User user=currentUser.getRequiredUser(jwt);CustomerAddress address=owned(id,user.getId());clearDefault(user.getId());address.setDefaultAddress(true);return AddressResponse.from(address);}
    @Transactional(readOnly=true) public CustomerAddress requireOwned(Long id,Long userId){return owned(id,userId);}
    private CustomerAddress owned(Long id,Long userId){return addresses.findByIdAndUserId(id,userId).orElseThrow(()->new ResourceNotFoundException("Address not found"));}
    private void clearDefault(Long userId){addresses.findAllByUserIdOrderByDefaultAddressDescIdDesc(userId).forEach(a->a.setDefaultAddress(false));}
    private static String clean(String value){return value==null||value.isBlank()?null:value.trim();}
}
