package com.campustrack.model;

import java.io.Serializable;

/**
 * ============================================================================
 * Represents a matched pair of LostItem and FoundItem with similarity score.
 * ============================================================================
 */
public class MatchResult implements Serializable, Comparable<MatchResult> {
    private static final long serialVersionUID = 1L;

    private int matchId;
    private Item lostItem;
    private Item foundItem;
    private double matchScore;
    private String status; // 'PENDING', 'NOTIFIED', 'CONFIRMED', 'DISMISSED'
    private String timestamp;

    public MatchResult() {
        this.status = "PENDING";
    }

    public MatchResult(Item lostItem, Item foundItem, double matchScore) {
        this.lostItem = lostItem;
        this.foundItem = foundItem;
        this.matchScore = matchScore;
        this.status = "PENDING";
    }

    public int getMatchId() {
        return matchId;
    }

    public void setMatchId(int matchId) {
        this.matchId = matchId;
    }

    public Item getLostItem() {
        return lostItem;
    }

    public void setLostItem(Item lostItem) {
        this.lostItem = lostItem;
    }

    public Item getFoundItem() {
        return foundItem;
    }

    public void setFoundItem(Item foundItem) {
        this.foundItem = foundItem;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(double matchScore) {
        this.matchScore = matchScore;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    // Comparable implementation: Higher scores first (descending order)
    @Override
    public int compareTo(MatchResult other) {
        return Double.compare(other.matchScore, this.matchScore);
    }

    @Override
    public String toString() {
        return String.format("Match (%.1f%%): Lost [%s] <-> Found [%s]",
                matchScore,
                lostItem != null ? lostItem.getName() : "Unknown",
                foundItem != null ? foundItem.getName() : "Unknown");
    }
}
