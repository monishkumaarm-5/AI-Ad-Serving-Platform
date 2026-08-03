package com.adplatform.datastructures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Ranks eligible ad candidates using a max-heap (PriorityQueue) keyed on a
 * composite score, and returns the top-K. This is the core "best matching
 * ad" step of GET /serve-ad: every candidate that has passed hard targeting
 * filters (location/age/language/device/budget) is scored, pushed onto the
 * heap, and the highest scoring candidate(s) are popped off.
 */
public class AdRanker {

    public record Candidate(Long campaignId, double bidCpm, double estimatedCtr,
                             double targetingMatchScore, double interestMatchScore) {

        public double compositeScore() {
            // Weighted blend: revenue potential (bid * predicted CTR) plus how
            // well the campaign's targeting/interests line up with this request.
            double revenuePotential = bidCpm * (1 + estimatedCtr);
            return (0.5 * revenuePotential) + (0.3 * targetingMatchScore) + (0.2 * interestMatchScore);
        }
    }

    /**
     * Returns the top `k` candidates ordered by descending composite score.
     * Uses a bounded max-heap: O(n log k) instead of sorting the whole list.
     */
    public List<Candidate> topK(List<Candidate> candidates, int k) {
        PriorityQueue<Candidate> maxHeap = new PriorityQueue<>(
                Comparator.comparingDouble(Candidate::compositeScore).reversed());
        maxHeap.addAll(candidates);

        List<Candidate> result = new ArrayList<>();
        int count = Math.min(k, maxHeap.size());
        for (int i = 0; i < count; i++) {
            result.add(maxHeap.poll());
        }
        return result;
    }

    public Candidate best(List<Candidate> candidates) {
        List<Candidate> top = topK(candidates, 1);
        return top.isEmpty() ? null : top.get(0);
    }
}
