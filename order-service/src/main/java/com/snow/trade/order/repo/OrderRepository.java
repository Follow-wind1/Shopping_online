package com.snow.trade.order.repo;

import com.snow.trade.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByBuyerIdOrderByIdDesc(Long buyerId);

    List<Order> findBySellerIdOrderByIdDesc(Long sellerId);

    Optional<Order> findByIdAndBuyerId(Long id, Long buyerId);

    List<Order> findAllByOrderByIdDesc();
}
