package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "voice_calls", indexes = {
        @Index(name = "idx_call_tenant", columnList = "tenantId"),
        @Index(name = "idx_call_status", columnList = "status"),
        @Index(name = "idx_call_org_project", columnList = "orgId,projectId"),
        @Index(name = "idx_call_session", columnList = "sessionId"),
        @Index(name = "idx_call_queue", columnList = "queueId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoiceCall {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String callId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    @Column(nullable = false)
    private String fromNumber;

    @Column(nullable = false)
    private String toNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CallDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoiceCallStatus status;

    @Column
    private String sessionId;

    @Column
    private String callSipId;

    private String displayName;

    @Column(length = 1000)
    private String sipHeaders;

    private String sipTrunkId;

    private String queueId;

    private String ringGroupId;

    private String ivrFlowId;

    @Column
    private String conferenceId;

    @Column
    private String recordingId;

    private Boolean recordCall;

    @Column
    private Duration duration;

    @Column
    private Instant answeredAt;

    @Column
    private Instant endedAt;

    @Column(precision = 10, scale = 4)
    private BigDecimal cost;

    @Column(precision = 10, scale = 4)
    private BigDecimal ratePerMinute;

    @Column
    private Integer billingDurationSeconds;

    private String errorMessage;

    private String callWebhookUrl;

    private String statusCallbackUrl;

    @Column(columnDefinition = "jsonb")
    private String customHeaders;

    @Column(columnDefinition = "jsonb")
    private String callMetadata;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (callId == null) {
            callId = "VC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (status == null) {
            status = VoiceCallStatus.QUEUED;
        }
    }

    public Map<String, String> getSipHeadersMap() {
        if (sipHeaders == null || sipHeaders.isBlank()) return new HashMap<>();
        Map<String, String> map = new HashMap<>();
        String[] pairs = sipHeaders.split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], kv[1]);
        }
        return map;
    }

    public void setSipHeadersFromMap(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            this.sipHeaders = null;
            return;
        }
        StringBuilder sb = new StringBuilder();
        headers.forEach((k, v) -> sb.append(k).append("=").append(v).append("&"));
        if (!sb.isEmpty()) sb.setLength(sb.length() - 1);
        this.sipHeaders = sb.toString();
    }
}
