package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.AdminPaymentActionResponse;
import com.ebookmarketplace.backend.dto.AdminPaymentItemResponse;
import com.ebookmarketplace.backend.dto.AdminPaymentResponse;
import com.ebookmarketplace.backend.dto.PaymentResponse;
import com.ebookmarketplace.backend.dto.RazorpayOrderResponse;
import com.ebookmarketplace.backend.dto.RazorpayVerifyRequest;
import com.ebookmarketplace.backend.entity.CustomerOrder;
import com.ebookmarketplace.backend.entity.OrderItem;
import com.ebookmarketplace.backend.entity.OrderStatus;
import com.ebookmarketplace.backend.entity.Payment;
import com.ebookmarketplace.backend.entity.PaymentMethod;
import com.ebookmarketplace.backend.entity.PaymentStatus;
import com.ebookmarketplace.backend.entity.ReservationStatus;
import com.ebookmarketplace.backend.entity.Purchase;
import com.ebookmarketplace.backend.repository.CustomerOrderRepository;
import com.ebookmarketplace.backend.repository.PaymentRepository;
import com.ebookmarketplace.backend.repository.PurchaseRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

@Service
public class PaymentService {

    private final CurrentUserService currentUserService;
    private final CustomerOrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PurchaseRepository purchaseRepository;
    private final PaymentScreenshotStorageService screenshotStorageService;
    private final RazorpayGateway razorpayGateway;
    private final InventoryReservationService inventoryReservations;

    public PaymentService(
            CurrentUserService currentUserService,
            CustomerOrderRepository orderRepository,
            PaymentRepository paymentRepository,
            PurchaseRepository purchaseRepository,
            PaymentScreenshotStorageService screenshotStorageService,
            RazorpayGateway razorpayGateway,
            InventoryReservationService inventoryReservations) {

        this.currentUserService = currentUserService;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.purchaseRepository = purchaseRepository;
        this.screenshotStorageService = screenshotStorageService;
        this.razorpayGateway = razorpayGateway;
        this.inventoryReservations = inventoryReservations;
    }

    @Transactional
    public RazorpayOrderResponse createRazorpayOrder(Jwt jwt, Long orderId, Long paymentId) {
        var user = currentUserService.getRequiredUser(jwt);
        Payment payment = paymentRepository.findByIdAndOrderIdAndUserIdForUpdate(
                        paymentId, orderId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        CustomerOrder order = payment.getOrder();

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("This order is not awaiting payment");
        }

        RazorpayGateway.ProviderOrder providerOrder;
        if (payment.getProviderOrderId() != null && !payment.getProviderOrderId().isBlank()) {
            providerOrder = new RazorpayGateway.ProviderOrder(
                    payment.getProviderOrderId(),
                    razorpayGateway.toSubunits(payment.getAmount()),
                    payment.getCurrency());
        } else {
            providerOrder = razorpayGateway.createOrder(order.getId(), payment.getAmount(), payment.getCurrency());
            payment.initializeRazorpayOrder(providerOrder.id());
        }

        return new RazorpayOrderResponse(
                payment.getId(),
                razorpayGateway.getKeyId(),
                providerOrder.id(),
                providerOrder.amount(),
                providerOrder.currency(),
                razorpayGateway.getMode());
    }

