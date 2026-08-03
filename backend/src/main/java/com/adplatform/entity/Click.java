package com.adplatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "clicks")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Click {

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

    @Column(name = "clicked_at")
    @Builder.Default
    private LocalDateTime clickedAt = LocalDateTime.now();

    @Column(name = "hour_bucket")
    private String hourBucket;
}
