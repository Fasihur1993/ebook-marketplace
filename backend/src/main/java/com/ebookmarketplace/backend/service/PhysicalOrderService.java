package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.exception.CheckoutException;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class PhysicalOrderService {
    private final CurrentUserService currentUser; private final CustomerOrderRepository orders; private final OrderItemRepository items;
    private final PaymentRepository payments; private final RefundRecordRepository refunds; private final PhysicalBookRepository books;
    private final RazorpayGateway razorpay;
    public PhysicalOrderService(CurrentUserService currentUser,CustomerOrderRepository orders,OrderItemRepository items,PaymentRepository payments,RefundRecordRepository refunds,PhysicalBookRepository books,RazorpayGateway razorpay){this.currentUser=currentUser;this.orders=orders;this.items=items;this.payments=payments;this.refunds=refunds;this.books=books;this.razorpay=razorpay;}

    @Transactional
    public RefundResponse requestCancellation(Jwt jwt,Long orderId,Long itemId){
        User user=currentUser.getRequiredUser(jwt);CustomerOrder order=orders.findByIdAndUserId(orderId,user.getId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        OrderItem item=items.findByIdAndOrderId(itemId,orderId).orElseThrow(()->new ResourceNotFoundException("Order item not found"));
        if(item.getProductType()!=CartProductType.PHYSICAL)throw new CheckoutException("DIGITAL_ITEM_CANNOT_CANCEL","Digital purchases are not cancelled with a physical line",HttpStatus.CONFLICT);
        if(item.getFulfillmentStatus()!=FulfillmentStatus.AWAITING_SHIPMENT&&item.getFulfillmentStatus()!=FulfillmentStatus.PACKED)throw new CheckoutException("CANCELLATION_NOT_ALLOWED","Only physical items that have not shipped can be cancelled",HttpStatus.CONFLICT);
        if(refunds.findByOrderItemId(itemId).isPresent())throw new CheckoutException("REFUND_ALREADY_STARTED","A refund has already been started for this item",HttpStatus.CONFLICT);
        Payment payment=payments.findTopByOrderIdOrderByCreatedAtDesc(orderId).orElseThrow(()->new IllegalStateException("Payment not found"));
        if(payment.getStatus()!=PaymentStatus.VERIFIED)throw new CheckoutException("PAYMENT_NOT_VERIFIED","The order payment is not verified",HttpStatus.CONFLICT);
        BigDecimal amount=item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        RefundRecord refund=refunds.saveAndFlush(new RefundRecord(item,payment,amount));
        item.updateFulfillment(FulfillmentStatus.CANCELLATION_PENDING,null,null,null);
        if(payment.getPaymentMethod()==PaymentMethod.RAZORPAY){
            try {RazorpayGateway.ProviderRefund result=razorpay.refund(payment.getProviderPaymentId(),amount);if("processed".equalsIgnoreCase(result.status())){finishRefund(refund,result.id());finalizeCancellation(refund);}else refund.waiting(result.id());}
            catch(IllegalStateException ex){refund.failed();item.updateFulfillment(FulfillmentStatus.AWAITING_SHIPMENT,null,null,null);throw new CheckoutException("REFUND_FAILED","Refund could not be started. Please retry or contact support.",HttpStatus.BAD_GATEWAY);}
        }
        return RefundResponse.from(refund);
    }

    @Transactional public RefundResponse confirmRefund(Long refundId,String providerReference){RefundRecord refund=refunds.findById(refundId).orElseThrow(()->new ResourceNotFoundException("Refund not found"));if(refund.getStatus()!=RefundStatus.PENDING&&refund.getStatus()!=RefundStatus.FAILED)throw new CheckoutException("REFUND_ALREADY_PROCESSED","Refund is already processed",HttpStatus.CONFLICT);if(refund.getPayment().getPaymentMethod()==PaymentMethod.RAZORPAY){if(providerReference==null||providerReference.isBlank())throw new IllegalArgumentException("Razorpay refund ID is required");RazorpayGateway.ProviderRefund provider=razorpay.fetchRefund(providerReference.trim());if(!"processed".equalsIgnoreCase(provider.status()))throw new CheckoutException("REFUND_PENDING","Razorpay has not processed this refund yet",HttpStatus.CONFLICT);finishRefund(refund,provider.id());}else{finishRefund(refund,providerReference==null?"MANUAL_UPI":providerReference.trim());}finalizeCancellation(refund);return RefundResponse.from(refund);}
    @Transactional(readOnly=true) public List<RefundResponse> pendingRefunds(){return refunds.findAllByStatusOrderByCreatedAtAsc(RefundStatus.PENDING).stream().map(RefundResponse::from).toList();}

    @Transactional(readOnly=true) public List<AdminPhysicalOrderResponse> fulfillmentQueue(){
        return orders.findPhysicalOrdersForFulfillment(CartProductType.PHYSICAL,
                List.of(FulfillmentStatus.AWAITING_SHIPMENT,FulfillmentStatus.PACKED,FulfillmentStatus.SHIPPED),
                List.of(OrderStatus.PAID,OrderStatus.PARTIALLY_FULFILLED))
            .stream().map(order -> new AdminPhysicalOrderResponse(order.getId(),order.getUser().getFullName(),order.getUser().getEmail(),order.getCreatedAt(),order.getShippingAddressSnapshot(),order.getItems().stream().filter(i->i.getProductType()==CartProductType.PHYSICAL).map(PhysicalOrderService::toResponse).toList())).toList();
    }

    @Transactional public OrderItemResponse updateFulfillment(Long orderId,Long itemId,FulfillmentUpdateRequest request){
        CustomerOrder order=orders.findById(orderId).orElseThrow(()->new ResourceNotFoundException("Order not found"));OrderItem item=items.findByIdAndOrderId(itemId,orderId).orElseThrow(()->new ResourceNotFoundException("Order item not found"));
        if(item.getProductType()!=CartProductType.PHYSICAL)throw new IllegalArgumentException("Only physical items have fulfillment status");
        FulfillmentStatus current=item.getFulfillmentStatus(),next=request.status();if(next==null||!allowed(current,next))throw new CheckoutException("INVALID_FULFILLMENT_TRANSITION","This fulfillment transition is not allowed",HttpStatus.CONFLICT);
        String courier=clean(request.courierName()),tracking=clean(request.trackingNumber()),url=clean(request.trackingUrl());
        if(next==FulfillmentStatus.SHIPPED&&(courier==null||(tracking==null&&url==null)))throw new IllegalArgumentException("Courier and a tracking number or URL are required when shipping");
        if(url!=null&&!url.startsWith("https://"))throw new IllegalArgumentException("Tracking URL must use HTTPS");
        item.updateFulfillment(next,courier,tracking,url);order.markFulfilledIfComplete();return toResponse(item);
    }

    private void finishRefund(RefundRecord refund,String reference){refund.processed(reference);}
    private void finalizeCancellation(RefundRecord refund){OrderItem item=refund.getOrderItem();item.getPhysicalBook().restock(item.getQuantity());item.updateFulfillment(FulfillmentStatus.CANCELLED,null,null,null);item.getOrder().markFulfilledIfComplete();}
    private static boolean allowed(FulfillmentStatus current,FulfillmentStatus next){return switch(current){case AWAITING_SHIPMENT->next==FulfillmentStatus.PACKED;case PACKED->next==FulfillmentStatus.SHIPPED;case SHIPPED->next==FulfillmentStatus.DELIVERED||next==FulfillmentStatus.RTO;case DELIVERED->next==FulfillmentStatus.RETURNED;default->false;};}
    private static String clean(String value){return value==null||value.isBlank()?null:value.trim();}
    private static OrderItemResponse toResponse(OrderItem i){return new OrderItemResponse(null,i.getEbookTitle(),null,i.getUnitPrice(),i.getCurrency(),i.getQuantity(),i.getProductType().name(),i.getPhysicalBook().getId(),i.getFulfillmentStatus().name(),i.getCourierName(),i.getTrackingNumber(),i.getTrackingUrl(),i.getId());}
}
