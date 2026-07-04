package com.moneymind.aigateway.service;

import com.moneymind.aigateway.entity.AiConversation;
import com.moneymind.aigateway.entity.AiMessage;
import com.moneymind.aigateway.repository.AiConversationRepository;
import com.moneymind.aigateway.repository.AiMessageRepository;
import com.moneymind.apiserver.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Owns the lifecycle of conversations and their messages (Phase 18 AI Gateway): create,
 * append, load history, list, and delete — all scoped to the owning user. The gateway uses
 * this for memory; persistence concerns live here rather than in the orchestrator.
 */
@Service
@RequiredArgsConstructor
public class ConversationManager {

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;

    @Transactional
    public AiConversation create(Long userId, String title) {
        return conversationRepository.save(AiConversation.builder()
                .userId(userId)
                .title(title == null || title.isBlank() ? "New conversation" : title)
                .build());
    }

    @Transactional(readOnly = true)
    public AiConversation require(Long userId, Long conversationId) {
        return conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new BusinessException("Conversation not found.", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<AiConversation> list(Long userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDescIdDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<AiMessage> history(Long conversationId) {
        return messageRepository.findByConversationIdOrderByIdAsc(conversationId);
    }

    @Transactional
    public AiMessage append(Long conversationId, AiMessage.Role role, String content, String model) {
        AiMessage saved = messageRepository.save(AiMessage.builder()
                .conversationId(conversationId)
                .role(role)
                .content(content)
                .model(model)
                .build());
        // Bump conversation recency so lists sort newest-active first.
        conversationRepository.findById(conversationId).ifPresent(c -> {
            c.setUpdatedAt(LocalDateTime.now());
            conversationRepository.save(c);
        });
        return saved;
    }

    @Transactional
    public void delete(Long userId, Long conversationId) {
        AiConversation conversation = require(userId, conversationId);
        messageRepository.deleteByConversationId(conversation.getId());
        conversationRepository.delete(conversation);
    }
}
