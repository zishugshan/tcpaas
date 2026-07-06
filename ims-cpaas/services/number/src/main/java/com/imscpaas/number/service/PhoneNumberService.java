package com.imscpaas.number.service;

import com.imscpaas.number.dto.*;
import com.imscpaas.number.exception.NumberNotAvailableException;
import com.imscpaas.number.exception.NumberNotFoundException;
import com.imscpaas.number.mapper.NumberMapper;
import com.imscpaas.number.model.*;
import com.imscpaas.number.repository.NumberOrderRepository;
import com.imscpaas.number.repository.NumberReservationRepository;
import com.imscpaas.number.repository.PhoneNumberRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PhoneNumberService {

    private static final Logger log = LoggerFactory.getLogger(PhoneNumberService.class);

    private final PhoneNumberRepository phoneNumberRepository;
    private final NumberOrderRepository numberOrderRepository;
    private final NumberReservationRepository numberReservationRepository;
    private final NumberMapper numberMapper;

    @Transactional(readOnly = true)
    public PhoneNumberSearchResponse searchNumbers(SearchNumbersRequest request, String tenantId, String organizationId) {
        Specification<PhoneNumber> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), NumberStatus.AVAILABLE));
            if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
                predicates.add(cb.like(root.get("phoneNumber"), "%" + request.getPhoneNumber() + "%"));
            }
            if (request.getCountryCode() != null && !request.getCountryCode().isBlank()) {
                predicates.add(cb.equal(root.get("countryCode"), request.getCountryCode()));
            }
            if (request.getRegion() != null && !request.getRegion().isBlank()) {
                predicates.add(cb.equal(root.get("region"), request.getRegion()));
            }
            if (request.getLocality() != null && !request.getLocality().isBlank()) {
                predicates.add(cb.equal(root.get("locality"), request.getLocality()));
            }
            if (request.getNumberType() != null && !request.getNumberType().isBlank()) {
                predicates.add(cb.equal(root.get("numberType"), request.getNumberType()));
            }
            if (request.getTollFree() != null) {
                predicates.add(cb.equal(root.get("tollFree"), request.getTollFree()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PhoneNumber> page = phoneNumberRepository.findAll(spec, pageable);

        List<PhoneNumberResponse> numbers = page.getContent().stream()
            .map(numberMapper::toPhoneNumberResponse)
            .collect(Collectors.toList());

        return PhoneNumberSearchResponse.builder()
            .numbers(numbers)
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .first(page.isFirst())
            .last(page.isLast())
            .build();
    }

    @Transactional(readOnly = true)
    public PhoneNumberResponse getNumber(UUID id, String tenantId) {
        PhoneNumber number = phoneNumberRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new NumberNotFoundException("id", id.toString()));
        return numberMapper.toPhoneNumberResponse(number);
    }

    @Transactional(readOnly = true)
    public PhoneNumberResponse getNumberByPhoneNumber(String phoneNumber, String tenantId) {
        PhoneNumber number = phoneNumberRepository.findByPhoneNumberAndTenantId(phoneNumber, tenantId)
            .orElseThrow(() -> new NumberNotFoundException(phoneNumber));
        return numberMapper.toPhoneNumberResponse(number);
    }

    @Transactional(readOnly = true)
    public List<PhoneNumberResponse> listNumbers(String tenantId, String organizationId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PhoneNumber> result;
        if (organizationId != null) {
            result = phoneNumberRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            result = phoneNumberRepository.findByTenantId(tenantId, pageable);
        }
        return result.getContent().stream()
            .map(numberMapper::toPhoneNumberResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse purchaseNumbers(PurchaseNumbersRequest request, String tenantId, String organizationId, String userId) {
        List<String> numbersToPurchase = request.getPhoneNumbers();
        String orderRef = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        List<PhoneNumber> phoneNumbers = new ArrayList<>();

        for (String num : numbersToPurchase) {
            Optional<PhoneNumber> existing = phoneNumberRepository.findByPhoneNumberAndStatus(num, NumberStatus.AVAILABLE);
            if (existing.isPresent()) {
                PhoneNumber pn = existing.get();
                pn.setTenantId(tenantId);
                pn.setOrganizationId(organizationId);
                pn.setStatus(NumberStatus.ACTIVE);
                pn.setActivationDate(Instant.now());
                if (pn.getSmsEnabled() == null) pn.setSmsEnabled(true);
                if (pn.getVoiceEnabled() == null) pn.setVoiceEnabled(true);
                if (pn.getAutoRenew() == null) pn.setAutoRenew(true);
                if (pn.getMonthlyPrice() == null) pn.setMonthlyPrice(BigDecimal.ZERO);
                if (pn.getCurrency() == null) pn.setCurrency("USD");
                phoneNumbers.add(phoneNumberRepository.save(pn));
            } else if (!phoneNumberRepository.existsByPhoneNumber(num)) {
                PhoneNumber pn = PhoneNumber.builder()
                    .tenantId(tenantId)
                    .organizationId(organizationId)
                    .phoneNumber(num)
                    .status(NumberStatus.ACTIVE)
                    .monthlyPrice(BigDecimal.ZERO)
                    .setupPrice(BigDecimal.ZERO)
                    .currency("USD")
                    .autoRenew(true)
                    .smsEnabled(true)
                    .voiceEnabled(true)
                    .mmsEnabled(false)
                    .tollFree(false)
                    .activationDate(Instant.now())
                    .build();
                pn.getCapabilities().add(NumberCapability.VOICE);
                pn.getCapabilities().add(NumberCapability.SMS);
                phoneNumbers.add(phoneNumberRepository.save(pn));
            } else {
                throw new NumberNotAvailableException(num);
            }
        }

        NumberOrder order = NumberOrder.builder()
            .tenantId(tenantId)
            .organizationId(organizationId)
            .orderReference(orderRef)
            .status(OrderStatus.COMPLETED)
            .quantity(numbersToPurchase.size())
            .successCount(numbersToPurchase.size())
            .failureCount(0)
            .totalCost(BigDecimal.ZERO)
            .currency("USD")
            .phoneNumbers(new ArrayList<>(numbersToPurchase))
            .notes(request.getNotes())
            .createdBy(userId)
            .completedAt(Instant.now())
            .build();

        if (request.getBillingGroup() != null) {
            phoneNumbers.forEach(pn -> {
                pn.setBillingGroup(request.getBillingGroup());
                phoneNumberRepository.save(pn);
            });
        }

        NumberOrder saved = numberOrderRepository.save(order);
        return numberMapper.toOrderResponse(saved);
    }

    @Transactional
    public PhoneNumberResponse updateNumber(UUID id, UpdatePhoneNumberRequest request, String tenantId) {
        PhoneNumber number = phoneNumberRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new NumberNotFoundException("id", id.toString()));

        if (request.getBillingGroup() != null) number.setBillingGroup(request.getBillingGroup());
        if (request.getAutoRenew() != null) number.setAutoRenew(request.getAutoRenew());
        if (request.getSmsEnabled() != null) number.setSmsEnabled(request.getSmsEnabled());
        if (request.getVoiceEnabled() != null) number.setVoiceEnabled(request.getVoiceEnabled());
        if (request.getMmsEnabled() != null) number.setMmsEnabled(request.getMmsEnabled());
        if (request.getNotes() != null) number.setNotes(request.getNotes());
        if (request.getCapabilities() != null) {
            Set<NumberCapability> caps = request.getCapabilities().stream()
                .map(NumberCapability::valueOf)
                .collect(Collectors.toSet());
            number.setCapabilities(caps);
        }

        PhoneNumber saved = phoneNumberRepository.save(number);
        return numberMapper.toPhoneNumberResponse(saved);
    }

    @Transactional
    public void releaseNumber(UUID id, String tenantId) {
        PhoneNumber number = phoneNumberRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new NumberNotFoundException("id", id.toString()));
        number.setStatus(NumberStatus.RELEASED);
        phoneNumberRepository.save(number);
    }

    @Transactional
    public void deleteNumber(UUID id, String tenantId) {
        PhoneNumber number = phoneNumberRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new NumberNotFoundException("id", id.toString()));
        phoneNumberRepository.delete(number);
    }

    public void reserveNumber(String phoneNumber, String tenantId, String organizationId, String userId) {
        if (phoneNumberRepository.existsByPhoneNumber(phoneNumber)) {
            throw new NumberNotAvailableException(phoneNumber);
        }
        NumberReservation reservation = NumberReservation.builder()
            .tenantId(tenantId)
            .organizationId(organizationId)
            .phoneNumber(phoneNumber)
            .status("ACTIVE")
            .expiresAt(Instant.now().plusSeconds(300))
            .reservedBy(userId)
            .build();
        numberReservationRepository.save(reservation);
    }

    @Transactional
    public void releaseReservation(String phoneNumber, String tenantId) {
        numberReservationRepository.deleteByPhoneNumberAndTenantId(phoneNumber, tenantId);
    }

    @Transactional
    public void cleanupExpiredReservations() {
        int deleted = numberReservationRepository.deleteExpiredReservations(Instant.now());
        if (deleted > 0) {
            log.info("Cleaned up {} expired number reservations", deleted);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getNumberStats(String tenantId) {
        Map<String, Long> stats = new HashMap<>();
        for (NumberStatus status : NumberStatus.values()) {
            stats.put(status.name().toLowerCase(), phoneNumberRepository.countByTenantIdAndStatus(tenantId, status));
        }
        return stats;
    }
}
