package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conferences", indexes = {
        @Index(name = "idx_conf_tenant", columnList = "tenantId"),
        @Index(name = "idx_conf_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String conferenceId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConferenceStatus status;

    private String mediaServerId;

    @Column
    private String conferenceSipUri;

    private Boolean muted;

    private Boolean recordConference;

    private Boolean enableDtmf;

    private String pinCode;

    @Column
    private Integer maxParticipants;

    @Column
    private Duration duration;

    private String beepSound;

    private String welcomeMessage;

    @Column
    private Instant startedAt;

    private Instant endedAt;

    private String errorMessage;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (conferenceId == null) {
            conferenceId = "CONF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (status == null) {
            status = ConferenceStatus.CREATED;
        }
        if (muted == null) muted = false;
        if (recordConference == null) recordConference = false;
        if (enableDtmf == null) enableDtmf = true;
        if (maxParticipants == null) maxParticipants = 50;
    }
}
