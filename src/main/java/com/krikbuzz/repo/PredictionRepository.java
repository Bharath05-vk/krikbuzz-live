// PredictionRepository.java
package com.krikbuzz.repo;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.model.Prediction;
public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByMatchIdAndUserIdAndInningsAndOverNumber(String matchId, Long userId, int innings, int overNumber);
    List<Prediction> findByMatchIdAndInningsAndOverNumberAndScoredFalse(String matchId, int innings, int overNumber);
    List<Prediction> findByMatchId(String matchId);
}