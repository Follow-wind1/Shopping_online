package com.snow.trade.user.repo;

import com.snow.trade.user.entity.EnterpriseSellerApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SellerApplicationRepository extends JpaRepository<EnterpriseSellerApplication, Long> {

    List<EnterpriseSellerApplication> findByUserIdOrderByIdDesc(Long userId);

    List<EnterpriseSellerApplication> findByStatusOrderByIdDesc(Integer status);

    List<EnterpriseSellerApplication> findAllByOrderByIdDesc();

    boolean existsByLicenseNo(String licenseNo);
}