    @Transactional
    public PaymentResponse verifyRazorpayPayment(Jwt jwt, Long orderId, Long paymentId, RazorpayVerifyRequest request) {
        var user = currentUserService.getRequiredUser(jwt);
        Payment payment = paymentRepository.findByIdAndOrderIdAndUserIdForUpdate(
                        paymentId, orderId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        CustomerOrder order = payment.getOrder();

        if (payment.getPaymentMethod() != PaymentMethod.RAZORPAY || payment.getProviderOrderId() == null) {
            throw new IllegalStateException("This payment was not initialized with Razorpay");
        }
        if (!payment.getProviderOrderId().equals(request.razorpayOrderId())) {
            throw new IllegalArgumentException("Razorpay order does not match this payment");
        }
        if (payment.getStatus() == PaymentStatus.VERIFIED && request.razorpayPaymentId().equals(payment.getProviderPaymentId())) {
            return toPaymentResponse(payment);
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("This payment cannot be verified in its current state");
        }
        if (!razorpayGateway.verifySignature(
                payment.getProviderOrderId(), request.razorpayPaymentId(), request.razorpaySignature())) {
            throw new IllegalArgumentException("Razorpay payment signature is invalid");
        }

        RazorpayGateway.ProviderPayment providerPayment = razorpayGateway.fetchPayment(request.razorpayPaymentId());
        validateRazorpayPayment(payment, providerPayment);
        if ("authorized".equals(providerPayment.status())) {
            providerPayment = razorpayGateway.capturePayment(providerPayment, payment.getCurrency());
            validateRazorpayPayment(payment, providerPayment);
        }
        if (!"captured".equals(providerPayment.status())) {
            throw new IllegalStateException("Razorpay has not captured this payment yet");
        }

        payment.verifyRazorpayPayment(providerPayment.id());
        order.markPaid();
        inventoryReservations.commitOrder(order.getId());
        grantPurchasedBooks(order);
        return toPaymentResponse(payment);
    }

    private void validateRazorpayPayment(Payment payment, RazorpayGateway.ProviderPayment providerPayment) {
        if (!payment.getProviderOrderId().equals(providerPayment.orderId())
                || providerPayment.amount() != razorpayGateway.toSubunits(payment.getAmount())
                || !payment.getCurrency().equalsIgnoreCase(providerPayment.currency())) {
            throw new IllegalArgumentException("Razorpay payment details do not match the order");
        }
    }

    private void grantPurchasedBooks(CustomerOrder order) {
        for (OrderItem item : order.getItems()) {
            if (item.getEbook() == null) continue;
            if (!purchaseRepository.existsByUserIdAndEbookId(order.getUser().getId(), item.getEbook().getId())) {
                purchaseRepository.save(new Purchase(order.getUser(), item.getEbook(), item));
            }
        }
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(), payment.getPaymentMethod().name(), payment.getStatus().name(),
                payment.getAmount(), payment.getCurrency(), payment.getProviderPaymentId(), payment.getSubmittedAt());
    }

    // ---------------------------------------------------------
    // Customer: Submit UPI payment
    // ---------------------------------------------------------

    @Transactional
    public PaymentResponse submitUpiPayment(
            Jwt jwt,
            Long orderId,
            Long paymentId,
            String transactionReference,
            MultipartFile screenshot) {

        var user = currentUserService.getRequiredUser(jwt);

        if (transactionReference == null || transactionReference.isBlank()) {
            throw new IllegalArgumentException(
                    "UPI transaction ID / UTR is required");
        }

        transactionReference = transactionReference.trim();

        if (transactionReference.length() > 150) {
            throw new IllegalArgumentException(
                    "UPI transaction ID is too long");
        }

        CustomerOrder order = orderRepository
                .findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        Payment payment = paymentRepository
                .findByIdAndOrderUserId(paymentId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        if (!payment.getOrder().getId().equals(order.getId())) {
            throw new IllegalArgumentException(
                    "Payment does not belong to this order");
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                    "This order is not awaiting payment");
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "This payment attempt has already been processed");
        }

        if (paymentRepository.existsByTransactionReferenceIgnoreCase(
                transactionReference)) {
            throw new IllegalArgumentException(
                    "This UPI transaction ID has already been submitted");
        }

        String screenshotPath = screenshotStorageService.store(screenshot);

        registerRollbackCleanup(screenshotPath);

