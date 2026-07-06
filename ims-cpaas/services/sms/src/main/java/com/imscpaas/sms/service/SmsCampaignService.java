package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.CampaignResponse;
import com.imscpaas.sms.dto.CreateCampaignRequest;
import com.imscpaas.sms.mapper.SmsMapper;
import com.imscpaas.sms.model.*;
import com.imscpaas.sms.provider.SmsProvider;
import com.imscpaas.sms.repository.SmsCampaignRepository;
import com.imscpaas.sms.repository.SmsMessageRepository;
import com.imscpaas.sms.repository.SmsTemplateRepository;
import com.imscpaas.sms.util.TemplateRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SmsCampaignService {

    private static final Logger log = LoggerFactory.getLogger(SmsCampaignService.class);
    private static final int CAMPAIGN_CHUNK_SIZE = 50;

    private final SmsCampaignRepository campaignRepository;
    private final SmsTemplateRepository templateRepository;
    private final SmsMessageRepository messageRepository;
    private final SmsProviderService providerService;
    private final SmsRateLimiter rateLimiter;
    private final SmsMapper smsMapper;
    private final TemplateRenderer templateRenderer;
    private final Executor bulkSmsExecutor;

    public SmsCampaignService(SmsCampaignRepository campaignRepository,
                               SmsTemplateRepository templateRepository,
                               SmsMessageRepository messageRepository,
                               SmsProviderService providerService,
                               SmsRateLimiter rateLimiter,
                               SmsMapper smsMapper,
                               TemplateRenderer templateRenderer,
                               @Qualifier("bulkSmsExecutor") Executor bulkSmsExecutor) {
        this.campaignRepository = campaignRepository;
        this.templateRepository = templateRepository;
        this.messageRepository = messageRepository;
        this.providerService = providerService;
        this.rateLimiter = rateLimiter;
        this.smsMapper = smsMapper;
        this.templateRenderer = templateRenderer;
        this.bulkSmsExecutor = bulkSmsExecutor;
    }

    @Transactional
    public CampaignResponse createCampaign(CreateCampaignRequest request, String tenantId, String organizationId) {
        SmsCampaign campaign = smsMapper.toCampaign(request);
        campaign.setTenantId(tenantId);
        campaign.setOrganizationId(organizationId);
        campaign.setStatus(SmsCampaign.CampaignStatus.DRAFT);
        campaign.setTotalRecipients(request.getRecipients().size());

        if (request.getTemplateId() != null) {
            templateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + request.getTemplateId()));
        }

        Set<SmsCampaignMember> members = new HashSet<>();
        for (CreateCampaignRequest.CampaignRecipient recipient : request.getRecipients()) {
            SmsCampaignMember member = SmsCampaignMember.builder()
                    .campaign(campaign)
                    .phoneNumber(recipient.getPhoneNumber())
                    .name(recipient.getName())
                    .status(MessageStatus.QUEUED)
                    .templateVariables(recipient.getTemplateVariables() != null ?
                            recipient.getTemplateVariables().toString() : null)
                    .build();
            members.add(member);
        }
        campaign.setMembers(members);

        campaign = campaignRepository.save(campaign);
        log.info("Created campaign {} with {} members", campaign.getId(), campaign.getTotalRecipients());

        return smsMapper.toCampaignResponse(campaign);
    }

    @Transactional(readOnly = true)
    public CampaignResponse getCampaign(UUID id, String tenantId) {
        SmsCampaign campaign = campaignRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));
        return smsMapper.toCampaignResponse(campaign);
    }

    @Transactional(readOnly = true)
    public Page<CampaignResponse> getCampaigns(String tenantId, String organizationId,
                                                int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ?
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<SmsCampaign> campaigns;
        if (organizationId != null) {
            campaigns = campaignRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            campaigns = campaignRepository.findByTenantId(tenantId, pageable);
        }

        return campaigns.map(smsMapper::toCampaignResponse);
    }

    @Transactional
    public CampaignResponse startCampaign(UUID id, String tenantId) {
        SmsCampaign campaign = campaignRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));

        if (campaign.getStatus() != SmsCampaign.CampaignStatus.DRAFT &&
            campaign.getStatus() != SmsCampaign.CampaignStatus.SCHEDULED) {
            throw new IllegalStateException("Campaign cannot be started from status: " + campaign.getStatus());
        }

        campaign.setStatus(SmsCampaign.CampaignStatus.RUNNING);
        campaign = campaignRepository.save(campaign);

        UUID campaignId = campaign.getId();
        bulkSmsExecutor.execute(() -> executeCampaign(campaignId));

        return smsMapper.toCampaignResponse(campaign);
    }

    @Transactional
    public CampaignResponse pauseCampaign(UUID id, String tenantId) {
        SmsCampaign campaign = campaignRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));

        if (campaign.getStatus() != SmsCampaign.CampaignStatus.RUNNING) {
            throw new IllegalStateException("Only running campaigns can be paused");
        }

        campaign.setStatus(SmsCampaign.CampaignStatus.PAUSED);
        campaign = campaignRepository.save(campaign);

        return smsMapper.toCampaignResponse(campaign);
    }

    @Transactional
    public CampaignResponse cancelCampaign(UUID id, String tenantId) {
        SmsCampaign campaign = campaignRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));

        campaign.setStatus(SmsCampaign.CampaignStatus.CANCELLED);
        campaign = campaignRepository.save(campaign);

        return smsMapper.toCampaignResponse(campaign);
    }

    @Transactional
    public void executeCampaign(UUID campaignId) {
        SmsCampaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + campaignId));

        log.info("Starting execution of campaign {}", campaign.getId());

        List<SmsCampaignMember> members = campaign.getMembers()
                .stream()
                .filter(m -> m.getStatus() == MessageStatus.QUEUED)
                .toList();

        AtomicInteger sentCount = new AtomicInteger(0);
        AtomicInteger failedCount = new AtomicInteger(0);

        String firstPhone = members.isEmpty() ? "" : members.get(0).getPhoneNumber();
        SmsProvider provider = providerService.selectProvider(firstPhone, null);
        String body = resolveCampaignBody(campaign);

        for (int i = 0; i < members.size(); i += CAMPAIGN_CHUNK_SIZE) {
            if (campaign.getStatus() == SmsCampaign.CampaignStatus.PAUSED ||
                campaign.getStatus() == SmsCampaign.CampaignStatus.CANCELLED) {
                log.info("Campaign {} paused or cancelled, stopping execution", campaign.getId());
                break;
            }

            int end = Math.min(i + CAMPAIGN_CHUNK_SIZE, members.size());
            List<SmsCampaignMember> chunk = members.subList(i, end);

            for (SmsCampaignMember member : chunk) {
                try {
                    rateLimiter.checkRateLimit(campaign.getTenantId(), null);

                    String messageBody = body;
                    if (member.getTemplateVariables() != null && !member.getTemplateVariables().isEmpty()) {
                        messageBody = templateRenderer.render(body, parseTemplateVars(member.getTemplateVariables()));
                    }

                    SmsMessage smsMessage = SmsMessage.builder()
                            .tenantId(campaign.getTenantId())
                            .organizationId(campaign.getOrganizationId())
                            .fromNumber(campaign.getFromNumber())
                            .toNumber(member.getPhoneNumber())
                            .body(messageBody)
                            .status(MessageStatus.SENT)
                            .direction(MessageDirection.OUTBOUND)
                            .campaignId(campaign.getId())
                            .providerName(provider.getProviderName())
                            .build();

                    smsMessage = messageRepository.save(smsMessage);

                    try {
                        String providerMsgId = provider.sendMessage(
                                campaign.getFromNumber(),
                                member.getPhoneNumber(),
                                messageBody,
                                1,
                                "GSM7");
                        smsMessage.setProviderMessageId(providerMsgId);
                        smsMessage.setSentAt(Instant.now());
                        messageRepository.save(smsMessage);

                        member.setStatus(MessageStatus.SENT);
                        member.setMessageId(smsMessage.getId());
                        member.setSentAt(Instant.now());
                        sentCount.incrementAndGet();
                    } catch (Exception e) {
                        smsMessage.setStatus(MessageStatus.FAILED);
                        smsMessage.setStatusReason(e.getMessage());
                        messageRepository.save(smsMessage);

                        member.setStatus(MessageStatus.FAILED);
                        member.setErrorCode(e.getMessage());
                        failedCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    log.error("Campaign member {} failed: {}", member.getId(), e.getMessage());
                    member.setStatus(MessageStatus.FAILED);
                    member.setErrorCode(e.getMessage());
                    failedCount.incrementAndGet();
                }
            }

            try {
                Thread.sleep(1000L / campaign.getMaxMessagesPerSecond());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        campaign.setSentCount(campaign.getSentCount() + sentCount.get());
        campaign.setFailedCount(campaign.getFailedCount() + failedCount.get());

        if (campaign.getStatus() == SmsCampaign.CampaignStatus.RUNNING) {
            campaign.setStatus(SmsCampaign.CampaignStatus.COMPLETED);
        }
        campaignRepository.save(campaign);

        log.info("Campaign {} completed: sent {}, failed {}", campaign.getId(), sentCount.get(), failedCount.get());
    }

    private String resolveCampaignBody(SmsCampaign campaign) {
        if (campaign.getTemplateId() != null) {
            return templateRepository.findById(campaign.getTemplateId())
                    .map(SmsTemplate::getBody)
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + campaign.getTemplateId()));
        }
        return "";
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseTemplateVars(String vars) {
        if (vars == null || vars.isBlank()) {
            return Map.of();
        }
        Map<String, String> result = new HashMap<>();
        String cleaned = vars.replace("{", "").replace("}", "");
        String[] pairs = cleaned.split(", ");
        for (String pair : pairs) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                result.put(kv[0].trim(), kv[1].trim());
            }
        }
        return result;
    }
}
