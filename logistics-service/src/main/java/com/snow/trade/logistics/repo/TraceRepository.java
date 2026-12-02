package com.snow.trade.logistics.repo;

import com.snow.trade.logistics.entity.LogisticsTrace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TraceRepository extends JpaRepository<LogisticsTrace, Long> {

    List<LogisticsTrace> findByRecordIdOrderByIdAsc(Long recordId);
}
