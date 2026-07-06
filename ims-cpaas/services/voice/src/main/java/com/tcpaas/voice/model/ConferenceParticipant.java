package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conference_participants", indexes = {
        @Index(name = "idx_part_conf", columnList = "conferenceId"),
        @Index(name = "idx_part_call", columnList = "callId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConferenceParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String conferenceId;

    @Column(nullable = false)
    private String callId;

    @Column(nullable = false)
    private String participantId;

    private String phoneNumber;

    private String displayName;

    private Boolean muted;

    private Boolean deaf;

    private Boolean isSpeaker;

    @Column
    private Instant joinedAt;

    private Instant leftAt;

    private Boolean isActive;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        if (participantId == null) {
            participantId = "PART-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (muted == null) muted = false;
        if (deaf == null) deaf = false;
        if (isSpeaker == null) isSpeaker = false;
        if (isActive == null) isActive = true;
    }
}
