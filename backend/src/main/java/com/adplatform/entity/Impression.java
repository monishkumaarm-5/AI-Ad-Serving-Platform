package com.adplatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "impressions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Impression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "user_ref")
    private String userRef;

    private String device;
    private String country;
    private String city;
    private String language;

    @Column(name = "served_at")
    @Builder.Default
    private LocalDateTime servedAt = LocalDateTime.now();

    @Column(name = "hour_bucket")
    private String hourBucket;
}
