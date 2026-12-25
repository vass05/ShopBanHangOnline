package com.helishop.core.modules.order.service;

import com.helishop.core.modules.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.order-expiry.enabled", matchIfMissing = true)
public class OrderExpiryWorker {
    private final OrderRepository orders;
    private final OrderLifecycleService lifecycle;

    @Scheduled(fixedDelayString = "${app.order-expiry.delay-ms:30000}", initialDelayString = "${app.order-expiry.delay-ms:30000}")
    public void run() {
        for (Long id : orders.expiredIds(OrderPaymentPolicy.now(), PageRequest.of(0, 100))) {
            try {
                // Each order has its own transaction. A payment may have arrived after the scan.
                lifecycle.expire(id);
            } catch (RuntimeException ex) {
                log.error("Chưa thể xử lý đơn quá hạn {}, sẽ thử lại", id, ex);
            }
        }
    }
}
