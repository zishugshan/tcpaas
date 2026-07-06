package com.imscpaas.sms.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_campaign_members", indexes = {
        @Index(name = "idx_campaign_member_campaign", columnList = "campaign_id"),
        @Index(name = "idx_campaign_member_phone", columnList = "phone_number"),
        @Index(name = "idx_campaign_member_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@EntityListeners(AuditingEntityListener.class)
public class SmsCampaignMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id", nullable = false)
    private SmsCampaign campaign;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "status", length = 20)
    @Enumerated(EnumType.STRING)
    private MessageStatus status;

    @Column(name = "message_id")
    private UUID messageId;

    @Column(name = "template_variables", columnDefinition = "TEXT")
    private String templateVariables;

    @Column(name = "error_code", length = 50)
    private String errorCode;

    @Column(name = "sent_at")
    private Instant sentAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
