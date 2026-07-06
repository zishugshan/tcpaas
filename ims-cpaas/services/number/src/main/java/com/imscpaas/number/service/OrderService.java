package com.imscpaas.number.service;

import com.imscpaas.number.dto.OrderResponse;
import com.imscpaas.number.mapper.NumberMapper;
import com.imscpaas.number.repository.NumberOrderRepository;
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
public class OrderService {

    private final NumberOrderRepository orderRepository;
    private final NumberMapper numberMapper;

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id) {
        return orderRepository.findById(id)
            .map(numberMapper::toOrderResponse)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByReference(String orderReference) {
        return orderRepository.findByOrderReference(orderReference)
            .map(numberMapper::toOrderResponse)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(String tenantId, String organizationId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<com.imscpaas.number.model.NumberOrder> result;
        if (organizationId != null) {
            result = orderRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            result = orderRepository.findByTenantId(tenantId, pageable);
        }
        return result.getContent().stream()
            .map(numberMapper::toOrderResponse)
            .collect(Collectors.toList());
    }
}
