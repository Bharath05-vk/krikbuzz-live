package com.krikbuzz.ws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.model.BallEvent;
import com.krikbuzz.repo.BallEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class MatchWebSocketHandlerTest {

    @Test
    void replaysAfterTheRequestedSequenceAndBroadcastsNewBalls() throws Exception {
        BallEventRepository ballRepo = mock(BallEventRepository.class);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 1))
                .thenReturn(List.of(ball(2), ball(3)));
        MatchWebSocketHandler handler = new MatchWebSocketHandler(ballRepo, new ObjectMapper());
        WebSocketSession session = session("ws://localhost/ws?matchId=demo&since=1");
        List<Integer> delivered = new ArrayList<>();
        captureSequences(session, delivered, new CountDownLatch(0));

        handler.afterConnectionEstablished(session);
        handler.broadcastBall(ball(4));

        assertEquals(List.of(2, 3, 4), delivered);
    }

    @Test
    void broadcastsToFiftyConnectedSessions() throws Exception {
        BallEventRepository ballRepo = mock(BallEventRepository.class);
        MatchWebSocketHandler handler = new MatchWebSocketHandler(ballRepo, new ObjectMapper());
        int clients = 50;
        CountDownLatch delivered = new CountDownLatch(clients);

        for (int i = 0; i < clients; i++) {
            WebSocketSession session = session("ws://localhost/ws?matchId=demo");
            captureSequences(session, new ArrayList<>(), delivered);
            handler.afterConnectionEstablished(session);
        }

        handler.broadcastBall(ball(1));

        assertTrue(delivered.await(1, TimeUnit.SECONDS));
    }

    private void captureSequences(WebSocketSession session,
                                  List<Integer> sequences,
                                  CountDownLatch delivered) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        doAnswer(call -> {
            TextMessage message = call.getArgument(0);
            JsonNode payload = mapper.readTree(message.getPayload());
            sequences.add(payload.get("seq").asInt());
            delivered.countDown();
            return null;
        }).when(session).sendMessage(any(TextMessage.class));
    }

    private WebSocketSession session(String uri) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getUri()).thenReturn(URI.create(uri));
        when(session.getAttributes()).thenReturn(new HashMap<>());
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    private BallEvent ball(int seq) {
        BallEvent ball = new BallEvent();
        ball.setMatchId("demo");
        ball.setSeq(seq);
        ball.setInnings(1);
        ball.setOverNumber(1);
        ball.setBallInOver(seq);
        ball.setRunsScored(1);
        ball.setLegal(true);
        return ball;
    }
}
