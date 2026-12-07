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
            if (resp == null) {
                throw new BizException(503, "商品服务无响应");
            }
            if (resp.getCode() != 0 || resp.getData() == null) {
                throw new BizException(resp.getCode() == 0 ? 404 : resp.getCode(),
                        resp.getMessage() == null ? "商品不存在" : resp.getMessage());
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

    /** 支付成功后累计商品销量（失败不影响主流程）。 */
    public void addSold(Long productId, int qty) {
        try {
            client.post().uri("/api/product/internal/{id}/sold?qty={qty}", productId, qty)
                    .retrieve().body(new ParameterizedTypeReference<ApiResult<Void>>() {
                    });
        } catch (Exception ignore) {
            // 销量统计失败不应影响支付结果
        }
    }

    private void call(String uri, Long productId, int qty) {
        ApiResult<Void> resp;
        try {
            resp = client.post().uri(uri, productId, qty).retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (Exception e) {
            throw new BizException(503, "商品服务暂不可用");
        }
        if (resp == null) {
            throw new BizException(503, "商品服务无响应");
        }
        if (resp.getCode() != 0) {
            throw new BizException(resp.getCode(), resp.getMessage() == null ? "商品操作失败" : resp.getMessage());
        }
    }

    /** 批量取商品首图，用于订单列表缩略图；失败时返回空表，不影响下单流程。 */
    public Map<Long, String> covers(java.util.List<com.snow.trade.order.entity.OrderItem> rows) {
        Map<Long, String> map = new java.util.HashMap<>();
        if (rows == null || rows.isEmpty()) {
            return map;
        }
        String ids = rows.stream().map(r -> String.valueOf(r.getProductId())).distinct()
                .reduce((a, b) -> a + "," + b).orElse("");
        try {
            ApiResult<java.util.List<Map<String, Object>>> resp = client.get()
                    .uri("/api/product/by-ids?ids=" + ids)
                    .retrieve().body(new ParameterizedTypeReference<>() {
                    });
            if (resp != null && resp.getCode() == 0 && resp.getData() != null) {
                for (Map<String, Object> p : resp.getData()) {
                    Object id = p.get("id");
                    Object cover = p.get("coverUrl");
                    if (id != null && cover != null) {
                        map.put(Long.valueOf(String.valueOf(id)), String.valueOf(cover));
                    }
                }
            }
        } catch (Exception ignore) {
            // 封面只影响展示
        }
        return map;
    }

    public static BigDecimal price(Map<String, Object> p) {
        return new BigDecimal(String.valueOf(p.get("price")));
    }
}
