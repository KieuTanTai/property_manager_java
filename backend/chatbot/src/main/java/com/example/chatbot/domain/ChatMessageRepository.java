package com.example.chatbot.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Integer> {

    List<ChatMessage> findAllByConversationOrderByCreatedAtAscIdAsc(Conversation conversation);

    long countByConversation(Conversation conversation);
}
