package com.adplatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "geo_stats", uniqueConstraints = @UniqueConstraint(columnNames = {"campaign_id", "country", "city"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeoStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    private String country;
    private String city;

    @Builder.Default
    private Long impressions = 0L;

    @Builder.Default
    private Long clicks = 0L;
}
