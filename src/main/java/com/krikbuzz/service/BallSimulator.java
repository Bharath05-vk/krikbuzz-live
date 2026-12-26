package com.krikbuzz.service;

import java.util.List;
import java.util.Random;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.repo.MatchRepository;

@Service
public class BallSimulator {

    private static final String DEMO_MATCH_ID = "demo";
    private static final List<String> BATTERS = List.of("V. Kohli", "R. Sharma", "S. Gill", "S. Yadav", "H. Pandya");
    private static final List<String> BOWLERS = List.of("M. Starc", "P. Cummins", "J. Hazlewood", "A. Zampa");

    private final MatchRepository matchRepo;
    private final MatchService matchService;
    private final AiService aiService;
    private final Random random = new Random();

    public BallSimulator(MatchRepository matchRepo,
                         MatchService matchService,
                         AiService aiService) {
        this.matchRepo = matchRepo;
        this.matchService = matchService;
        this.aiService = aiService;
    }

    @Scheduled(fixedRate = 3000)
    public void tick() {
        simulateOneBall(DEMO_MATCH_ID);
    }

    public BallEvent simulateOneBall(String matchId) {
        MatchEntity match = matchRepo.findById(matchId).orElse(null);
        if (match == null) return null;

        if (match.getLegalBalls() >= 120 || match.getTotalWickets() >= 10) {
            matchService.resetMatchForLoop(matchId);
        }

        int roll = random.nextInt(100);
        int runs = 0;
        boolean isWicket = false;
        boolean isLegal = true;

        if (roll < 8) {
            isWicket = true;
        } else if (roll < 15) {
            runs = 1;
            isLegal = false;
        } else if (roll < 40) {
            runs = 0;
        } else if (roll < 68) {
            runs = 1;
        } else if (roll < 78) {
            runs = 2;
        } else if (roll < 92) {
            runs = 4;
        } else {
            runs = 6;
        }

        String batter = BATTERS.get(match.getTotalWickets() % BATTERS.size());
        String bowler = BOWLERS.get((match.getLegalBalls() / 6) % BOWLERS.size());

        BallEvent saved = matchService.recordBall(matchId, runs, isWicket, isLegal, batter, bowler);
        aiService.generateCommentaryAsync(saved);
        return saved;
    }
}