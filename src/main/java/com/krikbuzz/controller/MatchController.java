package com.krikbuzz.controller;

import com.krikbuzz.model.BallEvent;
import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.repo.BallEventRepository;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.service.BallSimulator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MatchController {

    private final MatchRepository matchRepo;
    private final BallEventRepository ballRepo;
    private final BallSimulator ballSimulator;

    public MatchController(MatchRepository matchRepo,
                           BallEventRepository ballRepo,
                           BallSimulator ballSimulator) {
        this.matchRepo = matchRepo;
        this.ballRepo = ballRepo;
        this.ballSimulator = ballSimulator;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/matches")
    public List<Map<String, Object>> listMatches() {
        return matchRepo.findAll().stream().map(this::toMatchDto).toList();
    }

    @GetMapping("/matches/{id}/balls")
    public ResponseEntity<?> getBalls(@PathVariable String id,
                                      @RequestParam(defaultValue = "0") int since) {
        List<BallEvent> balls = ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id, since);
        return ResponseEntity.ok(Map.of("balls", balls));
    }

    @PostMapping("/matches/{id}/simulate")
    public ResponseEntity<?> simulate(@PathVariable String id) {
        BallEvent ball = ballSimulator.simulateOneBall(id);
        if (ball == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ball);
    }

    private Map<String, Object> toMatchDto(MatchEntity m) {
        return Map.ofEntries(
                Map.entry("id", m.getId()),
                Map.entry("title", m.getTitle()),
                Map.entry("teamA", m.getTeamA()),
                Map.entry("teamB", m.getTeamB()),
                Map.entry("status", m.getStatus()),
                Map.entry("innings", m.getCurrentInnings()),
                Map.entry("runs", m.getTotalRuns()),
                Map.entry("wickets", m.getTotalWickets()),
                Map.entry("overs", m.getOversFormatted()),
                Map.entry("runRate", m.getRunRate()),
                Map.entry("lastSeq", m.getLastSeq())
        );
    }
}