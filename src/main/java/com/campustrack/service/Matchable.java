package com.campustrack.service;

import com.campustrack.model.Item;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - ABSTRACTION
 * As specifically required in Slide 9 of the project presentation:
 * "The Matchable interface hides implementation via calculateSimilarity(),
 * calculateLocationScore(), calculateMatchScore()."
 * ============================================================================
 */
public interface Matchable {

    /**
     * Calculates textual similarity score between descriptions using Levenshtein distance.
     * @param other The item to compare against
     * @return Similarity score between 0.0 and 1.0
     */
    double calculateSimilarity(Item other);

    /**
     * Calculates proximity/location similarity score between two reported locations.
     * @param location1 Reported location 1
     * @param location2 Reported location 2
     * @return Location score between 0.0 and 1.0
     */
    double calculateLocationScore(String location1, String location2);

    /**
     * Calculates the composite weighted match score considering category,
     * description similarity, and campus location.
     * @param other The counterpart item (e.g. LostItem vs FoundItem)
     * @return Final match percentage from 0.0 to 100.0%
     */
    double calculateMatchScore(Item other);
}
