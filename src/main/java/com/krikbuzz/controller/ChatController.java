package com.krikbuzz.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.model.ChatMessage;
import com.krikbuzz.model.User;
import com.krikbuzz.repo.ChatMessageRepository;
import com.krikbuzz.repo.UserRepository;
import com.krikbuzz.service.AiService;
import com.krikbuzz.service.RateLimiterService;
import com.krikbuzz.ws.MatchWebSocketHandler;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatMessageRepository chatRepo;
    private final UserRepository userRepo;
    private final RateLimiterService rateLimiter;
    private final AiService aiService;
    private final MatchWebSocketHandler wsHandler;

    public ChatController(ChatMessageRepository chatRepo,
                          UserRepository userRepo,
                          RateLimiterService rateLimiter,
                          AiService aiService,
                          MatchWebSocketHandler wsHandler) {
        this.chatRepo = chatRepo;
        this.userRepo = userRepo;
        this.rateLimiter = rateLimiter;
        this.aiService = aiService;
        this.wsHandler = wsHandler;
    }

    public record ChatRequest(String text) {}

    @PostMapping
    public ResponseEntity<?> postMessage(@PathVariable String id,
                                         @RequestBody ChatRequest req,
                                         Authentication auth) {
        if (req.text() == null || req.text().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message cannot be empty"));
        }

        User user = userRepo.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!rateLimiter.allow(user.getId())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Rate limit exceeded (max 5 messages per 10 seconds)"));
        }

        if (aiService.isAbusive(req.text())) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of("error", "Message blocked by AI moderation"));
        }

        ChatMessage saved = chatRepo.save(new ChatMessage(id, user.getId(), user.getName(), req.text().trim()));
        wsHandler.broadcast(id, Map.of(
                "type", "chat",
                "matchId", id,
                "userName", saved.getUserName(),
                "text", saved.getText(),
                "createdAt", saved.getCreatedAt().toString()
        ));

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}