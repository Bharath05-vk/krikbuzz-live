package com.krikbuzz.controller;

import com.krikbuzz.model.Prediction;
import com.krikbuzz.model.User;
import com.krikbuzz.repo.UserRepository;
import com.krikbuzz.service.PredictionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;
    private final UserRepository userRepo;

    public PredictionController(PredictionService predictionService, UserRepository userRepo) {
        this.predictionService = predictionService;
        this.userRepo = userRepo;
    }

    public record PredictionRequest(int innings, int over, String bucket) {}

    @PostMapping("/predictions")
    public ResponseEntity<?> predict(@PathVariable String id,
                                     @RequestBody PredictionRequest req,
                                     Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            Prediction saved = predictionService.placePrediction(
                    id, user, req.innings(), req.over(), req.bucket());
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> leaderboard(@PathVariable String id) {
        return predictionService.getLeaderboard(id);
    }
}