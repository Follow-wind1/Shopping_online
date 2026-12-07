package com.snow.trade.product.repo;

import com.snow.trade.product.entity.TraceabilityLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TraceabilityLinkRepository extends JpaRepository<TraceabilityLink, Long> {

    Optional<TraceabilityLink> findByProductId(Long productId);

    boolean existsBySourceOrderId(Long sourceOrderId);

    List<TraceabilityLink> findBySourceOrderIdIn(List<Long> sourceOrderIds);
}
