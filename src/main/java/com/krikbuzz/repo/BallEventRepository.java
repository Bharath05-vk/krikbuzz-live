// BallEventRepository.java
package com.krikbuzz.repo;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.model.BallEvent;
public interface BallEventRepository extends JpaRepository<BallEvent, Long> {
    List<BallEvent> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, int seq);
    List<BallEvent> findByMatchIdOrderBySeqAsc(String matchId);
    List<BallEvent> findByMatchIdAndInningsAndOverNumberOrderBySeqAsc(String matchId, int innings, int overNumber);
}