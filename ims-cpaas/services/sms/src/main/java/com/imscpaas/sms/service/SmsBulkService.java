package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.*;
import com.imscpaas.sms.exception.InvalidPhoneNumberException;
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
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SmsBulkService {

    private static final Logger log = LoggerFactory.getLogger(SmsBulkService.class);
    private static final int CHUNK_SIZE = 100;

    private final SmsMessageRepository messageRepository;
    private final SmsTemplateRepository templateRepository;
    private final SmsProviderService providerService;
    private final SmsRateLimiter rateLimiter;
    private final SmsCostCalculator costCalculator;
    private final PhoneNumberUtil phoneNumberUtil;
    private final MessageSplitter messageSplitter;
    private final TemplateRenderer templateRenderer;

    @Async("bulkSmsExecutor")
    @Transactional
    public CompletableFuture<SendBulkSmsResponse> sendBulk(SendBulkSmsRequest request,
                                                            String tenantId,
                                                            String organizationId) {
        String batchId = UUID.randomUUID().toString();
        ConcurrentLinkedQueue<BulkMessageResult> results = new ConcurrentLinkedQueue<>();
        AtomicInteger accepted = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);

        String body = request.getBody();
        int segmentCount = messageSplitter.calculateSegments(body);
        SmsProvider provider = providerService.selectProvider(
                request.getRecipients().get(0).getTo(), null);

        List<List<SendBulkSmsRequest.BulkRecipient>> chunks = chunkList(
                request.getRecipients(), CHUNK_SIZE);

        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (List<SendBulkSmsRequest.BulkRecipient> chunk : chunks) {
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                List<BulkMessageResult> chunkResults = new ArrayList<>();
                for (SendBulkSmsRequest.BulkRecipient recipient : chunk) {
                    try {
                        rateLimiter.checkRateLimit(tenantId, null);

                        String to = phoneNumberUtil.formatToE164(recipient.getTo());
                        String messageBody = body;
                        BigDecimal cost = costCalculator.calculateCost(body, to, null);

                        if (recipient.getTemplateVariables() != null && !recipient.getTemplateVariables().isEmpty()) {
                            messageBody = templateRenderer.render(body, recipient.getTemplateVariables());
                        }

                        SmsMessage smsMessage = SmsMessage.builder()
                                .tenantId(tenantId)
                                .organizationId(organizationId)
                                .fromNumber(request.getFrom())
                                .toNumber(to)
                                .body(messageBody)
                                .status(MessageStatus.PENDING)
                                .direction(com.imscpaas.sms.model.MessageDirection.OUTBOUND)
                                .segmentCount(segmentCount)
                                .cost(cost)
                                .currency("USD")
                                .providerName(provider.getProviderName())
                                .dlrUrl(request.getDlrUrl())
                                .metadata(request.getMetadata())
                                .build();

                        smsMessage = messageRepository.save(smsMessage);

                        try {
                            String providerMsgId = provider.sendMessage(
                                    request.getFrom(), to, messageBody, segmentCount, "GSM7");
                            smsMessage.setStatus(MessageStatus.SENT);
                            smsMessage.setProviderMessageId(providerMsgId);
                            smsMessage.setSentAt(Instant.now());
                            messageRepository.save(smsMessage);
                            accepted.incrementAndGet();
                            chunkResults.add(BulkMessageResult.builder()
                                    .to(to)
                                    .messageId(smsMessage.getId())
                                    .status(MessageStatus.SENT)
                                    .build());
                        } catch (Exception e) {
                            smsMessage.setStatus(MessageStatus.FAILED);
                            smsMessage.setStatusReason(e.getMessage());
                            messageRepository.save(smsMessage);
                            rejected.incrementAndGet();
                            chunkResults.add(BulkMessageResult.builder()
                                    .to(to)
                                    .messageId(smsMessage.getId())
                                    .status(MessageStatus.FAILED)
                                    .error(e.getMessage())
                                    .errorCode("PROVIDER_ERROR")
                                    .build());
                        }
                    } catch (InvalidPhoneNumberException e) {
                        rejected.incrementAndGet();
                        chunkResults.add(BulkMessageResult.builder()
                                .to(recipient.getTo())
                                .status(MessageStatus.REJECTED)
                                .error(e.getMessage())
                                .errorCode("INVALID_PHONE")
                                .build());
                    } catch (Exception e) {
                        rejected.incrementAndGet();
                        chunkResults.add(BulkMessageResult.builder()
                                .to(recipient.getTo())
                                .status(MessageStatus.FAILED)
                                .error(e.getMessage())
                                .errorCode("INTERNAL_ERROR")
                                .build());
                    }
                }
                results.addAll(chunkResults);
            });

            futures.add(future);

            try {
                Thread.sleep(1000L / request.getMaxMessagesPerSecond());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return CompletableFuture.completedFuture(SendBulkSmsResponse.builder()
                .batchId(UUID.nameUUIDFromBytes(batchId.getBytes()))
                .totalRecipients(request.getRecipients().size())
                .acceptedCount(accepted.get())
                .rejectedCount(rejected.get())
                .results(List.copyOf(results))
                .build());
    }

    private <T> List<List<T>> chunkList(List<T> list, int chunkSize) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += chunkSize) {
            chunks.add(list.subList(i, Math.min(list.size(), i + chunkSize)));
        }
        return chunks;
    }
}
