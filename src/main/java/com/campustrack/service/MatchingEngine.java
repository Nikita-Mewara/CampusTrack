package com.campustrack.service;

import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.LostItem;
import com.campustrack.model.MatchResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: POLYMORPHISM (METHOD OVERLOADING)
 * MANDATORY CONCEPT B: COLLECTIONS (HashMap, HashSet, ArrayList, PriorityQueue)
 * MatchingEngine:
 * 1. Categorizes items into HashMap<String, List<Item>> for high-performance lookup.
 * 2. Uses HashSet to deduplicate already processed lost-found pairs.
 * 3. Applies Levenshtein Distance and composite similarity weights.
 * ============================================================================
 */
public class MatchingEngine {

    private static final double MINIMUM_MATCH_THRESHOLD = 30.0; // Minimum 30% match to report

    public MatchingEngine() {}

    /**
     * MANDATORY CONCEPT B: Collections (HashMap for category indexing, HashSet for deduplication)
     * Compares all open lost items against found items.
     */
    public List<MatchResult> findMatches(List<Item> allItems) {
        List<MatchResult> results = new ArrayList<>();
        if (allItems == null || allItems.isEmpty()) {
            return results;
        }

        // 1. Group items by Category using HashMap (Concept B)
        Map<String, List<Item>> categoryMap = new HashMap<>();
        for (Item item : allItems) {
            String cat = item.getCategory().toLowerCase().trim();
            categoryMap.computeIfAbsent(cat, k -> new ArrayList<>()).add(item);
        }

        // 2. HashSet to track pairs and prevent duplicate match reports (Concept B)
        Set<String> processedPairs = new HashSet<>();

        // 3. For each category, compare Lost vs Found items
        for (Map.Entry<String, List<Item>> entry : categoryMap.entrySet()) {
            List<Item> categoryItems = entry.getValue();

            List<LostItem> lostItems = new ArrayList<>();
            List<FoundItem> foundItems = new ArrayList<>();

            for (Item it : categoryItems) {
                if (it instanceof LostItem lost) {
                    lostItems.add(lost);
                } else if (it instanceof FoundItem found) {
                    foundItems.add(found);
                }
            }

            for (LostItem lost : lostItems) {
                for (FoundItem found : foundItems) {
                    String pairKey = lost.getItemId() + "-" + found.getItemId();
                    if (processedPairs.contains(pairKey)) {
                        continue;
                    }
                    processedPairs.add(pairKey);

                    // Polymorphism & Abstraction: calculateMatchScore
                    double score = calculateScore(lost, found);
                    if (score >= MINIMUM_MATCH_THRESHOLD) {
                        MatchResult match = new MatchResult(lost, found, score);
                        results.add(match);
                    }
                }
            }
        }

        // Sort results descending by match score
        Collections.sort(results);
        return results;
    }

    /**
     * MANDATORY CONCEPT A: Method Overloading 1
     * Calculates score between two domain Item objects.
     */
    public double calculateScore(Item item1, Item item2) {
        if (item1 == null || item2 == null) return 0.0;
        return item1.calculateMatchScore(item2);
    }

    /**
     * MANDATORY CONCEPT A: Method Overloading 2
     * Calculates raw string similarity using Levenshtein distance with custom weighting.
     */
    public double calculateScore(String text1, String text2, double weight) {
        if (text1 == null || text2 == null) return 0.0;
        double sim = 1.0 - ((double) levenshteinDistance(text1.toLowerCase(), text2.toLowerCase())
                / Math.max(1, Math.max(text1.length(), text2.length())));
        return Math.max(0.0, sim * weight);
    }

    /**
     * Levenshtein Distance algorithm implementation as highlighted in Slide 10 of PPT.
     */
    public int levenshteinDistance(String a, String b) {
        int[] costs = new int[b.length() + 1];
        for (int j = 0; j < costs.length; j++) {
            costs[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            costs[0] = i;
            int nw = i - 1;
            for (int j = 1; j <= b.length(); j++) {
                int cj = Math.min(1 + Math.min(costs[j], costs[j - 1]),
                        a.charAt(i - 1) == b.charAt(j - 1) ? nw : nw + 1);
                nw = costs[j];
                costs[j] = cj;
            }
        }
        return costs[b.length()];
    }
}
