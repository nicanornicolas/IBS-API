package com.ikonex.ibs_api.customer.service;

import com.ikonex.ibs_api.customer.dto.PppoePaymentRequest;
import com.ikonex.ibs_api.customer.entity.PppoePackage;
import com.ikonex.ibs_api.customer.entity.PppoePayment;
import com.ikonex.ibs_api.customer.entity.PppoeSubscription;
import com.ikonex.ibs_api.customer.enums.PppoePaymentStatus;
import com.ikonex.ibs_api.customer.enums.PppoeSubscriptionStatus;
import com.ikonex.ibs_api.customer.repository.PppoePackageRepository;
import com.ikonex.ibs_api.customer.repository.PppoePaymentRepository;
import com.ikonex.ibs_api.customer.repository.PppoeSubscriptionRepository;
import com.ikonex.ibs_api.paymentintegration.dto.MpesaCallbackDto;
import com.ikonex.ibs_api.paymentintegration.service.MpesaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PppoePaymentRepository pppoePaymentRepository;
    private final PppoeSubscriptionRepository pppoeSubscriptionRepository;
    private final PppoePackageRepository pppoePackageRepository;
    private final MpesaService mpesaService;
    private final RadiusUserService radiusUserService;

    public void initiateStkPush(PppoePaymentRequest request) {
        PppoePayment payment = PppoePayment.builder()
                .customerId(request.getCustomerId())
                .phoneNumber(request.getPhoneNumber())
                .amount(request.getAmount())
                .status(PppoePaymentStatus.PENDING)
                .isActive(true)
                .build();

        PppoePayment savedPayment = pppoePaymentRepository.save(payment);
        log.info("Saved PPPoE payment record: {}", savedPayment.getId());

        try {
            var stkResponse = mpesaService.initiateStkPush(
                    request.getPhoneNumber(),
                    request.getAmount().toBigInteger().toString(),
                    "PPPoE Package"
            );
            log.info("STK Push sent for payment {}: CheckoutRequestID: {}",
                    savedPayment.getId(), stkResponse.getCheckoutRequestID());

            savedPayment.setCheckoutRequestId(stkResponse.getCheckoutRequestID());
            pppoePaymentRepository.save(savedPayment);
        } catch (Exception e) {
            log.error("Failed to initiate STK Push for payment {}: {}", savedPayment.getId(), e.getMessage(), e);
        }
    }

    @Transactional
    public void handleMpesaCallback(MpesaCallbackDto callbackDto) {
        var stkCallback = callbackDto.getBody().getStkCallback();
        String checkoutRequestId = stkCallback.getCheckoutRequestID();
        int resultCode = stkCallback.getResultCode();
        boolean isSuccessful = resultCode == 0;

        log.info("PPPoE Callback - CheckoutRequestID: {} ResultCode: {}", checkoutRequestId, resultCode);

        PppoePayment payment = pppoePaymentRepository.findByCheckoutRequestId(checkoutRequestId)
                .orElseThrow(() -> {
                    log.error("Orphaned PPPoE payment! No record for CheckoutRequestID: {}", checkoutRequestId);
                    return new RuntimeException("No PPPoE payment found for CheckoutRequestID: " + checkoutRequestId);
                });

        if (payment.getStatus() == PppoePaymentStatus.COMPLETED) {
            log.warn("PPPoE callback already processed for CheckoutRequestID: {}", checkoutRequestId);
            return;
        }

        if (isSuccessful) {
            String mpesaReceipt = null;
            BigDecimal amount = BigDecimal.ZERO;

            if (stkCallback.getCallbackMetadata() != null) {
                for (var item : stkCallback.getCallbackMetadata().getItem()) {
                    switch (item.getName()) {
                        case "MpesaReceiptNumber" -> mpesaReceipt = String.valueOf(item.getValue());
                        case "Amount"             -> amount = new BigDecimal(String.valueOf(item.getValue()));
                    }
                }
            }

            payment.setStatus(PppoePaymentStatus.COMPLETED);
            payment.setMpesaReceipt(mpesaReceipt);
            payment.setAmount(amount);
            pppoePaymentRepository.save(payment);

            log.info("PPPoE payment confirmed! Receipt: {}. Activating subscription...", mpesaReceipt);
            renewOrActivateSubscription(payment.getCustomerId());
        } else {
            String desc = stkCallback.getResultDesc();
            log.warn("PPPoE payment failed for CheckoutRequestID: {}. Reason: {}", checkoutRequestId, desc);
            payment.setStatus(PppoePaymentStatus.FAILED);
            pppoePaymentRepository.save(payment);
        }
    }

    private void renewOrActivateSubscription(UUID customerId) {
        var subscriptionOpt = pppoeSubscriptionRepository.findByCustomerId(customerId).stream()
                .filter(s -> s.getStatus() != PppoeSubscriptionStatus.CANCELLED)
                .findFirst();

        if (subscriptionOpt.isPresent()) {
            PppoeSubscription subscription = subscriptionOpt.get();
            PppoePackage pppoePackage = pppoePackageRepository.findById(subscription.getPackageId())
                    .orElseThrow(() -> new RuntimeException("Package not found"));

            LocalDate today = LocalDate.now();
            LocalDate currentExpiry = subscription.getExpiryDate();

            LocalDate newExpiryDate;
            if (subscription.getStatus() == PppoeSubscriptionStatus.ACTIVE
                    && currentExpiry != null && currentExpiry.isAfter(today)) {
                newExpiryDate = currentExpiry.plusDays(pppoePackage.getDurationDays());
                log.info("Early renewal via payment. Extended expiry for customer {} to {}", customerId, newExpiryDate);
            } else {
                newExpiryDate = today.plusDays(pppoePackage.getDurationDays());
                subscription.setStartDate(today);
                log.info("Reactivated expired subscription via payment. New expiry for customer {} is {}", customerId, newExpiryDate);
            }

            subscription.setExpiryDate(newExpiryDate);
            subscription.setStatus(PppoeSubscriptionStatus.ACTIVE);
            subscription.setIsActive(true);
            pppoeSubscriptionRepository.save(subscription);

            log.info("PPPoE subscription renewed for customer: {} — expires: {}", customerId, newExpiryDate);
        } else {
            log.warn("No PPPoE subscription found for customer: {}", customerId);
        }
    }

    @Transactional
    public void activateSubscription(UUID customerId) {
    }
}
