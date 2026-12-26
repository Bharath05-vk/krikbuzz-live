// ChatMessageRepository.java
package com.krikbuzz.repo;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.model.ChatMessage;
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findTop50ByMatchIdOrderByCreatedAtDesc(String matchId);
}