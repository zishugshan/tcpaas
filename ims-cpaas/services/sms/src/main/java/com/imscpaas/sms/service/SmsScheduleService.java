package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.ScheduleSmsRequest;
import com.imscpaas.sms.dto.ScheduleSmsResponse;
import com.imscpaas.sms.event.SmsEventPublisher;
import com.imscpaas.sms.exception.InvalidPhoneNumberException;
import com.imscpaas.sms.mapper.SmsMapper;
import com.imscpaas.sms.model.MessageDirection;
import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.model.SmsTemplate;
import com.imscpaas.sms.repository.SmsMessageRepository;
import com.imscpaas.sms.repository.SmsTemplateRepository;
import com.imscpaas.sms.util.MessageSplitter;
import com.imscpaas.sms.util.PhoneNumberUtil;
import com.imscpaas.sms.util.TemplateRenderer;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RScheduledExecutorService;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SmsScheduleService {

    private static final Logger log = LoggerFactory.getLogger(SmsScheduleService.class);

    private final SmsMessageRepository messageRepository;
    private final SmsTemplateRepository templateRepository;
    private final SmsEventPublisher eventPublisher;
    private final SmsSendService smsSendService;
    private final PhoneNumberUtil phoneNumberUtil;
    private final MessageSplitter messageSplitter;
    private final TemplateRenderer templateRenderer;
    private final SmsMapper smsMapper;
    private final RedissonClient redissonClient;

    @Transactional
    public ScheduleSmsResponse scheduleSms(ScheduleSmsRequest request, String tenantId, String organizationId) {
        if (!phoneNumberUtil.isValidPhoneNumber(request.getTo())) {
            throw new InvalidPhoneNumberException(request.getTo());
        }

        String to = phoneNumberUtil.formatToE164(request.getTo());
        String body = request.getBody();
        String from = request.getFrom();

        if (request.getTemplateId() != null) {
            SmsTemplate template = templateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + request.getTemplateId()));
            if (!template.getIsActive()) {
                throw new IllegalArgumentException("Template is not active");
            }
            body = templateRenderer.render(template.getBody(), request.getTemplateVariables());
            if (template.getFromNumberOverride() != null) {
                from = template.getFromNumberOverride();
            }
        }

        int segmentCount = messageSplitter.calculateSegments(body);

        SmsMessage message = SmsMessage.builder()
                .tenantId(tenantId)
                .organizationId(organizationId)
                .fromNumber(from)
                .toNumber(to)
                .body(body)
                .status(MessageStatus.SCHEDULED)
                .direction(MessageDirection.OUTBOUND)
                .segmentCount(segmentCount)
                .cost(java.math.BigDecimal.ZERO)
                .currency("USD")
                .correlationId(request.getCorrelationId())
                .templateId(request.getTemplateId())
                .templateVariables(request.getTemplateVariables())
                .scheduleAt(request.getScheduleAt())
                .dlrUrl(request.getDlrUrl())
                .webhookUrl(request.getWebhookUrl())
                .metadata(request.getMetadata())
                .build();

        message = messageRepository.save(message);

        long delayMillis = java.time.Duration.between(Instant.now(), request.getScheduleAt()).toMillis();
        if (delayMillis > 0) {
            scheduleWithRedisson(message, delayMillis);
        }

        eventPublisher.publishScheduledMessage(message);

        return smsMapper.toScheduleSmsResponse(message);
    }

    private void scheduleWithRedisson(SmsMessage message, long delayMillis) {
        try {
            RScheduledExecutorService executor = redissonClient.getExecutorService("sms-scheduler");
            executor.schedule(() -> {
                try {
                    smsSendService.sendScheduledMessage(message);
                } catch (Exception e) {
                    log.error("Failed to execute scheduled message {}: {}", message.getId(), e.getMessage());
                }
            }, delayMillis, TimeUnit.MILLISECONDS);
            log.debug("Scheduled message {} in Redisson with delay {}ms", message.getId(), delayMillis);
        } catch (Exception e) {
            log.warn("Redisson scheduling failed for message {}, will use poll-based fallback: {}",
                    message.getId(), e.getMessage());
        }
    }

    @Scheduled(fixedRateString = "${sms.schedule.poll-interval-ms:10000}")
    @Transactional
    public void pollScheduledMessages() {
        try {
            Instant now = Instant.now();
            List<SmsMessage> readyMessages = messageRepository.findMessagesReadyToSend(now,
                    org.springframework.data.domain.PageRequest.of(0, 100));

            for (SmsMessage message : readyMessages) {
                try {
                    smsSendService.sendScheduledMessage(message);
                    log.debug("Delivered scheduled message {} via poll", message.getId());
                } catch (Exception e) {
                    log.error("Failed to deliver scheduled message {}: {}", message.getId(), e.getMessage());
                }
            }

            if (!readyMessages.isEmpty()) {
                log.info("Polled and processed {} scheduled messages", readyMessages.size());
            }
        } catch (Exception e) {
            log.error("Error polling scheduled messages: {}", e.getMessage(), e);
        }
    }
}
