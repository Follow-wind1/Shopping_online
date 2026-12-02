package com.snow.trade.logistics.repo;

import com.snow.trade.logistics.entity.LogisticsRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LogisticsRepository extends JpaRepository<LogisticsRecord, Long> {

    Optional<LogisticsRecord> findByOrderId(Long orderId);

    Optional<LogisticsRecord> findByTrackingNo(String trackingNo);
}
