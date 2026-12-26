package com.krikbuzz.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "predictions",
       uniqueConstraints = @UniqueConstraint(
           name = "uk_prediction_user_over",
           columnNames = {"match_id", "user_id", "innings", "over_number"}
       ))
public class Prediction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    private String userName;
    private int innings;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(nullable = false)
    private String bucket; // "0-5", "6-10", "11+"
    private boolean scored = false;
    private int points = 0; // 10 exact, 3 adjacent, 0 otherwise

    public Prediction() {}
    public Prediction(String matchId, Long userId, String userName, int innings, int overNumber, String bucket) {
        this.matchId = matchId;
        this.userId = userId;
        this.userName = userName;
        this.innings = innings;
        this.overNumber = overNumber;
        this.bucket = bucket;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public int getInnings() { return innings; }
    public int getOverNumber() { return overNumber; }
    public String getBucket() { return bucket; }
    public boolean isScored() { return scored; }
    public void setScored(boolean scored) { this.scored = scored; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
}