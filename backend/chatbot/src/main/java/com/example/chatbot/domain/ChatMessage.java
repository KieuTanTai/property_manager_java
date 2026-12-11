package com.example.chatbot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "messages_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_conversation_id", nullable = false)
    private Conversation conversation;

    @Column(name = "messages_is_user_send", nullable = false)
    private boolean userMessage;

    @Column(name = "messages_content", nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @CreationTimestamp
    @Column(name = "messages_created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected ChatMessage() {
    }

    public ChatMessage(Conversation conversation, boolean userMessage, String content) {
        this.conversation = conversation;
        this.userMessage = userMessage;
        this.content = content;
    }

    public Integer getId() {
        return id;
    }

    public boolean isUserMessage() {
        return userMessage;
    }

    public String getRole() {
        return userMessage ? "user" : "assistant";
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
