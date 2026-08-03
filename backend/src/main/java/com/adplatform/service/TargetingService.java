package com.adplatform.service;

import com.adplatform.datastructures.Trie;
import com.adplatform.entity.Campaign;
import com.adplatform.entity.TargetingRule;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Applies hard targeting filters (location, age, language, device) to decide
 * whether a campaign is *eligible* to be served for a given request, and
 * computes a soft "targeting match score" used later by the AdRanker.
 */
@Service
public class TargetingService {

    public boolean isEligible(Campaign campaign, String location, Integer age, String language, String device) {
        if (campaign.getTargetingRules().isEmpty()) {
            return true; // no rules -> unrestricted targeting
        }
        TargetingRule rule = campaign.getTargetingRules().get(0);

        if (!matchesCsv(rule.getLocations(), location)) return false;
        if (age != null) {
            int min = rule.getMinAge() == null ? 0 : rule.getMinAge();
            int max = rule.getMaxAge() == null ? 120 : rule.getMaxAge();
            if (age < min || age > max) return false;
        }
        if (!matchesCsv(rule.getLanguages(), language)) return false;
        if (!matchesCsv(rule.getDevices(), device)) return false;

        return true;
    }

    /** 0.0 - 1.0 score: how well interests/category line up, using a Trie for fast keyword lookups */
    public double interestMatchScore(Campaign campaign, String contentCategory, Set<String> userInterests) {
        if (campaign.getTargetingRules().isEmpty()) return 0.5;
        TargetingRule rule = campaign.getTargetingRules().get(0);
        Trie trie = Trie.fromCsv(rule.getInterests());

        int matches = 0;
        int total = 0;
        if (contentCategory != null && !contentCategory.isBlank()) {
            total++;
            if (trie.matches(contentCategory)) matches++;
        }
        if (userInterests != null) {
            for (String interest : userInterests) {
                total++;
                if (trie.matches(interest)) matches++;
            }
        }
        if (total == 0) return 0.5;
        return (double) matches / total;
    }

    private boolean matchesCsv(String csv, String value) {
        if (csv == null || csv.isBlank() || value == null) return true; // unrestricted
        Set<String> allowed = Arrays.stream(csv.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        return allowed.contains(value.trim().toLowerCase());
    }
}
