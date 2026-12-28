package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.exception.CheckoutException;
import com.ebookmarketplace.backend.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class CheckoutService {
    private final CurrentUserService currentUser; private final CustomerCartService cart; private final CustomerAddressService addresses;
    private final EbookRepository ebooks; private final PhysicalBookRepository physicalBooks; private final PurchaseRepository purchases;
    private final CustomerOrderRepository orders; private final PaymentRepository payments; private final InventoryReservationService reservations;
    private final BigDecimal shippingFee;
    public CheckoutService(CurrentUserService currentUser,CustomerCartService cart,CustomerAddressService addresses,EbookRepository ebooks,
            PhysicalBookRepository physicalBooks,PurchaseRepository purchases,CustomerOrderRepository orders,PaymentRepository payments,
            InventoryReservationService reservations,@Value("${shipping.flat-fee-inr:0}") BigDecimal shippingFee){this.currentUser=currentUser;this.cart=cart;this.addresses=addresses;this.ebooks=ebooks;this.physicalBooks=physicalBooks;this.purchases=purchases;this.orders=orders;this.payments=payments;this.reservations=reservations;this.shippingFee=shippingFee;}

    @Transactional
    public OrderResponse create(Jwt jwt,CheckoutRequest request){
        User user=currentUser.getRequiredUser(jwt);List<CartEntry> entries=cart.getEntries(user.getId());
        if(entries.isEmpty())throw new CheckoutException("CART_EMPTY","Your cart is empty",HttpStatus.BAD_REQUEST);
        if(entries.size()>20)throw new CheckoutException("CART_LIMIT_EXCEEDED","An order can contain at most 20 distinct books",HttpStatus.BAD_REQUEST);
        boolean hasPhysical=entries.stream().anyMatch(e->e.getProductType()==CartProductType.PHYSICAL);
        Map<String,String> addressSnapshot=null;
        if(hasPhysical){
            if(request.addressId()!=null&&request.shippingAddress()!=null)throw new CheckoutException("INVALID_ADDRESS","Choose a saved address or enter a new address",HttpStatus.BAD_REQUEST);
            if(request.addressId()!=null){CustomerAddress a=addresses.requireOwned(request.addressId(),user.getId());addressSnapshot=snapshot(a);}
            else if(request.shippingAddress()!=null)addressSnapshot=snapshot(request.shippingAddress());
            else throw new CheckoutException("SHIPPING_ADDRESS_REQUIRED","A shipping address is required for physical books",HttpStatus.BAD_REQUEST);
        }
        List<OrderItem> items=new ArrayList<>();BigDecimal subtotal=BigDecimal.ZERO;String currency=null;
        for(CartEntry entry:entries){
            if(entry.getProductType()==CartProductType.DIGITAL){
                Ebook ebook=ebooks.findById(entry.getProductId()).orElseThrow(()->new CheckoutException("PRODUCT_UNAVAILABLE","An eBook in your cart is no longer available",HttpStatus.CONFLICT));
                if(ebook.getStatus()!=EbookStatus.PUBLISHED||ebook.getPdfStoragePath()==null||ebook.getPdfStoragePath().isBlank())throw new CheckoutException("PRODUCT_UNAVAILABLE",ebook.getTitle()+" is no longer available",HttpStatus.CONFLICT);
                if(purchases.existsByUserIdAndEbookId(user.getId(),ebook.getId()))throw new CheckoutException("ALREADY_OWNED","You already own "+ebook.getTitle(),HttpStatus.CONFLICT);
                currency=resolveCurrency(currency,ebook.getCurrency());items.add(new OrderItem(ebook,ebook.getPrice(),ebook.getCurrency()));subtotal=subtotal.add(ebook.getPrice());
            } else {
                PhysicalBook book=physicalBooks.findByIdForUpdate(entry.getProductId()).orElseThrow(()->new CheckoutException("PRODUCT_UNAVAILABLE","A physical book in your cart is no longer available",HttpStatus.CONFLICT));
                if(book.getStatus()!=PhysicalBookStatus.PUBLISHED)throw new CheckoutException("PRODUCT_UNAVAILABLE",book.getTitle()+" is no longer available",HttpStatus.CONFLICT);
                if(book.getAvailableQuantity()<entry.getQuantity())throw new CheckoutException("OUT_OF_STOCK",book.getTitle()+" has only "+book.getAvailableQuantity()+" copies available",HttpStatus.CONFLICT);
                currency=resolveCurrency(currency,book.getCurrency());items.add(new OrderItem(book,book.getPrice(),book.getCurrency(),entry.getQuantity()));subtotal=subtotal.add(book.getPrice().multiply(BigDecimal.valueOf(entry.getQuantity())));
            }
        }
        BigDecimal fee=hasPhysical?shippingFee:BigDecimal.ZERO;
        CustomerOrder order=new CustomerOrder(user,subtotal,fee,addressSnapshot,currency==null?"INR":currency);
        items.forEach(order::addItem);
        CustomerOrder saved=orders.saveAndFlush(order);
        try { reservations.reserveOrder(saved); }
        catch(IllegalStateException ex){throw new CheckoutException("OUT_OF_STOCK",ex.getMessage(),HttpStatus.CONFLICT);}
        PaymentMethod paymentMethod=request.paymentMethod()==null?PaymentMethod.UPI_MANUAL:request.paymentMethod();
        Payment payment=payments.saveAndFlush(new Payment(saved,paymentMethod,saved.getTotalAmount(),saved.getCurrency()));
        cart.clear(user.getId());
        List<OrderItemResponse> responseItems=saved.getItems().stream().map(item->new OrderItemResponse(
                item.getEbook()==null?null:item.getEbook().getId(),item.getEbookTitle(),item.getAuthor()==null?null:item.getAuthor().getId(),
                item.getUnitPrice(),item.getCurrency(),item.getQuantity(),item.getProductType().name(),item.getPhysicalBook()==null?null:item.getPhysicalBook().getId(),
                item.getFulfillmentStatus()==null?null:item.getFulfillmentStatus().name(),item.getCourierName(),item.getTrackingNumber(),item.getTrackingUrl(),item.getId())).toList();
        PaymentResponse paymentResponse=new PaymentResponse(payment.getId(),payment.getPaymentMethod().name(),payment.getStatus().name(),payment.getAmount(),payment.getCurrency(),payment.getTransactionReference(),payment.getSubmittedAt());
        return new OrderResponse(saved.getId(),saved.getTotalAmount(),saved.getCurrency(),saved.getStatus().name(),responseItems,paymentResponse,saved.getCreatedAt(),saved.getSubtotal(),saved.getShippingFee(),saved.getShippingAddressSnapshot());
    }
    @Transactional(readOnly=true)
    public CheckoutSummaryResponse summary(Jwt jwt){
        User user=currentUser.getRequiredUser(jwt);List<CartEntry> entries=cart.getEntries(user.getId());
        if(entries.isEmpty())throw new CheckoutException("CART_EMPTY","Your cart is empty",HttpStatus.BAD_REQUEST);
        BigDecimal subtotal=BigDecimal.ZERO;String currency=null;boolean physical=false;int count=0;
        for(CartEntry entry:entries){count+=entry.getQuantity();if(entry.getProductType()==CartProductType.DIGITAL){Ebook book=ebooks.findById(entry.getProductId()).orElseThrow(()->new CheckoutException("PRODUCT_UNAVAILABLE","An eBook is no longer available",HttpStatus.CONFLICT));currency=resolveCurrency(currency,book.getCurrency());subtotal=subtotal.add(book.getPrice());}else{PhysicalBook book=physicalBooks.findById(entry.getProductId()).orElseThrow(()->new CheckoutException("PRODUCT_UNAVAILABLE","A physical book is no longer available",HttpStatus.CONFLICT));currency=resolveCurrency(currency,book.getCurrency());subtotal=subtotal.add(book.getPrice().multiply(BigDecimal.valueOf(entry.getQuantity())));physical=true;}}
        BigDecimal fee=physical?shippingFee:BigDecimal.ZERO;return new CheckoutSummaryResponse(subtotal,BigDecimal.ZERO,fee,subtotal.add(fee),currency==null?"INR":currency,count,entries.size());
    }
    private static String resolveCurrency(String current,String next){if(current!=null&&!current.equalsIgnoreCase(next))throw new CheckoutException("MIXED_CURRENCY","All books in an order must use the same currency",HttpStatus.BAD_REQUEST);return next;}
    private static Map<String,String> snapshot(CustomerAddress a){Map<String,String> result=new LinkedHashMap<>();result.put("fullName",a.getFullName());result.put("phoneNumber",a.getPhoneNumber());result.put("addressLine1",a.getAddressLine1());result.put("addressLine2",a.getAddressLine2());result.put("landmark",a.getLandmark());result.put("city",a.getCity());result.put("state",a.getState());result.put("postalCode",a.getPostalCode());result.put("country",a.getCountry());return result;}
    private static Map<String,String> snapshot(AddressRequest a){Map<String,String> result=new LinkedHashMap<>();result.put("fullName",a.fullName().trim());result.put("phoneNumber",a.phoneNumber().trim());result.put("addressLine1",a.addressLine1().trim());result.put("addressLine2",clean(a.addressLine2()));result.put("landmark",clean(a.landmark()));result.put("city",a.city().trim());result.put("state",a.state().trim());result.put("postalCode",a.postalCode().trim());result.put("country","India");return result;}
    private static String clean(String s){return s==null||s.isBlank()?null:s.trim();}
}
