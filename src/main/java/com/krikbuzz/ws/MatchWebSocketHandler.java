package com.krikbuzz.ws;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.model.BallEvent;
import com.krikbuzz.repo.BallEventRepository;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final BallEventRepository ballRepo;
    private final ObjectMapper objectMapper;
    private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(BallEventRepository ballRepo, ObjectMapper objectMapper) {
        this.ballRepo = ballRepo;
        this.objectMapper = objectMapper;
    }

   @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Map<String, String> params = UriComponentsBuilder.fromUri(session.getUri())
                .build()
                .getQueryParams()
                .toSingleValueMap();

        String matchId = params.getOrDefault("matchId", "demo");
        int since = parseIntOrZero(params.get("since"));

        session.getAttributes().put("matchId", matchId);
        session.getAttributes().put("lastSeq", since);

        Set<WebSocketSession> room = rooms.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet());

        synchronized (session) {
            room.add(session);
            if (params.containsKey("since")) {
                List<BallEvent> missed = ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);
                for (BallEvent ball : missed) {
                    sendBallIfNew(session, ball);
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = (String) session.getAttributes().get("matchId");
        if (matchId != null) {
            Set<WebSocketSession> clients = rooms.get(matchId);
            if (clients != null) {
                clients.remove(session);
            }
        }
    }

    

    public void broadcastBall(BallEvent ball) {
        Set<WebSocketSession> clients = rooms.get(ball.getMatchId());
        if (clients == null || clients.isEmpty()) {
            return;
        }
        for (WebSocketSession session : clients) {
            if (session.isOpen()) {
                synchronized (session) {
                    sendBallIfNew(session, ball);
                }
            } else {
                clients.remove(session);
            }
        }
    }


    public void broadcastCommentary(String matchId, int seq, String commentary) {
        broadcast(matchId, Map.of(
                "type", "commentary",
                "matchId", matchId,
                "seq", seq,
                "commentary", commentary != null ? commentary : ""
        ));
    }
    
    private void sendBallIfNew(WebSocketSession session, BallEvent ball) {
        int lastSeq = (int) session.getAttributes().getOrDefault("lastSeq", 0);
        if (ball.getSeq() <= lastSeq) {
            return;
        }
        sendSafe(session, toBallPayload(ball));
        session.getAttributes().put("lastSeq", ball.getSeq());
    }

    public void broadcast(String matchId, Map<String, Object> payload) {
        Set<WebSocketSession> clients = rooms.get(matchId);
        if (clients == null || clients.isEmpty()) {
            return;
        }
        for (WebSocketSession session : clients) {
            if (session.isOpen()) {
                sendSafe(session, payload);
            } else {
                clients.remove(session);
            }
        }
    }

    private Map<String, Object> toBallPayload(BallEvent b) {
        return Map.ofEntries(
                Map.entry("type", "ball"),
                Map.entry("matchId", b.getMatchId()),
                Map.entry("seq", b.getSeq()),
                Map.entry("innings", b.getInnings()),
                Map.entry("over", b.getOverNumber()),
                Map.entry("ballInOver", b.getBallInOver()),
                Map.entry("runs", b.getRunsScored()),
                Map.entry("wicket", b.isWicket()),
                Map.entry("legal", b.isLegal()),
                Map.entry("batter", b.getBatter() != null ? b.getBatter() : ""),
                Map.entry("bowler", b.getBowler() != null ? b.getBowler() : ""),
                Map.entry("commentary", b.getCommentary() != null ? b.getCommentary() : "")
        );
    }

    private void sendSafe(WebSocketSession session, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (IOException e) {
            try {
                session.close();
            } catch (IOException ignored) {}
        }
    }

    private int parseIntOrZero(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
