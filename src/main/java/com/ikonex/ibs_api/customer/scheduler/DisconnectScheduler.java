package com.ikonex.ibs_api.customer.scheduler;

import com.ikonex.ibs_api.customer.entity.PppoeAccount;
import com.ikonex.ibs_api.customer.entity.PppoeSubscription;
import com.ikonex.ibs_api.customer.enums.PppoeSubscriptionStatus;
import com.ikonex.ibs_api.customer.repository.PppoeAccountRepository;
import com.ikonex.ibs_api.customer.repository.PppoeSubscriptionRepository;
import com.ikonex.ibs_api.customer.service.MikrotikService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DisconnectScheduler {
    private final PppoeSubscriptionRepository pppoeSubscriptionRepository;
    private final PppoeAccountRepository pppoeAccountRepository;
    private final MikrotikService mikrotikService;

    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void disconnectExpiredUsers() {
        log.info("[Scheduler] Running expired PPPoE disconnect sweep...");
        LocalDate today = LocalDate.now();

        List<PppoeSubscription> expiredSubs = pppoeSubscriptionRepository
                .findByExpiryDateLessThanEqualAndStatus(today, PppoeSubscriptionStatus.ACTIVE);

        if (expiredSubs.isEmpty()) {
            return;
        }

        log.info("[Scheduler] Found {} expired PPPoE subscriptions to disconnect", expiredSubs.size());

        for (PppoeSubscription subscription : expiredSubs) {
            subscription.setStatus(PppoeSubscriptionStatus.EXPIRED);
            subscription.setIsActive(false);
            pppoeSubscriptionRepository.save(subscription);

            List<PppoeAccount> accounts = pppoeAccountRepository.findByCustomerId(subscription.getCustomerId());
            for (PppoeAccount account : accounts) {
                try {
                    mikrotikService.disconnectUser(account.getUsername());
                    log.info("[Scheduler] Disconnected PPPoE user {} (customer {})",
                            account.getUsername(), subscription.getCustomerId());
                } catch (Exception e) {
                    log.error("[Scheduler] Failed to disconnect PPPoE user {} on router {}: {}",
                            account.getUsername(), account.getRouterId(), e.getMessage());
                }
            }
        }

        log.info("[Scheduler] PPPoE disconnect sweep complete. Processed {} subscriptions.", expiredSubs.size());
    }
}
