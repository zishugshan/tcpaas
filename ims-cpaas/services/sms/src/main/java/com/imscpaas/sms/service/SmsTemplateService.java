package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.*;
import com.imscpaas.sms.mapper.SmsMapper;
import com.imscpaas.sms.model.SmsTemplate;
import com.imscpaas.sms.repository.SmsTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SmsTemplateService {

    private final SmsTemplateRepository templateRepository;
    private final SmsMapper smsMapper;

    @Transactional
    public TemplateResponse createTemplate(CreateTemplateRequest request, String tenantId, String organizationId) {
        if (templateRepository.existsByTenantIdAndName(tenantId, request.getName())) {
            throw new IllegalArgumentException("Template with name '" + request.getName() + "' already exists");
        }

        SmsTemplate template = smsMapper.toTemplate(request);
        template.setTenantId(tenantId);
        template.setOrganizationId(organizationId);
        template = templateRepository.save(template);

        return smsMapper.toTemplateResponse(template);
    }

    @Transactional(readOnly = true)
    public TemplateResponse getTemplate(UUID id, String tenantId) {
        SmsTemplate template = templateRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));
        return smsMapper.toTemplateResponse(template);
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> getActiveTemplates(String tenantId) {
        return templateRepository.findByTenantIdAndIsActiveTrue(tenantId)
                .stream()
                .map(smsMapper::toTemplateResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TemplateResponse> getTemplates(String tenantId, String organizationId,
                                                int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ?
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<SmsTemplate> templates;
        if (organizationId != null) {
            templates = templateRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            templates = templateRepository.findByTenantId(tenantId, pageable);
        }

        return templates.map(smsMapper::toTemplateResponse);
    }

    @Transactional
    public TemplateResponse updateTemplate(UUID id, UpdateTemplateRequest request, String tenantId) {
        SmsTemplate template = templateRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));

        smsMapper.updateTemplateFromRequest(request, template);
        template = templateRepository.save(template);

        return smsMapper.toTemplateResponse(template);
    }

    @Transactional
    public void deleteTemplate(UUID id, String tenantId) {
        SmsTemplate template = templateRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));
        templateRepository.delete(template);
    }

    @Transactional(readOnly = true)
    public SmsTemplate getTemplateEntity(UUID id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));
    }
}
