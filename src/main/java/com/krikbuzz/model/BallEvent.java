package com.krikbuzz.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "ball_event", uniqueConstraints = {
    @UniqueConstraint(name = "uk_ball_match_seq", columnNames = {"match_id", "seq"})
})
public class BallEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(name = "seq", nullable = false)
    private int seq; // monotonically increasing integer per match

    private int innings;
    private int overNumber;      // 1-indexed over (e.g., 1, 2, 3...)
    private int ballInOver;      // 1..6 for legal balls
    private int runsScored;      // total runs on this delivery
    private boolean isWicket;
    private boolean isLegal;     // false for wides / no-balls
    private String batter;
    private String bowler;
    private String commentary;   // filled async by AI
    private Instant createdAt = Instant.now();

    public BallEvent() {}

    // Getters & Setters
    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }
    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }
    public int getBallInOver() { return ballInOver; }
    public void setBallInOver(int ballInOver) { this.ballInOver = ballInOver; }
    public int getRunsScored() { return runsScored; }
    public void setRunsScored(int runsScored) { this.runsScored = runsScored; }
    public boolean isWicket() { return isWicket; }
    public void setWicket(boolean wicket) { isWicket = wicket; }
    public boolean isLegal() { return isLegal; }
    public void setLegal(boolean legal) { isLegal = legal; }
    public String getBatter() { return batter; }
    public void setBatter(String batter) { this.batter = batter; }
    public String getBowler() { return bowler; }
    public void setBowler(String bowler) { this.bowler = bowler; }
    public String getCommentary() { return commentary; }
    public void setCommentary(String commentary) { this.commentary = commentary; }
    public Instant getCreatedAt() { return createdAt; }
}