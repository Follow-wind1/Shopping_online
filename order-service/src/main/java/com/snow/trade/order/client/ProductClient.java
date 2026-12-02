package com.snow.trade.order.client;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 调用商品服务的内部接口：查询商品、锁库存、释放库存。
 */
@Component
public class ProductClient {

    private final RestClient client;

    public ProductClient(@Value("${trade.product-service-url:http://127.0.0.1:8082}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
    }

    public Map<String, Object> get(Long productId) {
        try {
            ApiResult<Map<String, Object>> resp = client.get().uri("/api/product/internal/{id}", productId)
                    .retrieve().body(new ParameterizedTypeReference<>() {
                    });
            if (resp == null || resp.getData() == null) {
                throw new BizException(404, "商品不存在");
            }
            return resp.getData();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "商品服务暂不可用");
        }
    }

    public void lock(Long productId, int qty) {
        call("/api/product/internal/{id}/lock?qty={qty}", productId, qty);
    }

    public void release(Long productId, int qty) {
        call("/api/product/internal/{id}/release?qty={qty}", productId, qty);
    }

    private void call(String uri, Long productId, int qty) {
        try {
            client.post().uri(uri, productId, qty).retrieve().body(String.class);
        } catch (Exception e) {
            throw new BizException(503, "商品服务暂不可用");
        }
    }

    public static BigDecimal price(Map<String, Object> p) {
        return new BigDecimal(String.valueOf(p.get("price")));
    }
}
