package com.krikbuzz.service;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.model.Prediction;
import com.krikbuzz.model.User;
import com.krikbuzz.repo.BallEventRepository;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.repo.PredictionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PredictionService {

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictionRepo;
    private final MatchRepository matchRepo;
    private final BallEventRepository ballRepo;

    public PredictionService(PredictionRepository predictionRepo,
                             MatchRepository matchRepo,
                             BallEventRepository ballRepo) {
        this.predictionRepo = predictionRepo;
        this.matchRepo = matchRepo;
        this.ballRepo = ballRepo;
    }

    @Transactional
    public Prediction placePrediction(String matchId, User user, int innings, int over, String bucket) {
        if (!BUCKETS.contains(bucket)) {
            throw new IllegalArgumentException("Bucket must be one of: 0-5, 6-10, 11+");
        }

        MatchEntity match = matchRepo.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        int currentOver = (match.getLegalBalls() / 6) + 1;
        if (innings < match.getCurrentInnings() || (innings == match.getCurrentInnings() && over <= currentOver)) {
            throw new IllegalStateException("Predictions are locked for this over");
        }

        if (predictionRepo.existsByMatchIdAndUserIdAndInningsAndOverNumber(matchId, user.getId(), innings, over)) {
            throw new IllegalStateException("You already predicted this over");
        }

        Prediction prediction = new Prediction(matchId, user.getId(), user.getName(), innings, over, bucket);
        return predictionRepo.save(prediction);
    }

    @Transactional
    public void scoreCompletedOver(String matchId, int innings, int completedOver) {
        List<BallEvent> balls = ballRepo.findByMatchIdAndInningsAndOverNumberOrderBySeqAsc(
                matchId, innings, completedOver);
        int actualRuns = balls.stream().mapToInt(BallEvent::getRunsScored).sum();
        String actualBucket = toBucket(actualRuns);
        int actualIdx = BUCKETS.indexOf(actualBucket);

        List<Prediction> pending = predictionRepo
                .findByMatchIdAndInningsAndOverNumberAndScoredFalse(matchId, innings, completedOver);

        for (Prediction p : pending) {
            int predIdx = BUCKETS.indexOf(p.getBucket());
            int diff = Math.abs(predIdx - actualIdx);
            int points = (diff == 0) ? 10 : (diff == 1 ? 3 : 0);
            p.setPoints(points);
            p.setScored(true);
            predictionRepo.save(p);
        }
    }

    public List<Map<String, Object>> getLeaderboard(String matchId) {
        List<Prediction> all = predictionRepo.findByMatchId(matchId);
        Map<Long, Integer> scores = new HashMap<>();
        Map<Long, String> names = new HashMap<>();

        for (Prediction p : all) {
            scores.merge(p.getUserId(), p.getPoints(), Integer::sum);
            names.put(p.getUserId(), p.getUserName());
        }

        List<Map<String, Object>> board = new ArrayList<>();
        for (var entry : scores.entrySet()) {
            board.add(Map.of(
                    "userId", entry.getKey(),
                    "name", names.get(entry.getKey()),
                    "points", entry.getValue()
            ));
        }

        board.sort((a, b) -> Integer.compare(
                (Integer) b.get("points"),
                (Integer) a.get("points")));
        return board;
    }

    private String toBucket(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }
}