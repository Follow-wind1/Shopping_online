package com.snow.trade.aftersale.repo;

import com.snow.trade.aftersale.entity.RefundRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefundRequest> findForUpdateById(Long id);

    List<RefundRequest> findBySellerIdOrderByIdDesc(Long sellerId);

    List<RefundRequest> findByApplicantIdOrderByIdDesc(Long applicantId);

    List<RefundRequest> findByStatusOrderByIdAsc(Integer status);

    List<RefundRequest> findAllByOrderByIdDesc();

    boolean existsByOrderIdAndStatusIn(Long orderId, List<Integer> statuses);
}
