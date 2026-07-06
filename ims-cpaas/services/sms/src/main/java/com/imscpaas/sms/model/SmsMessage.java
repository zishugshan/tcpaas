package com.imscpaas.sms.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "sms_messages", indexes = {
        @Index(name = "idx_sms_messages_tenant", columnList = "tenant_id"),
        @Index(name = "idx_sms_messages_org", columnList = "organization_id"),
        @Index(name = "idx_sms_messages_status", columnList = "status"),
        @Index(name = "idx_sms_messages_direction", columnList = "direction"),
        @Index(name = "idx_sms_messages_to", columnList = "to_number"),
        @Index(name = "idx_sms_messages_created", columnList = "created_at DESC"),
        @Index(name = "idx_sms_messages_correlation", columnList = "correlation_id"),
        @Index(name = "idx_sms_messages_campaign", columnList = "campaign_id")
})
@NamedEntityGraph(name = "SmsMessage.full", attributeNodes = {})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@EntityListeners(AuditingEntityListener.class)
public class SmsMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, length = 50)
    private String tenantId;

    @Column(name = "organization_id", nullable = false, length = 50)
    private String organizationId;

    @Column(name = "project_id", length = 50)
    private String projectId;

    @Column(name = "from_number", nullable = false, length = 20)
    private String fromNumber;

    @Column(name = "to_number", nullable = false, length = 20)
    private String toNumber;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "body_encoding", length = 10)
    @Enumerated(EnumType.STRING)
    private BodyEncoding bodyEncoding;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private MessageStatus status;

    @Column(name = "direction", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private MessageDirection direction;

    @Column(name = "message_type", length = 10)
    private String messageType;

    @Column(name = "segment_count")
    private Integer segmentCount;

    @Column(name = "segment_ref")
    private String segmentRef;

    @Column(name = "price", precision = 10, scale = 4)
    private BigDecimal price;

    @Column(name = "cost", precision = 10, scale = 4)
    private BigDecimal cost;

    @Column(name = "currency", length = 3)
    @Builder.Default
    private String currency = "USD";

    @Column(name = "provider_name", length = 50)
    private String providerName;

    @Column(name = "provider_message_id", length = 100)
    private String providerMessageId;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @Column(name = "campaign_id")
    private UUID campaignId;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "template_variables")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> templateVariables;

    @Column(name = "priority")
    @Builder.Default
    private Integer priority = 0;

    @Column(name = "ttl_seconds")
    private Integer ttlSeconds;

    @Column(name = "schedule_at")
    private Instant scheduleAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "status_reason", columnDefinition = "TEXT")
    private String statusReason;

    @Column(name = "error_code", length = 50)
    private String errorCode;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "max_retries")
    @Builder.Default
    private Integer maxRetries = 3;

    @Column(name = "dlr_url", length = 500)
    private String dlrUrl;

    @Column(name = "dlr_method", length = 10)
    private String dlrMethod;

    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;

    @Column(name = "mcc_mnc", length = 10)
    private String mccMnc;

    @Column(name = "country_code", length = 5)
    private String countryCode;

    @Column(name = "operator_name", length = 100)
    private String operatorName;

    @Column(name = "source_ip", length = 45)
    private String sourceIp;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "metadata")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public enum BodyEncoding {
        GSM7, UCS2, LATIN1
    }
}
