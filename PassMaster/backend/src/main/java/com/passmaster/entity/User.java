package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    private String phone;
    private String city;

    @Column(nullable = false)
    private String role; // USER or ADMIN

    @Column(nullable = false)
    private boolean blocked = false;

    private String provider; // LOCAL or GOOGLE
    private String preferredLanguage = "en";
    private String interests; // e.g. "Concert,Sports,Comedy"

    @Column(unique = true)
    private String referralCode;
    private String referredBy;

    private double walletBalance = 0.0;
    private int rewardPoints = 0;

    private String resetToken;
    private LocalDateTime resetTokenExpiry;

    private LocalDateTime createdAt = LocalDateTime.now();
}

