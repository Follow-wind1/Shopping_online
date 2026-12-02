package com.snow.trade.chat.repo;

import com.snow.trade.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionIdOrderByIdAsc(Long sessionId);

    List<ChatMessage> findTop50BySessionIdOrderByIdDesc(Long sessionId);
}
