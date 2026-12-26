package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.repo.BallEventRepository;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.ws.MatchWebSocketHandler;

class MatchServiceTest {

    private MatchRepository matchRepo;
    private BallEventRepository ballRepo;
    private MatchWebSocketHandler wsHandler;
    private PredictionService predictionService;
    private MatchEntity match;
    private MatchService matchService;

    @BeforeEach
    void setUp() {
        matchRepo = mock(MatchRepository.class);
        ballRepo = mock(BallEventRepository.class);
        wsHandler = mock(MatchWebSocketHandler.class);
        predictionService = mock(PredictionService.class);
        match = new MatchEntity("demo", "IND vs AUS", "IND", "AUS", "LIVE");

        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(matchRepo.save(any(MatchEntity.class))).thenAnswer(call -> call.getArgument(0));
        when(ballRepo.saveAndFlush(any(BallEvent.class))).thenAnswer(call -> call.getArgument(0));

        matchService = new MatchService(matchRepo, ballRepo, wsHandler, predictionService);
    }

    @Test
    void recordsIncreasingSequencesAndUpdatesTheMatchScore() {
        BallEvent first = matchService.recordBall("demo", 4, false, true, "Batter A", "Bowler A");
        BallEvent second = matchService.recordBall("demo", 1, true, true, "Batter A", "Bowler A");

        assertEquals(1, first.getSeq());
        assertEquals(2, second.getSeq());
        assertEquals(5, match.getTotalRuns());
        assertEquals(1, match.getTotalWickets());
        assertEquals(2, match.getLegalBalls());
        assertEquals(2, match.getLastSeq());
    }

    @Test
    void illegalDeliveryDoesNotAdvanceTheLegalBallCount() {
        BallEvent ball = matchService.recordBall("demo", 1, false, false, "Batter A", "Bowler A");

        assertEquals(1, ball.getSeq());
        assertEquals(1, ball.getRunsScored());
        assertEquals(0, match.getLegalBalls());
        assertEquals("0.0", match.getOversFormatted());
    }

    @Test
    void completedLegalOverScoresPredictionsOnce() {
        for (int i = 0; i < 6; i++) {
            matchService.recordBall("demo", 0, false, true, "Batter A", "Bowler A");
        }

        assertEquals(6, match.getLegalBalls());
        verify(predictionService).scoreCompletedOver("demo", 1, 1);
        verify(predictionService, never()).scoreCompletedOver("demo", 1, 2);
    }
}
