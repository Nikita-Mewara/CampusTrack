package com.campustrack.model;

import com.campustrack.service.Matchable;
import java.io.Serializable;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - BASE CLASS & ABSTRACTION
 * Abstract base class Item modeling lost and found possessions.
 * Implements Serializable (Concept C) and Matchable (Concept A Abstraction).
 * ============================================================================
 */
public abstract class Item implements Serializable, Matchable {
    private static final long serialVersionUID = 1L;

    // Encapsulation: Private member variables
    private int itemId;
    private int userId;
    private String name;
    private String category;
    private String description;
    private String location;
    private String dateTime;
    private String itemType; // 'LOST' or 'FOUND'
    private ItemStatus status;
    private String imagePath;

    // Default Constructor
    public Item() {
        this.status = ItemStatus.OPEN;
    }

    // Overloaded Parameterized Constructor (Polymorphism - Overloading)
    public Item(int itemId, int userId, String name, String category, String description,
                String location, String dateTime, String itemType, ItemStatus status) {
        this.itemId = itemId;
        this.userId = userId;
        setName(name);
        setCategory(category);
        setDescription(description);
        setLocation(location);
        this.dateTime = dateTime;
        this.itemType = itemType;
        this.status = (status != null) ? status : ItemStatus.OPEN;
    }

    // Overloaded Constructor with image path
    public Item(int itemId, int userId, String name, String category, String description,
                String location, String dateTime, String itemType, ItemStatus status, String imagePath) {
        this(itemId, userId, name, category, description, location, dateTime, itemType, status);
        this.imagePath = imagePath;
    }

    // Abstraction & Polymorphism: Subclasses must provide their specific display details
    public abstract String displayDetails();

    // Concrete method implemented across all items
    public void updateStatus(ItemStatus newStatus) {
        if (newStatus != null) {
            this.status = newStatus;
        }
    }

    // Default implementation of Matchable interface contract (Abstraction)
    @Override
    public double calculateSimilarity(Item other) {
        if (other == null || this.description == null || other.getDescription() == null) {
            return 0.0;
        }
        return computeLevenshteinSimilarity(this.description.toLowerCase(), other.getDescription().toLowerCase());
    }

    @Override
    public double calculateLocationScore(String loc1, String loc2) {
        if (loc1 == null || loc2 == null) return 0.0;
        String s1 = loc1.toLowerCase().trim();
        String s2 = loc2.toLowerCase().trim();
        if (s1.equals(s2)) return 1.0;
        if (s1.contains(s2) || s2.contains(s1)) return 0.8;
        return computeLevenshteinSimilarity(s1, s2);
    }

    @Override
    public double calculateMatchScore(Item other) {
        if (other == null) return 0.0;
        // Strict category match condition
        double categoryScore = this.category.equalsIgnoreCase(other.getCategory()) ? 1.0 : 0.0;
        if (categoryScore == 0.0) {
            return 0.0; // Different category -> 0% match
        }

        double titleSimilarity = computeLevenshteinSimilarity(this.name.toLowerCase(), other.getName().toLowerCase());
        double descSimilarity = calculateSimilarity(other);
        double locationSimilarity = calculateLocationScore(this.location, other.getLocation());

        // Composite weighted score: Title (35%), Description (45%), Location (20%)
        double composite = (titleSimilarity * 0.35) + (descSimilarity * 0.45) + (locationSimilarity * 0.20);
        return Math.round(composite * 100.0 * 100.0) / 100.0; // Return percentage with 2 decimal places
    }

    /**
     * Helper algorithm: Normalized Levenshtein distance similarity.
     */
    private double computeLevenshteinSimilarity(String s1, String s2) {
        int len1 = s1.length();
        int len2 = s2.length();
        if (len1 == 0 && len2 == 0) return 1.0;
        if (len1 == 0 || len2 == 0) return 0.0;

        int[][] dp = new int[len1 + 1][len2 + 1];
        for (int i = 0; i <= len1; i++) dp[i][0] = i;
        for (int j = 0; j <= len2; j++) dp[0][j] = j;

        for (int i = 1; i <= len1; i++) {
            for (int j = 1; j <= len2; j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                    Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                );
            }
        }
        int distance = dp[len1][len2];
        int maxLen = Math.max(len1, len2);
        return 1.0 - ((double) distance / maxLen);
    }

    // Encapsulation: Getters and Setters
    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Item name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Item category cannot be empty.");
        }
        this.category = category.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Item description cannot be empty.");
        }
        this.description = description.trim();
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException("Item location cannot be empty.");
        }
        this.location = location.trim();
    }

    public String getDateTime() {
        return dateTime;
    }

    public void setDateTime(String dateTime) {
        this.dateTime = dateTime;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = (status != null) ? status : ItemStatus.OPEN;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    @Override
    public String toString() {
        return String.format("[%s #%d] %s (%s) - %s [%s]", itemType, itemId, name, category, location, status);
    }
}
