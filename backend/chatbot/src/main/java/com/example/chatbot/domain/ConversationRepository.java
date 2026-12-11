package com.example.chatbot.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {

    List<Conversation> findAllByAccountIdOrderByCreatedAtDesc(String accountId);

    Optional<Conversation> findByAccountId(String accountId);

    Optional<Conversation> findByIdAndAccountId(Integer id, String accountId);
}
