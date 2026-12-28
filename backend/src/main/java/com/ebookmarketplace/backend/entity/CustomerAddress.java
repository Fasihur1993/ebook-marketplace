package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="customer_addresses")
public class CustomerAddress {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private User user;
    @Column(name="full_name",nullable=false,length=150) private String fullName;
    @Column(name="phone_number",nullable=false,length=20) private String phoneNumber;
    @Column(name="address_line_1",nullable=false,length=200) private String addressLine1;
    @Column(name="address_line_2",length=200) private String addressLine2;
    @Column(length=150) private String landmark;
    @Column(nullable=false,length=100) private String city;
    @Column(nullable=false,length=100) private String state;
    @Column(name="postal_code",nullable=false,length=6) private String postalCode;
    @Column(nullable=false,length=80) private String country="India";
    @Column(name="is_default",nullable=false) private boolean defaultAddress;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected CustomerAddress() {}
    public CustomerAddress(User user,String fullName,String phoneNumber,String addressLine1,String addressLine2,String landmark,String city,String state,String postalCode,boolean defaultAddress){this.user=user;update(fullName,phoneNumber,addressLine1,addressLine2,landmark,city,state,postalCode);this.defaultAddress=defaultAddress;}
    public void update(String fullName,String phoneNumber,String addressLine1,String addressLine2,String landmark,String city,String state,String postalCode){this.fullName=fullName;this.phoneNumber=phoneNumber;this.addressLine1=addressLine1;this.addressLine2=addressLine2;this.landmark=landmark;this.city=city;this.state=state;this.postalCode=postalCode;this.country="India";}
    public void setDefaultAddress(boolean value){defaultAddress=value;}
    @PrePersist protected void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
    @PreUpdate protected void onUpdate(){updatedAt=Instant.now();}
    public Long getId(){return id;} public User getUser(){return user;} public String getFullName(){return fullName;} public String getPhoneNumber(){return phoneNumber;}
    public String getAddressLine1(){return addressLine1;} public String getAddressLine2(){return addressLine2;} public String getLandmark(){return landmark;} public String getCity(){return city;} public String getState(){return state;} public String getPostalCode(){return postalCode;} public String getCountry(){return country;} public boolean isDefaultAddress(){return defaultAddress;}
}
