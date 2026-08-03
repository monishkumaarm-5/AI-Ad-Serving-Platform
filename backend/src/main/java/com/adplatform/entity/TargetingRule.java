package com.adplatform.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "targeting_rules")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TargetingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    @JsonIgnore
    private Campaign campaign;

    /** comma-separated list, e.g. "IN,US,UK" */
    private String locations;

    @Column(name = "min_age")
    @Builder.Default
    private Integer minAge = 0;

    @Column(name = "max_age")
    @Builder.Default
    private Integer maxAge = 120;

    /** comma-separated, e.g. "en,hi,ta" */
    private String languages;

    /** comma-separated, e.g. "mobile,desktop,tv" */
    private String devices;

    /** comma-separated interest/category keywords for the recommendation engine */
    private String interests;
}
