package com.krikbuzz.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.repo.BallEventRepository;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.ws.MatchWebSocketHandler;

@Service
public class MatchService {

    private final MatchRepository matchRepo;
    private final BallEventRepository ballRepo;
    private final MatchWebSocketHandler wsHandler;
    private final PredictionService predictionService;

    public MatchService(MatchRepository matchRepo,
                        BallEventRepository ballRepo,
                        MatchWebSocketHandler wsHandler,
                        PredictionService predictionService) {
        this.matchRepo = matchRepo;
        this.ballRepo = ballRepo;
        this.wsHandler = wsHandler;
        this.predictionService = predictionService;
    }

    @Transactional
    public BallEvent recordBall(String matchId, int runs, boolean isWicket, boolean isLegal,
                                String batter, String bowler) {
        MatchEntity match = matchRepo.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found: " + matchId));

        int nextSeq = match.getLastSeq() + 1;
        int currentOver = (match.getLegalBalls() / 6) + 1;
        int ballInOver = (match.getLegalBalls() % 6) + (isLegal ? 1 : 0);

        match.setLastSeq(nextSeq);
        match.setTotalRuns(match.getTotalRuns() + runs);
        if (isWicket) {
            match.setTotalWickets(match.getTotalWickets() + 1);
        }
        if (isLegal) {
            match.setLegalBalls(match.getLegalBalls() + 1);
        }

        BallEvent ball = new BallEvent();
        ball.setMatchId(matchId);
        ball.setSeq(nextSeq);
        ball.setInnings(match.getCurrentInnings());
        ball.setOverNumber(currentOver);
        ball.setBallInOver(ballInOver);
        ball.setRunsScored(runs);
        ball.setWicket(isWicket);
        ball.setLegal(isLegal);
        ball.setBatter(batter);
        ball.setBowler(bowler);

        matchRepo.save(match);
        BallEvent saved = ballRepo.saveAndFlush(ball);

        wsHandler.broadcastBall(saved);

        if (isLegal && match.getLegalBalls() % 6 == 0) {
            predictionService.scoreCompletedOver(matchId, match.getCurrentInnings(), currentOver);
        }

        return saved;
    }

    @Transactional
    public void resetMatchForLoop(String matchId) {
        MatchEntity match = matchRepo.findByIdForUpdate(matchId)
        .orElseThrow(() -> new IllegalArgumentException("Match not found: " + matchId));
        if (match == null) return;
        match.setCurrentInnings(1);
        match.setTotalRuns(0);
        match.setTotalWickets(0);
        match.setLegalBalls(0);
        match.setStatus("LIVE");
        matchRepo.save(match);
    }
}