package com.krikbuzz.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.service.AiService;

@RestController
@RequestMapping("/api/matches/{id}/ask")
public class AskController {

    private final AiService aiService;

    public AskController(AiService aiService) {
        this.aiService = aiService;
    }

    public record AskRequest(String question) {}

    @PostMapping
    public Map<String, String> ask(@PathVariable String id, @RequestBody AskRequest req) {
        String answer = aiService.answerQuestion(id, req.question() == null ? "" : req.question());
        return Map.of("answer", answer);
    }
}