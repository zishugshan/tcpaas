package com.imscpaas.number.service;

import com.imscpaas.number.dto.PortInRequest;
import com.imscpaas.number.dto.PortResponse;
import com.imscpaas.number.exception.NumberAlreadyInUseException;
import com.imscpaas.number.exception.NumberNotFoundException;
import com.imscpaas.number.mapper.NumberMapper;
import com.imscpaas.number.model.NumberPort;
import com.imscpaas.number.model.NumberStatus;
import com.imscpaas.number.model.PortStatus;
import com.imscpaas.number.repository.NumberPortRepository;
import com.imscpaas.number.repository.PhoneNumberRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortService {

    private final NumberPortRepository portRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final NumberMapper numberMapper;

    @Transactional
    public PortResponse createPortIn(PortInRequest request, String tenantId, String organizationId, String userId) {
        portRepository.findByPhoneNumber(request.getPhoneNumber()).ifPresent(p -> {
            throw new NumberAlreadyInUseException(request.getPhoneNumber());
        });

        NumberPort port = NumberPort.builder()
            .tenantId(tenantId)
            .organizationId(organizationId)
            .phoneNumber(request.getPhoneNumber())
            .portType("IN")
            .portStatus(PortStatus.PENDING)
            .losingCarrier(request.getLosingCarrier())
            .accountNumber(request.getAccountNumber())
            .pin(request.getPin())
            .authorizedName(request.getAuthorizedName())
            .serviceAddress(request.getServiceAddress())
            .btl(request.getBtl())
            .requestedPortDate(request.getRequestedPortDate())
            .notes(request.getNotes())
            .createdBy(userId)
            .build();

        NumberPort saved = portRepository.save(port);
        return numberMapper.toPortResponse(saved);
    }

    @Transactional
    public PortResponse createPortOut(String phoneNumber, String tenantId, String organizationId, String userId) {
        portRepository.findByPhoneNumber(phoneNumber).ifPresent(p -> {
            throw new NumberAlreadyInUseException(phoneNumber);
        });

        NumberPort port = NumberPort.builder()
            .tenantId(tenantId)
            .organizationId(organizationId)
            .phoneNumber(phoneNumber)
            .portType("OUT")
            .portStatus(PortStatus.PENDING)
            .gainingCarrier("EXTERNAL")
            .createdBy(userId)
            .build();

        NumberPort saved = portRepository.save(port);
        return numberMapper.toPortResponse(saved);
    }

    @Transactional(readOnly = true)
    public PortResponse getPort(UUID id) {
        return portRepository.findById(id)
            .map(numberMapper::toPortResponse)
            .orElseThrow(() -> new NumberNotFoundException("id", id.toString()));
    }

    @Transactional(readOnly = true)
    public List<PortResponse> listPorts(String tenantId, String organizationId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NumberPort> result;
        if (organizationId != null) {
            result = portRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            result = portRepository.findByTenantId(tenantId, pageable);
        }
        return result.getContent().stream()
            .map(numberMapper::toPortResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public PortResponse updatePortStatus(UUID id, PortStatus status, String rejectionReason) {
        NumberPort port = portRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Port request not found: " + id));

        PortStatus oldStatus = port.getPortStatus();
        port.setPortStatus(status);

        if (rejectionReason != null) {
            port.setRejectionReason(rejectionReason);
        }

        if (status == PortStatus.COMPLETED && oldStatus != PortStatus.COMPLETED) {
            phoneNumberRepository.findByPhoneNumber(port.getPhoneNumber()).ifPresentOrElse(pn -> {
                pn.setStatus(NumberStatus.PORTED_IN);
                phoneNumberRepository.save(pn);
            }, () -> {
                com.imscpaas.number.model.PhoneNumber newPn = com.imscpaas.number.model.PhoneNumber.builder()
                    .tenantId(port.getTenantId())
                    .organizationId(port.getOrganizationId())
                    .phoneNumber(port.getPhoneNumber())
                    .status(NumberStatus.PORTED_IN)
                    .carrier(port.getLosingCarrier())
                    .build();
                phoneNumberRepository.save(newPn);
            });
        }

        if (status == PortStatus.COMPLETED && "OUT".equals(port.getPortType())) {
            phoneNumberRepository.findByPhoneNumber(port.getPhoneNumber()).ifPresent(pn -> {
                pn.setStatus(NumberStatus.PORTED_OUT);
                phoneNumberRepository.save(pn);
            });
        }

        NumberPort saved = portRepository.save(port);
        return numberMapper.toPortResponse(saved);
    }
}
