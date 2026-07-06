package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_recordings", indexes = {
        @Index(name = "idx_recording_call", columnList = "callId"),
        @Index(name = "idx_recording_tenant", columnList = "tenantId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CallRecording {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String recordingId;

    @Column(nullable = false)
    private String callId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordingStatus status;

    @Column
    private String mediaServerId;

    @Column
    private String fileUrl;

    @Column
    private String filePath;

    @Column
    private String fileName;

    @Column
    private String format;

    @Column
    private Long fileSizeBytes;

    @Column
    private Duration duration;

    private Boolean stereo;

    @Column
    private String recordingType;

    @Column
    private String sipCallId;

    private String recordingWebhookUrl;

    private String errorMessage;

    @CreationTimestamp
    private Instant startedAt;

    private Instant stoppedAt;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (recordingId == null) {
            recordingId = "REC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (status == null) {
            status = RecordingStatus.INITIATING;
        }
    }
}
