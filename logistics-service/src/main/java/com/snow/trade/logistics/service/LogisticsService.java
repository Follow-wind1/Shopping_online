package com.snow.trade.logistics.service;

import com.snow.trade.common.BizException;
import com.snow.trade.logistics.entity.LogisticsRecord;
import com.snow.trade.logistics.entity.LogisticsTrace;
import com.snow.trade.logistics.repo.LogisticsRepository;
import com.snow.trade.logistics.repo.TraceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LogisticsService {

    private static final String[] NODES = {"已揽收", "运输中", "派送中", "已签收"};

    private final LogisticsRepository records;
    private final TraceRepository traces;
    private final WebClient orderClient;

    public LogisticsService(LogisticsRepository records, TraceRepository traces,
                            @Value("${trade.order-service-url}") String orderUrl) {
        this.records = records;
        this.traces = traces;
        this.orderClient = WebClient.builder().baseUrl(orderUrl).build();
    }

    /** 订单发货时由订单服务调用，建立物流单与首条轨迹。 */
    @Transactional
    public Map<String, Object> collect(Long orderId, String trackingNo, String company, String origin) {
        LogisticsRecord rec = records.findByOrderId(orderId).orElseGet(LogisticsRecord::new);
        rec.setOrderId(orderId);
        rec.setTrackingNo(trackingNo);
        rec.setCompany(company);
        rec.setStatus(0);
        rec.setCurrentLocation(origin == null || origin.isBlank() ? "卖家所在地" : origin);
        rec.setUpdatedAt(LocalDateTime.now());
        if (rec.getCreatedAt() == null) {
            rec.setCreatedAt(LocalDateTime.now());
        }
        records.save(rec);
        addTrace(rec, rec.getCurrentLocation(), NODES[0]);
        LogisticsRecord done = rec;
        runAfterCommit(() -> notifyOrder(done, 0));
        return view(rec);
    }

    private void runAfterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /** 模拟物流公司推送轨迹，推进节点并回写订单。 */
    @Transactional
    public Map<String, Object> push(String trackingNo, String location, Integer status) {
        LogisticsRecord rec = records.findByTrackingNo(trackingNo)
                .orElseThrow(() -> new BizException(404, "物流单不存在"));
        return advance(rec, location, status);
    }

    @Transactional
    public Map<String, Object> next(Long orderId) {
        LogisticsRecord rec = records.findByOrderId(orderId)
                .orElseThrow(() -> new BizException(404, "该订单还没有物流记录"));
        int next = Math.min(3, rec.getStatus() + 1);
        String location = switch (next) {
            case 1 -> "区域分拨中心";
            case 2 -> "派送中（收货地址所在片区）";
            default -> "收货地址签收";
        };
        return advance(rec, location, next);
    }

    private Map<String, Object> advance(LogisticsRecord rec, String location, Integer status) {
        int target = status == null ? Math.min(3, rec.getStatus() + 1) : Math.max(0, Math.min(3, status));
        if (target < rec.getStatus()) {
            throw new BizException(400, "物流状态不可以回退");
        }
        rec.setStatus(target);
        rec.setCurrentLocation(location == null || location.isBlank() ? rec.getCurrentLocation() : location);
        rec.setUpdatedAt(LocalDateTime.now());
        records.save(rec);
        addTrace(rec, rec.getCurrentLocation(), NODES[target]);
        notifyOrder(rec, target);
        return view(rec);
    }

    private void addTrace(LogisticsRecord rec, String location, String description) {
        LogisticsTrace t = new LogisticsTrace();
        t.setRecordId(rec.getId());
        t.setLocation(location);
        t.setDescription(description);
        t.setTracedAt(LocalDateTime.now());
        traces.save(t);
    }

    /** 把物流状态回写订单服务（失败不影响物流侧数据）。 */
    private void notifyOrder(LogisticsRecord rec, int status) {
        try {
            orderClient.post()
                    .uri(uri -> uri.path("/api/order/internal/" + rec.getOrderId() + "/logistics")
                            .queryParam("status", status)
                            .queryParam("location", rec.getCurrentLocation())
                            .build())
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (Exception ignored) {
            // 订单服务不可用时只记录本地轨迹，稍后可由 /transit 重推
        }
    }

    public Map<String, Object> detail(Long orderId) {
        LogisticsRecord rec = records.findByOrderId(orderId)
                .orElseThrow(() -> new BizException(404, "该订单还没有物流记录"));
        Map<String, Object> out = view(rec);
        List<Map<String, Object>> list = traces.findByRecordIdOrderByIdAsc(rec.getId()).stream()
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("location", t.getLocation());
                    m.put("description", t.getDescription());
                    m.put("tracedAt", t.getTracedAt());
                    return m;
                }).toList();
        out.put("traces", list);
        return out;
    }

    private Map<String, Object> view(LogisticsRecord rec) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", rec.getOrderId());
        m.put("trackingNo", rec.getTrackingNo());
        m.put("company", rec.getCompany());
        m.put("currentLocation", rec.getCurrentLocation());
        m.put("status", rec.getStatus());
        m.put("statusName", NODES[rec.getStatus()]);
        m.put("updatedAt", rec.getUpdatedAt());
        return m;
    }
}
