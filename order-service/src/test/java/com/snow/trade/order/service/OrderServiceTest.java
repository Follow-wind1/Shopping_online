package com.snow.trade.order.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.order.client.PaymentClient;
import com.snow.trade.order.client.ProductClient;
import com.snow.trade.order.dto.Dtos;
import com.snow.trade.order.entity.Order;
import com.snow.trade.order.repo.LogisticsRepository;
import com.snow.trade.order.repo.OrderItemRepository;
import com.snow.trade.order.repo.OrderRepository;
import com.snow.trade.order.repo.PaymentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单服务单元测试：状态机与越权校验。
 */
class OrderServiceTest {

    private OrderRepository orders;
    private OrderItemRepository items;
    private PaymentRepository payments;
    private LogisticsRepository logistics;
    private ProductClient productClient;
    private PaymentClient paymentClient;
    private OrderService service;

    @BeforeEach
    void setUp() {
        orders = mock(OrderRepository.class);
        items = mock(OrderItemRepository.class);
        payments = mock(PaymentRepository.class);
        logistics = mock(LogisticsRepository.class);
        productClient = mock(ProductClient.class);
        paymentClient = mock(PaymentClient.class);
        service = new OrderService(orders, items, payments, logistics, productClient, paymentClient);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private Order order(long id, long buyerId, long sellerId, int status) {
        Order o = new Order();
        o.setId(id);
        o.setOrderNo("SO" + id);
        o.setBuyerId(buyerId);
        o.setSellerId(sellerId);
        o.setStatus(status);
        o.setTotalAmount(new BigDecimal("100.00"));
        return o;
    }

    @Test
    @DisplayName("支付：非待付款订单不能支付（400）")
    void pay_wrongStatus() {
        UserContext.set(1L, 0);
        when(orders.findByIdAndBuyerIdForUpdate(1L, 1L)).thenReturn(Optional.of(order(1L, 1L, 2L, 1)));

        assertThatThrownBy(() -> service.pay(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("订单不是待付款状态");
        verify(paymentClient, never()).pay(anyLong(), any());
    }

    @Test
    @DisplayName("发货：非卖家发货被拒绝（403）")
    void ship_notSeller() {
        UserContext.set(3L, 0);
        when(orders.findForUpdateById(1L)).thenReturn(Optional.of(order(1L, 1L, 2L, 1)));

        assertThatThrownBy(() -> service.ship(1L, new Dtos.ShipReq("顺丰速运", "SF1")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有卖家可以发货")
                .extracting("code").isEqualTo(403);
    }

    @Test
    @DisplayName("发货：待发货订单可由卖家发货，状态推进为待收货")
    void ship_ok() {
        UserContext.set(2L, 1);
        when(orders.findForUpdateById(1L)).thenReturn(Optional.of(order(1L, 1L, 2L, 1)));
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(logistics.findFirstByOrderIdOrderByIdDesc(1L)).thenReturn(Optional.empty());
        when(items.findByOrderId(1L)).thenReturn(java.util.List.of());
        when(payments.findFirstByOrderIdAndStatus(anyLong(), any())).thenReturn(Optional.empty());

        service.ship(1L, new Dtos.ShipReq("顺丰速运", "SF123456"));

        verify(orders).save(org.mockito.ArgumentMatchers.argThat(o -> o.getStatus() == 2 && "SF123456".equals(o.getTrackingNo())));
    }

    @Test
    @DisplayName("确认收货：只有待收货订单可以确认（400）")
    void confirm_wrongStatus() {
        UserContext.set(1L, 0);
        when(orders.findByIdAndBuyerIdForUpdate(1L, 1L)).thenReturn(Optional.of(order(1L, 1L, 2L, 1)));

        assertThatThrownBy(() -> service.confirm(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("订单不是待收货状态");
    }

    @Test
    @DisplayName("撤销：已发货订单不能撤销（400）")
    void cancel_wrongStatus() {
        UserContext.set(1L, 0);
        when(orders.findByIdAndBuyerIdForUpdate(1L, 1L)).thenReturn(Optional.of(order(1L, 1L, 2L, 2)));

        assertThatThrownBy(() -> service.cancel(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("当前状态不可撤销");
    }
}
