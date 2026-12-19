package com.snow.trade.payment.controller;

import com.snow.trade.common.ApiResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformPayControllerTest {

    private final PlatformPayController controller = new PlatformPayController();

    @Test
    void repeatedPaymentReturnsSameTransaction() {
        Map<String, Object> request = Map.of("orderId", 10L, "amount", new BigDecimal("12.50"));

        ApiResult<Map<String, Object>> first = controller.pay(request);
        ApiResult<Map<String, Object>> second = controller.pay(request);

        assertThat(first.getCode()).isZero();
        assertThat(second.getCode()).isZero();
        assertThat(second.getData().get("transactionId")).isEqualTo(first.getData().get("transactionId"));
    }

    @Test
    void refundRequiresMatchingSuccessfulPaymentAndIsIdempotent() {
        Map<String, Object> payment = Map.of("orderId", 11L, "amount", new BigDecimal("20.00"));
        Map<String, Object> refund = Map.of("orderId", 11L, "amount", new BigDecimal("20.00"));

        assertThat(controller.refund(refund).getCode()).isEqualTo(400);
        assertThat(controller.pay(payment).getCode()).isZero();
        assertThat(controller.refund(Map.of("orderId", 11L, "amount", new BigDecimal("19.99"))).getCode()).isEqualTo(400);
        assertThat(controller.refund(refund).getCode()).isZero();
        assertThat(controller.refund(refund).getCode()).isZero();
        assertThat(controller.record(11L).getData().get("status")).isEqualTo("REFUNDED");
    }
}
