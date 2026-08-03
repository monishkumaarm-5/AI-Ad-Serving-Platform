package com.adplatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "hourly_stats", uniqueConstraints = @UniqueConstraint(columnNames = {"campaign_id", "hour_bucket"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HourlyStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "hour_bucket", nullable = false)
    private String hourBucket;

    @Builder.Default
    private Long impressions = 0L;

    @Builder.Default
    private Long clicks = 0L;

    @Builder.Default
    private BigDecimal revenue = BigDecimal.ZERO;
}
