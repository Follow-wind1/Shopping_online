package com.snow.trade.aftersale.repo;

import com.snow.trade.aftersale.entity.RefundImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefundImageRepository extends JpaRepository<RefundImage, Long> {
    Optional<RefundImage> findByRequestIdAndPosition(Long requestId, int position);
}
