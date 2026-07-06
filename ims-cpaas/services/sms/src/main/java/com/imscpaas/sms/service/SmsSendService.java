package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.SendSmsRequest;
import com.imscpaas.sms.dto.SendSmsResponse;
import com.imscpaas.sms.event.SmsEventPublisher;
import com.imscpaas.sms.exception.InsufficientBalanceException;
import com.imscpaas.sms.exception.InvalidPhoneNumberException;
import com.imscpaas.sms.exception.ProviderException;
import com.imscpaas.sms.mapper.SmsMapper;
import com.imscpaas.sms.model.MessageDirection;
import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.model.SmsTemplate;
import com.imscpaas.sms.provider.SmsProvider;
import com.imscpaas.sms.repository.SmsMessageRepository;
import com.imscpaas.sms.repository.SmsTemplateRepository;
import com.imscpaas.sms.util.MessageSplitter;
import com.imscpaas.sms.util.PhoneNumberUtil;
import com.imscpaas.sms.util.TemplateRenderer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SmsSendService {

    private static final Logger log = LoggerFactory.getLogger(SmsSendService.class);

    private final SmsMessageRepository messageRepository;
    private final SmsTemplateRepository templateRepository;
    private final SmsProviderService providerService;
    private final SmsRateLimiter rateLimiter;
    private final SmsCostCalculator costCalculator;
    private final SmsEventPublisher eventPublisher;
    private final PhoneNumberUtil phoneNumberUtil;
    private final MessageSplitter messageSplitter;
    private final TemplateRenderer templateRenderer;
    private final SmsMapper smsMapper;

    @Transactional
    public SendSmsResponse sendSms(SendSmsRequest request, String tenantId, String organizationId) {
        validateRequest(request);

        String to = phoneNumberUtil.formatToE164(request.getTo());
        String from = request.getFrom();
        String body = request.getBody();

        if (request.getTemplateId() != null) {
            SmsTemplate template = templateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + request.getTemplateId()));
            if (!template.getIsActive()) {
                throw new IllegalArgumentException("Template is not active: " + request.getTemplateId());
            }
            body = templateRenderer.render(template.getBody(), request.getTemplateVariables());
            if (template.getFromNumberOverride() != null) {
                from = template.getFromNumberOverride();
            }
        }

        rateLimiter.checkRateLimit(tenantId, null);

        MessageSplitter.SplitResult splitResult = messageSplitter.split(body);
        int segmentCount = splitResult.getSegmentCount();
        String encoding = splitResult.getEncoding();

        BigDecimal cost = costCalculator.calculateCost(body, to, null);

        SmsProvider provider = providerService.selectProvider(to, null);

        SmsMessage.SmsMessageBuilder builder = SmsMessage.builder()
                .tenantId(tenantId)
                .organizationId(organizationId)
                .fromNumber(from)
                .toNumber(to)
                .body(body)
                .bodyEncoding(SmsMessage.BodyEncoding.valueOf(encoding))
                .status(MessageStatus.QUEUED)
                .direction(MessageDirection.OUTBOUND)
                .segmentCount(segmentCount)
                .cost(cost)
                .currency("USD")
                .providerName("unknown")
                .correlationId(request.getCorrelationId())
                .templateId(request.getTemplateId())
                .templateVariables(request.getTemplateVariables())
                .priority(request.getPriority())
                .ttlSeconds(request.getTtlSeconds())
                .dlrUrl(request.getDlrUrl())
                .webhookUrl(request.getWebhookUrl())
                .metadata(request.getMetadata())
                .maxRetries(3)
                .messageType("sms");

        SmsMessage message = builder.build();
        message = messageRepository.save(message);

        message.setStatus(MessageStatus.PENDING);
        message.setProviderName(provider.getProviderName());
        message = messageRepository.save(message);

        try {
            String providerMessageId = provider.sendMessage(from, to, body, segmentCount, encoding);
            message.setStatus(MessageStatus.SENT);
            message.setProviderName(provider.getProviderName());
            message.setProviderMessageId(providerMessageId);
            message.setSentAt(Instant.now());
            message = messageRepository.save(message);
            providerService.reportProviderSuccess(provider.getProviderName());
            eventPublisher.publishMessageSent(message);
        } catch (Exception e) {
            log.error("Failed to send message {} via provider {}: {}",
                    message.getId(), provider.getProviderName(), e.getMessage(), e);
            message.setStatus(MessageStatus.FAILED);
            message.setStatusReason(e.getMessage());
            message.setProviderName(provider.getProviderName());
            message = messageRepository.save(message);
            providerService.reportProviderFailure(provider.getProviderName(), e);
            eventPublisher.publishMessageFailed(message);
            throw new ProviderException(provider.getProviderName(), "Failed to send SMS: " + e.getMessage(), e);
        }

        return smsMapper.toSendSmsResponse(message);
    }

    @Async("smsTaskExecutor")
    @Transactional
    public void sendSmsAsync(SendSmsRequest request, String tenantId, String organizationId) {
        try {
            sendSms(request, tenantId, organizationId);
        } catch (Exception e) {
            log.error("Async SMS send failed: {}", e.getMessage(), e);
        }
    }

    @Transactional
    public void retryMessage(SmsMessage message) {
        if (message.getRetryCount() >= message.getMaxRetries()) {
            log.warn("Message {} has exhausted retries ({} / {})", message.getId(),
                    message.getRetryCount(), message.getMaxRetries());
            message.setStatus(MessageStatus.FAILED);
            message.setStatusReason("Max retries exceeded");
            messageRepository.save(message);
            eventPublisher.publishMessageFailed(message);
            return;
        }

        SmsProvider provider;
        try {
            provider = providerService.selectProvider(message.getToNumber(), null);
        } catch (Exception e) {
            log.error("No provider available for retry of message {}: {}", message.getId(), e.getMessage());
            return;
        }

        message.setRetryCount(message.getRetryCount() + 1);
        message.setStatus(MessageStatus.PENDING);
        messageRepository.save(message);

        try {
            String providerMsgId = provider.sendMessage(
                    message.getFromNumber(),
                    message.getToNumber(),
                    message.getBody(),
                    message.getSegmentCount(),
                    message.getBodyEncoding().name());
            message.setStatus(MessageStatus.SENT);
            message.setProviderMessageId(providerMsgId);
            message.setProviderName(provider.getProviderName());
            message.setSentAt(Instant.now());
            message.setStatusReason(null);
            messageRepository.save(message);
            providerService.reportProviderSuccess(provider.getProviderName());
            eventPublisher.publishMessageSent(message);
            log.info("Successfully retried message {} on attempt {}", message.getId(), message.getRetryCount());
        } catch (Exception e) {
            log.error("Retry attempt {} failed for message {}: {}",
                    message.getRetryCount(), message.getId(), e.getMessage());
            message.setStatus(MessageStatus.QUEUED);
            message.setStatusReason(e.getMessage());
            message.setProviderName(provider.getProviderName());
            messageRepository.save(message);
            providerService.reportProviderFailure(provider.getProviderName(), e);

            if (message.getRetryCount() < message.getMaxRetries()) {
                eventPublisher.publishRetryMessage(message);
            } else {
                message.setStatus(MessageStatus.FAILED);
                messageRepository.save(message);
                eventPublisher.publishMessageFailed(message);
            }
        }
    }

    @Transactional
    public void sendScheduledMessage(SmsMessage message) {
        SmsProvider provider = providerService.selectProvider(message.getToNumber(), null);
        try {
            String providerMsgId = provider.sendMessage(
                    message.getFromNumber(),
                    message.getToNumber(),
                    message.getBody(),
                    message.getSegmentCount(),
                    message.getBodyEncoding() != null ? message.getBodyEncoding().name() : "GSM7");
            message.setStatus(MessageStatus.SENT);
            message.setProviderMessageId(providerMsgId);
            message.setProviderName(provider.getProviderName());
            message.setSentAt(Instant.now());
            messageRepository.save(message);
            providerService.reportProviderSuccess(provider.getProviderName());
            eventPublisher.publishMessageSent(message);
        } catch (Exception e) {
            log.error("Failed to send scheduled message {}: {}", message.getId(), e.getMessage());
            message.setStatus(MessageStatus.FAILED);
            message.setStatusReason(e.getMessage());
            messageRepository.save(message);
            providerService.reportProviderFailure(provider.getProviderName(), e);
        }
    }

    private void validateRequest(SendSmsRequest request) {
        if (!phoneNumberUtil.isValidPhoneNumber(request.getTo())) {
            throw new InvalidPhoneNumberException(request.getTo());
        }
        if (!phoneNumberUtil.isValidSenderId(request.getFrom())) {
            throw new InvalidPhoneNumberException(request.getFrom(), "Invalid sender ID");
        }
        if (request.getBody() == null || request.getBody().isBlank()) {
            throw new IllegalArgumentException("Message body cannot be empty");
        }
        if (request.getBody().length() > 5000) {
            throw new IllegalArgumentException("Message body exceeds maximum length of 5000 characters");
        }
    }
}
