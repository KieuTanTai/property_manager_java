package com.example.chatbot.service;

import com.example.chatbot.consultation.PremiseRagService.HistoryMessage;
import com.example.chatbot.domain.ChatMessage;
import com.example.chatbot.domain.ChatMessageRepository;
import com.example.chatbot.domain.Conversation;
import com.example.chatbot.domain.ConversationRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("chatbot")
public class ConversationService {

    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;

    public ConversationService(ConversationRepository conversations, ChatMessageRepository messages) {
        this.conversations = conversations;
        this.messages = messages;
    }

    @Transactional(readOnly = true)
    public List<Conversation> list(String accountId) {
        return conversations.findAllByAccountIdOrderByCreatedAtDesc(accountId);
    }

    @Transactional
    public Conversation createIfMissing(String accountId, String title) {
        return conversations.findByAccountId(accountId).orElseGet(() -> {
            Conversation conversation = conversations.saveAndFlush(new Conversation(accountId, title, title));
            messages.saveAndFlush(new ChatMessage(
                    conversation, false, "Tôi là trợ lý tư vấn mặt bằng. Bạn muốn tìm hiểu điều gì?"));
            return conversation;
        });
    }

    @Transactional(readOnly = true)
    public Optional<Conversation> find(Integer conversationId, String accountId) {
        return conversations.findByIdAndAccountId(conversationId, accountId);
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> listMessages(Conversation conversation) {
        return messages.findAllByConversationOrderByCreatedAtAscIdAsc(conversation);
    }

    @Transactional(readOnly = true)
    public long countMessages(Conversation conversation) {
        return messages.countByConversation(conversation);
    }

    @Transactional(readOnly = true)
    public List<HistoryMessage> recentUserHistory(Conversation conversation) {
        List<ChatMessage> all = messages.findAllByConversationOrderByCreatedAtAscIdAsc(conversation);
        return all.stream()
                .filter(ChatMessage::isUserMessage)
                .skip(Math.max(0, all.stream().filter(ChatMessage::isUserMessage).count() - 3))
                .map(message -> new HistoryMessage("user", message.getContent()))
                .toList();
    }

    @Transactional
    public ChatMessage saveMessage(Conversation conversation, boolean isUser, String content) {
        return messages.saveAndFlush(new ChatMessage(conversation, isUser, content));
    }
}
