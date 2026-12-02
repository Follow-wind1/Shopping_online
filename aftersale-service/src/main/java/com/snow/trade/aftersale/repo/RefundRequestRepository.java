package com.snow.trade.aftersale.repo;

import com.snow.trade.aftersale.entity.RefundRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {

    List<RefundRequest> findByApplicantIdOrderByIdDesc(Long applicantId);

    List<RefundRequest> findByStatusOrderByIdAsc(Integer status);

    List<RefundRequest> findAllByOrderByIdDesc();

    boolean existsByOrderIdAndStatusIn(Long orderId, List<Integer> statuses);
}
