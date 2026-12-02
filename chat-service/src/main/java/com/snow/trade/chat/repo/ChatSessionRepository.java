package com.snow.trade.chat.repo;

import com.snow.trade.chat.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    Optional<ChatSession> findByBuyerIdAndSellerIdAndProductId(Long buyerId, Long sellerId, Long productId);

    List<ChatSession> findByBuyerIdOrSellerIdOrderByLastMessageAtDesc(Long buyerId, Long sellerId);
}
