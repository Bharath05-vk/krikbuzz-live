package com.krikbuzz.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private Long userId;
    private String userName;

    @Column(length = 500)
    private String text;
    private Instant createdAt = Instant.now();

    public ChatMessage() {}
    public ChatMessage(String matchId, Long userId, String userName, String text) {
        this.matchId = matchId;
        this.userId = userId;
        this.userName = userName;
        this.text = text;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}