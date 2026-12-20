package com.snow.trade.chat.repo;

import com.snow.trade.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionIdOrderByIdAsc(Long sessionId);

    /** 同一交易可以由买家或卖家先发起聊天。兼容下单前通过商品页发起的会话。 */
    @Query("""
            select m from ChatMessage m, ChatSession s
            where m.sessionId = s.id
              and ((s.buyerId = :buyer and s.sellerId = :seller)
                or (s.buyerId = :seller and s.sellerId = :buyer))
              and (s.orderId = :orderId or (s.orderId is null and s.productId = :product))
              and (s.productId is null or s.productId = :product)
            order by m.sentAt, m.id
            """)
    List<ChatMessage> findForCase(@Param("buyer") Long buyer, @Param("seller") Long seller,
                                  @Param("orderId") Long orderId, @Param("product") Long product);

    List<ChatMessage> findTop50BySessionIdOrderByIdDesc(Long sessionId);
}
