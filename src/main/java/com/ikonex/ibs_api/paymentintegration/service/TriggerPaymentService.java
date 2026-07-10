package com.ikonex.ibs_api.paymentintegration.service;

import com.ikonex.ibs_api.common.exception.ApiException;
import com.ikonex.ibs_api.networkdevice.service.HotspotSessionService;
import com.ikonex.ibs_api.paymentintegration.dto.MpesaCallbackDto;
import com.ikonex.ibs_api.paymentintegration.dto.StkPushResponseDto;
import com.ikonex.ibs_api.paymentintegration.dto.TriggerPaymentRequest;
import com.ikonex.ibs_api.paymentintegration.dto.TriggerPaymentResponse;
import com.ikonex.ibs_api.paymentintegration.entity.TriggerPayment;
import com.ikonex.ibs_api.paymentintegration.repository.TriggerPaymentRepository;
import com.ikonex.ibs_api.systemsetup.entity.NetPackage;
import com.ikonex.ibs_api.systemsetup.repository.NetPackageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TriggerPaymentService {

    private final TriggerPaymentRepository triggerPaymentRepository;
    private final NetPackageRepository netPackageRepository;
    private final MpesaService mpesaService;
    private final HotspotSessionService hotspotSessionService;

    public TriggerPaymentResponse triggerPayment(TriggerPaymentRequest request) {
        NetPackage netPackage = netPackageRepository.findById(request.getPackageId())
                .orElseThrow(() -> new ApiException("Package not found with id: " + request.getPackageId(), HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(netPackage.getActiveStatus())) {
             throw new ApiException("Package is inactive", HttpStatus.BAD_REQUEST);
        }
        String amount = netPackage.getPrice().toBigInteger().toString();
        TriggerPayment payment = TriggerPayment.builder()
                .packageId(request.getPackageId().intValue())
                .customerNumber(request.getCustomerNumber())
                .paymentmode(request.getPaymentmode())
                .issuccessfull(false)
                .status("PENDING")
                .build();
        TriggerPayment saved = triggerPaymentRepository.save(payment);
        try {
            StkPushResponseDto stkResponse = mpesaService.initiateStkPush(
                    request.getCustomerNumber(), amount, netPackage.getPackageName());
            log.info("STK Push sent. CheckoutRequestID: {}", stkResponse.getCheckoutRequestID());

            saved.setCheckoutRequestId(stkResponse.getCheckoutRequestID());
            triggerPaymentRepository.save(saved);
        } catch (Exception e) {
            log.error("STK Push failed: {}", e.getMessage());
            saved.setStatus("STK_FAILED");
            triggerPaymentRepository.save(saved);
        }
        return toResponse(saved, netPackage.getPackageName());
    }

    @Transactional
    public void handleCallback(MpesaCallbackDto callbackDto) {
        var stkCallback = callbackDto.getBody().getStkCallback();
        String checkoutRequestId = stkCallback.getCheckoutRequestID();
        int resultCode = stkCallback.getResultCode();
        boolean isSuccessful = resultCode == 0;
        log.info("M-Pesa Callback - CheckoutRequestID: {} ResultCode: {} Desc: {}",
                checkoutRequestId, resultCode, stkCallback.getResultDesc());

        // FIX M6: Lookup by CheckoutRequestID (not phone/mpesaReceipt)
        TriggerPayment payment = triggerPaymentRepository.findByCheckoutRequestId(checkoutRequestId)
                .orElseThrow(() -> {
                    log.error("Orphaned Payment! No pending transaction for CheckoutRequestID: {}", checkoutRequestId);
                    return new RuntimeException("No pending transaction found for CheckoutRequestID: " + checkoutRequestId);
                });

        // Prevent double-processing
        if (Boolean.TRUE.equals(payment.getIssuccessfull())) {
            log.warn("Callback already processed for CheckoutRequestID: {}", checkoutRequestId);
            return;
        }

        if (isSuccessful) {
            String mpesaReceipt = null;
            String phone = null;
            BigDecimal amount = BigDecimal.ZERO;

            if (stkCallback.getCallbackMetadata() != null) {
                for (var item : stkCallback.getCallbackMetadata().getItem()) {
                    log.info("  {} = {}", item.getName(), item.getValue());
                    switch (item.getName()) {
                        case "MpesaReceiptNumber" -> mpesaReceipt = String.valueOf(item.getValue());
                        case "PhoneNumber"        -> phone = normalizePhone(String.valueOf(item.getValue()));
                        case "Amount"             -> amount = new BigDecimal(String.valueOf(item.getValue()));
                    }
                }
            }

            payment.setIssuccessfull(true);
            payment.setMpesaReceipt(mpesaReceipt);
            payment.setStatus("COMPLETED");
            triggerPaymentRepository.save(payment);
            log.info("Payment confirmed! Receipt: {}. Provisioning network access...", mpesaReceipt);

            // Activate hotspot session tied to this payment
            if (phone != null) {
                try {
                    var session = hotspotSessionService.activateSession(phone, mpesaReceipt, amount);
                    payment.setVoucherCode(session.getVoucherCode());
                    session.setPaymentId(payment.getIdxno());
                    triggerPaymentRepository.save(payment);
                    log.info("Hotspot session activated — voucher: {}, phone: {}, ref: {}",
                            session.getVoucherCode(), phone, mpesaReceipt);
                } catch (Exception e) {
                    log.error("Failed to activate hotspot session: {}", e.getMessage(), e);
                }
            }
        } else {
            String desc = stkCallback.getResultDesc();
            log.warn("Payment failed for CheckoutRequestID: {}. Reason: {}", checkoutRequestId, desc);
            payment.setIssuccessfull(false);
            payment.setStatus("FAILED: " + desc);
            triggerPaymentRepository.save(payment);
        }
    }

    public List<TriggerPaymentResponse> getPayments(String paymentmode, Boolean issuccessfull) {
        return triggerPaymentRepository.findByFilters(paymentmode, issuccessfull).stream()
                .map(payment -> {
                    String packageName = netPackageRepository.findById(payment.getPackageId().longValue())
                            .map(NetPackage::getPackageName).orElse("Unknown Package");
                    return toResponse(payment, packageName);
                }).collect(Collectors.toList());
    }

    private TriggerPaymentResponse toResponse(TriggerPayment payment, String packageName) {
        return TriggerPaymentResponse.builder()
                .idxno(payment.getIdxno())
                .packageId(payment.getPackageId().longValue())
                .packageName(packageName)
                .customerNumber(payment.getCustomerNumber())
                .paymentmode(payment.getPaymentmode())
                .issuccessfull(payment.getIssuccessfull())
                .datecreated(payment.getDatecreated())
                .voucherCode(payment.getVoucherCode())
                .build();
    }

    private String normalizePhone(String phone) {
        if (phone == null) return null;
        if (phone.startsWith("254"))  return "0" + phone.substring(3);
        if (phone.startsWith("+254")) return "0" + phone.substring(4);
        return phone;
    }
}
