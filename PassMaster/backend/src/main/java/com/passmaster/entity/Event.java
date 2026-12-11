package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 1500)
    private String description;

    @Column(nullable = false)
    private String category; // Concert, Sports, Comedy, Theater, Tech, Movie

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String venue;

    private String address;
    private double distanceKm;
    private LocalDateTime eventDateTime;
    private String imageUrl;

    private double basePrice;
    private int popularityScore = 50;
    private double ratingAvg = 4.5;
    private int reviewCount = 0;

    private boolean trending = false;
    private boolean wheelchairAccessible = true;
    private boolean groupRecommended = false;
    private boolean outdoor = false;
    private String weatherAlert;

    private String parkingInfo;
    private double parkingFee = 100.0;

    private boolean queueEnabled = false;
    private int lastMinuteDealPercent = 0;
    private int cancellationFeePercent = 15;
    private boolean active = true;

    private LocalDateTime createdAt = LocalDateTime.now();
}

