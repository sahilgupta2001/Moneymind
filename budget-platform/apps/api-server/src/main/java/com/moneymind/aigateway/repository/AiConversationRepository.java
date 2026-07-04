package com.moneymind.aigateway.repository;

import com.moneymind.aigateway.entity.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {

    List<AiConversation> findByUserIdOrderByUpdatedAtDescIdDesc(Long userId);

    Optional<AiConversation> findByIdAndUserId(Long id, Long userId);
}
