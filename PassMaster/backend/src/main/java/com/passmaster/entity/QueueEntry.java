package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "queue_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class QueueEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long eventId;
    private Long userId;
    private int position;
    private String status; // WAITING, ACTIVE, EXPIRED, COMPLETED
    private LocalDateTime joinedAt = LocalDateTime.now();
    private LocalDateTime expiresAt;
}

