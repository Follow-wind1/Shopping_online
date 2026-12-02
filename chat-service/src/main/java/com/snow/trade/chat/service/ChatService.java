package com.snow.trade.chat.service;

import com.snow.trade.common.BizException;
import com.snow.trade.chat.entity.ChatMessage;
import com.snow.trade.chat.entity.ChatSession;
import com.snow.trade.chat.repo.ChatMessageRepository;
import com.snow.trade.chat.repo.ChatSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private final ChatSessionRepository sessions;
    private final ChatMessageRepository messages;

    public ChatService(ChatSessionRepository sessions, ChatMessageRepository messages) {
        this.sessions = sessions;
        this.messages = messages;
    }

    /** 与卖家（或买家）开启会话；同一商品同一对方复用同一会话。 */
    @Transactional
    public Map<String, Object> open(Long me, Long other, Long productId, Long orderId) {
        if (me.equals(other)) {
            throw new BizException(400, "不能和自己聊天");
        }
        ChatSession s = sessions.findByBuyerIdAndSellerIdAndProductId(me, other, productId)
                .orElseGet(() -> {
                    ChatSession ns = new ChatSession();
                    ns.setBuyerId(me);
                    ns.setSellerId(other);
                    ns.setProductId(productId);
                    ns.setOrderId(orderId);
                    ns.setCreatedAt(LocalDateTime.now());
                    return sessions.save(ns);
                });
        if (orderId != null && s.getOrderId() == null) {
            s.setOrderId(orderId);
            sessions.save(s);
        }
        return view(s);
    }

    public List<Map<String, Object>> list(Long me) {
        return sessions.findByBuyerIdOrSellerIdOrderByLastMessageAtDesc(me, me).stream().map(s -> {
            Map<String, Object> m = view(s);
            m.put("peerId", me.equals(s.getBuyerId()) ? s.getSellerId() : s.getBuyerId());
            return m;
        }).toList();
    }

    public List<Map<String, Object>> messages(Long me, Long sessionId) {
        ChatSession s = requireMember(me, sessionId);
        return messages.findBySessionIdOrderByIdAsc(s.getId()).stream().map(m -> {
            Map<String, Object> v = new LinkedHashMap<>();
            v.put("id", m.getId());
            v.put("senderId", m.getSenderId());
            v.put("content", m.getContent());
            v.put("sentAt", m.getSentAt());
            v.put("mine", m.getSenderId().equals(me));
            return v;
        }).toList();
    }

    @Transactional
    public Map<String, Object> send(Long me, Long sessionId, String content) {
        ChatSession s = requireMember(me, sessionId);
        ChatMessage m = new ChatMessage();
        m.setSessionId(s.getId());
        m.setSenderId(me);
        m.setContent(content);
        m.setSentAt(LocalDateTime.now());
        messages.save(m);
        s.setLastMessageAt(m.getSentAt());
        s.setLastContent(content.length() > 200 ? content.substring(0, 200) : content);
        sessions.save(s);
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("id", m.getId());
        v.put("sessionId", s.getId());
        v.put("senderId", m.getSenderId());
        v.put("content", m.getContent());
        v.put("sentAt", m.getSentAt());
        return v;
    }

    private ChatSession requireMember(Long me, Long sessionId) {
        ChatSession s = sessions.findById(sessionId).orElseThrow(() -> new BizException(404, "会话不存在"));
        if (!me.equals(s.getBuyerId()) && !me.equals(s.getSellerId())) {
            throw new BizException(403, "无权访问该会话");
        }
        return s;
    }

    private Map<String, Object> view(ChatSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("buyerId", s.getBuyerId());
        m.put("sellerId", s.getSellerId());
        m.put("productId", s.getProductId());
        m.put("orderId", s.getOrderId());
        m.put("lastContent", s.getLastContent());
        m.put("lastMessageAt", s.getLastMessageAt());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }
}
