package com.example.chatbot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "conversations")
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "conversations_id")
    private Integer id;

    @Column(name = "conversations_account_id", nullable = false, unique = true, length = 36)
    private String accountId;

    @Column(name = "conversations_name", nullable = false, length = 255)
    private String name;

    @Column(name = "conversations_title", nullable = false, length = 255)
    private String title;

    @CreationTimestamp
    @Column(name = "conversations_created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Conversation() {
    }

    public Conversation(String accountId, String name, String title) {
        this.accountId = accountId;
        this.name = name;
        this.title = title;
    }

    public Integer getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }
}
