package com.snow.trade.product.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.product.client.OrderClient;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.entity.Product;
import com.snow.trade.product.repo.ProductRepository;
import com.snow.trade.product.repo.ReviewRepository;
import com.snow.trade.product.repo.TraceabilityLinkRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品服务单元测试：上架校验（企业商品资格、溯源校验）。
 */
class ProductServiceTest {

    private ProductRepository products;
    private ReviewRepository reviews;
    private TraceabilityLinkRepository links;
    private OrderClient orderClient;
    private ProductService service;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        reviews = mock(ReviewRepository.class);
        links = mock(TraceabilityLinkRepository.class);
        orderClient = mock(OrderClient.class);
        service = new ProductService(products, reviews, links, orderClient);
        when(products.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(100L);
            }
            return p;
        });
        when(links.findByProductId(anyLong())).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private Dtos.CreateReq req(int type, Long traceableOrderId) {
        return new Dtos.CreateReq("测试商品", "描述", "数码", new BigDecimal("99.00"), 2, type, 1,
                List.of("/demo/test-product.png"), "", List.of(), traceableOrderId);
    }

    @Test
    @DisplayName("企业商品：普通用户发布被拒绝（403），不写库")
    void createEnterpriseProduct_needsSellerRole() {
        UserContext.set(9L, 0);

        assertThatThrownBy(() -> service.create(req(1, null)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("企业商品需要先成为企业卖家")
                .extracting("code").isEqualTo(403);
        verify(products, never()).save(any());
    }

    @Test
    @DisplayName("个人商品：普通用户可发布，初始状态为待审核")
    void createPersonalProduct_ok() {
        UserContext.set(9L, 0);

        Dtos.ProductView view = service.create(req(0, null));

        assertThat(view.status()).isZero();
        assertThat(view.type()).isZero();
        assertThat(view.traceable()).isFalse();
    }

    @Test
    @DisplayName("溯源上架：校验不通过时拒绝，并给出具体原因")
    void createWithTraceableOrder_invalid() {
        UserContext.set(9L, 0);
        when(orderClient.traceCheck(7L, 9L))
                .thenReturn(Map.of("valid", false, "reason", "订单不属于当前用户"));

        assertThatThrownBy(() -> service.create(req(0, 7L)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("溯源校验未通过")
                .hasMessageContaining("订单不属于当前用户")
                .extracting("code").isEqualTo(400);
        verify(links, never()).save(any());
    }

    @Test
    @DisplayName("溯源上架：校验通过时写入溯源关联并标记已溯源")
    void createWithTraceableOrder_ok() {
        UserContext.set(9L, 0);
        when(orderClient.traceCheck(7L, 9L)).thenReturn(Map.of("valid", true, "reason", "ok"));

        Dtos.ProductView view = service.create(req(0, 7L));

        assertThat(view.traceable()).isTrue();
        verify(links).save(any());
    }
}
