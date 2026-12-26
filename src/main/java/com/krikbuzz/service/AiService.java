package com.krikbuzz.service;


import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.repo.BallEventRepository;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.ws.MatchWebSocketHandler;

@Service
public class AiService {

    private static final Set<String> BLOCKED_WORDS = Set.of(
            "idiot", "stupid", "abuse", "hate", "trash", "loser", "dumb"
    );

    private final BallEventRepository ballRepo;
    private final MatchRepository matchRepo;
    private final MatchWebSocketHandler wsHandler;
    private final RestClient restClient;

    @Value("${app.ai.gemini-api-key:}")
    private String apiKey;

    @Value("${app.ai.gemini-model:gemini-3.5-flash-lite}")
private String model;

    public AiService(BallEventRepository ballRepo,
                     MatchRepository matchRepo,
                     MatchWebSocketHandler wsHandler) {
        this.ballRepo = ballRepo;
        this.matchRepo = matchRepo;
        this.wsHandler = wsHandler;
        this.restClient = RestClient.create();
    }

    @Async
    public void generateCommentaryAsync(BallEvent ball) {
        if (ball == null || ball.getId() == null) {
            return;
        }
        String eventDesc = ball.isWicket()
                ? "Wicket! " + ball.getBatter() + " is dismissed by " + ball.getBowler() + "."
                : ball.getBatter() + " scored " + ball.getRunsScored() + " run(s) off " + ball.getBowler()
                + (ball.isLegal() ? "." : " (extra delivery).");

        String prompt = "Write one short, exciting cricket commentary line (under 18 words) for this ball:\n"
                + eventDesc;

        String commentary = callGemini(prompt);
        if (commentary == null || commentary.isBlank()) {
            return;
        }

        String clean = commentary.trim();
        ballRepo.findById(ball.getId()).ifPresent(saved -> {
            saved.setCommentary(clean);
            ballRepo.save(saved);
            wsHandler.broadcastCommentary(saved.getMatchId(), saved.getSeq(), clean);
        });
    }

    public boolean isAbusive(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase();
        for (String word : BLOCKED_WORDS) {
            if (lower.contains(word)) {
                return true;
            }
        }
        String prompt = "Is the following cricket fan chat message abusive, hateful, or harassing? "
                + "Reply with ONLY YES or NO.\n\nMessage: " + text;
        String reply = callGemini(prompt);
        return reply != null && reply.trim().toUpperCase().startsWith("YES");
    }

    public String answerQuestion(String matchId, String question) {
        MatchEntity match = matchRepo.findById(matchId).orElse(null);
        if (match == null) {
            return "Match not found.";
        }

        List<BallEvent> balls = ballRepo.findByMatchIdOrderBySeqAsc(matchId);
        if (balls.isEmpty()) {
            return "No balls have been bowled yet, so I cannot answer that from match data.";
        }

        Map<String, Integer> batterRuns = new HashMap<>();
        Map<String, Integer> batterBalls = new HashMap<>();
        Map<String, Integer> bowlerWickets = new HashMap<>();
        Map<String, Integer> bowlerRuns = new HashMap<>();

        for (BallEvent b : balls) {
            if (b.getBatter() != null && !b.getBatter().isBlank()) {
                batterRuns.merge(b.getBatter(), b.getRunsScored(), Integer::sum);
                if (b.isLegal()) {
                    batterBalls.merge(b.getBatter(), 1, Integer::sum);
                }
            }
            if (b.getBowler() != null && !b.getBowler().isBlank()) {
                bowlerRuns.merge(b.getBowler(), b.getRunsScored(), Integer::sum);
                if (b.isWicket()) {
                    bowlerWickets.merge(b.getBowler(), 1, Integer::sum);
                }
            }
        }

        String context = "Match: " + match.getTitle()
                + "\nScore: " + match.getTotalRuns() + "/" + match.getTotalWickets()
                + "\nOvers: " + match.getOversFormatted()
                + "\nRun Rate: " + match.getRunRate()
                + "\nBatter Runs: " + batterRuns
                + "\nBatter Balls: " + batterBalls
                + "\nBowler Wickets: " + bowlerWickets
                + "\nBowler Runs Conceded: " + bowlerRuns
                + "\nTotal Recorded Deliveries: " + balls.size();

       String prompt = "You are a helpful cricket match assistant for Krikbuzz Live. "
        + "Use the live match data below whenever it is relevant to the user's question. "
        + "If the question is about a general cricket rule, strategy, player background, or anything not in the match record, "
        + "still answer it helpfully using your general cricket knowledge—just clearly note when a detail is not in the current match record.\n\n"
        + context + "\n\nQuestion: " + question;

        String reply = callGemini(prompt);
        if (reply != null && !reply.isBlank()) {
            return reply.trim();
        }
        return "AI service could not respond. Check your GEMINI_API_KEY and server console logs.";
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("[AI] GEMINI_API_KEY is missing or blank!");
            return null;
        }
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;

            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    )
            );

            Map<String, Object> response = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            if (response == null) return null;
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
            if (candidates == null || candidates.isEmpty()) return null;
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            if (parts == null || parts.isEmpty()) return null;
            return (String) parts.get(0).get("text");
        } catch (Exception e) {
            System.err.println("[AI] Gemini API call failed: " + e.getMessage());
            return null;
        }
    }
}
