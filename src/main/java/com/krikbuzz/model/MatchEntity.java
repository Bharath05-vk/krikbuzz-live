package com.krikbuzz.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "matches")
public class MatchEntity {
    @Id
    private String id; // e.g., "demo"
    private String title;
    private String teamA;
    private String teamB;
    private String status; // "LIVE", "COMPLETED"
    private int currentInnings = 1;
    private int totalRuns = 0;
    private int totalWickets = 0;
    private int legalBalls = 0; // used to compute overs (legalBalls/6).(legalBalls%6) and run rate
    private int lastSeq = 0;

    public MatchEntity() {}
    public MatchEntity(String id, String title, String teamA, String teamB, String status) {
        this.id = id;
        this.title = title;
        this.teamA = teamA;
        this.teamB = teamB;
        this.status = status;
    }

    public String getOversFormatted() {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public double getRunRate() {
        if (legalBalls == 0) return 0.0;
        double overs = legalBalls / 6.0;
        return Math.round((totalRuns / overs) * 100.0) / 100.0;
    }

    // Getters & Setters
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getTeamA() { return teamA; }
    public String getTeamB() { return teamB; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getCurrentInnings() { return currentInnings; }
    public void setCurrentInnings(int currentInnings) { this.currentInnings = currentInnings; }
    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }
    public int getTotalWickets() { return totalWickets; }
    public void setTotalWickets(int totalWickets) { this.totalWickets = totalWickets; }
    public int getLegalBalls() { return legalBalls; }
    public void setLegalBalls(int legalBalls) { this.legalBalls = legalBalls; }
    public int getLastSeq() { return lastSeq; }
    public void setLastSeq(int lastSeq) { this.lastSeq = lastSeq; }
}