        try {
            payment.submitUpiPayment(
                    transactionReference,
                    screenshotPath);

            order.markPaymentSubmitted();

            Payment savedPayment = paymentRepository.saveAndFlush(payment);

            return new PaymentResponse(
                    savedPayment.getId(),
                    savedPayment.getPaymentMethod().name(),
                    savedPayment.getStatus().name(),
                    savedPayment.getAmount(),
                    savedPayment.getCurrency(),
                    savedPayment.getTransactionReference(),
                    savedPayment.getSubmittedAt());

        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException(
                    "This UPI transaction ID has already been submitted",
                    exception);
        }
    }

    // ---------------------------------------------------------
    // Admin: List submitted payments
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<AdminPaymentResponse> getSubmittedPayments(
            int page,
            int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        return paymentRepository
                .findAllByStatusOrderBySubmittedAtAsc(
                        PaymentStatus.SUBMITTED,
                        PageRequest.of(page, size))
                .map(this::toAdminPaymentResponse);
    }

    private AdminPaymentResponse toAdminPaymentResponse(Payment payment) {

        CustomerOrder order = payment.getOrder();

        var customer = order.getUser();

        var items = order.getItems()
                .stream()
                .map(this::toAdminPaymentItemResponse)
                .toList();

        return new AdminPaymentResponse(
                payment.getId(),
                order.getId(),
                customer.getFullName(),
                customer.getEmail(),
                payment.getPaymentMethod().name(),
                payment.getStatus().name(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getTransactionReference(),
                payment.getSubmittedAt(),
                payment.getScreenshotStoragePath() != null,
                items);
    }

    private AdminPaymentItemResponse toAdminPaymentItemResponse(
            OrderItem item) {

        return new AdminPaymentItemResponse(
                item.getEbook() == null ? null : item.getEbook().getId(),
                item.getEbookTitle(),
                item.getAuthor() != null
                        ? item.getAuthor().getId()
                        : null,
                item.getUnitPrice(),
                item.getCurrency(),
                item.getQuantity());
    }

    // ---------------------------------------------------------
    // Admin: Verify payment
    // ---------------------------------------------------------

    @Transactional
    public AdminPaymentActionResponse verifyPayment(
            Jwt jwt,
            Long paymentId) {

        var admin = currentUserService.getRequiredUser(jwt);

        Payment payment = paymentRepository
                .findByIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        validateAdminUpiPayment(payment);

        CustomerOrder order = payment.getOrder();

        if (order.getStatus() != OrderStatus.PAYMENT_SUBMITTED) {
            throw new IllegalStateException(
                    "Order is not awaiting payment verification");
        }

        // Change payment status.
        payment.verify(admin);

        // Mark the order as paid.
        order.markPaid();
        inventoryReservations.commitOrder(order.getId());

        // Grant library access.
        for (OrderItem item : order.getItems()) {

            if (item.getEbook() == null) continue;

            boolean alreadyPurchased = purchaseRepository.existsByUserIdAndEbookId(
                    order.getUser().getId(),
                    item.getEbook().getId());

            if (!alreadyPurchased) {
                Purchase purchase = new Purchase(
                        order.getUser(),
                        item.getEbook(),
                        item);

                purchaseRepository.save(purchase);
            }
        }

        return new AdminPaymentActionResponse(
                payment.getId(),
                payment.getStatus().name(),
                order.getId(),
                order.getStatus().name(),
                payment.getVerifiedAt(),
                payment.getRejectionReason());
    }

    // ---------------------------------------------------------
    // Admin: Reject payment
    // ---------------------------------------------------------

    @Transactional
    public AdminPaymentActionResponse rejectPayment(
            Jwt jwt,
            Long paymentId,
            String reason) {

        var admin = currentUserService.getRequiredUser(jwt);

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Payment rejection reason is required");
        }

        if (reason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Payment rejection reason cannot exceed 1000 characters");
        }

        Payment payment = paymentRepository
                .findByIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        validateAdminUpiPayment(payment);

        CustomerOrder order = payment.getOrder();

        if (order.getStatus() != OrderStatus.PAYMENT_SUBMITTED) {
            throw new IllegalStateException(
                    "Order is not awaiting payment verification");
        }

        payment.reject(admin, reason);

        // Allow the customer to retry payment.
        order.markPaymentRejected();
        inventoryReservations.releaseOrder(order.getId(), ReservationStatus.RELEASED);

        return new AdminPaymentActionResponse(
                payment.getId(),
                payment.getStatus().name(),
                order.getId(),
                order.getStatus().name(),
                payment.getVerifiedAt(),
                payment.getRejectionReason());
    }

    // ---------------------------------------------------------
    // Admin: Retrieve private screenshot
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public Path getPaymentScreenshot(Long paymentId) {

        Payment payment = paymentRepository
                .findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        validateAdminUpiPayment(payment);

        return screenshotStorageService.resolvePath(
                payment.getScreenshotStoragePath());
    }

    private void validateAdminUpiPayment(Payment payment) {

        if (payment.getPaymentMethod() != PaymentMethod.UPI_MANUAL) {
            throw new IllegalStateException(
                    "This operation is only supported for manual UPI payments");
        }
    }

    // ---------------------------------------------------------
    // Screenshot cleanup if customer submission rolls back
    // ---------------------------------------------------------

    private void registerRollbackCleanup(String screenshotPath) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {
                            screenshotStorageService.delete(screenshotPath);
                        }
                    }
                });
    }
}
