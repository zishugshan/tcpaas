package com.imscpaas.number.controller;

import com.imscpaas.number.dto.*;
import com.imscpaas.number.service.OrderService;
import com.imscpaas.number.service.PhoneNumberService;
import com.imscpaas.number.service.PortService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/numbers")
@RequiredArgsConstructor
@Tag(name = "Number Management", description = "Phone number lifecycle management API")
public class NumberController {

    private final PhoneNumberService phoneNumberService;
    private final OrderService orderService;
    private final PortService portService;

    @PostMapping("/search")
    @Operation(summary = "Search phone numbers", description = "Search available phone numbers by criteria")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Search results returned"),
        @ApiResponse(responseCode = "400", description = "Invalid search parameters")
    })
    public ResponseEntity<PhoneNumberSearchResponse> searchNumbers(
            @Valid @RequestBody SearchNumbersRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId) {
        return ResponseEntity.ok(phoneNumberService.searchNumbers(request, tenantId, organizationId));
    }

    @GetMapping
    @Operation(summary = "List phone numbers", description = "Get paginated list of provisioned phone numbers")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "List of phone numbers")
    })
    public ResponseEntity<List<PhoneNumberResponse>> listNumbers(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(phoneNumberService.listNumbers(tenantId, organizationId, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get phone number", description = "Get details of a specific phone number")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Phone number details"),
        @ApiResponse(responseCode = "404", description = "Phone number not found")
    })
    public ResponseEntity<PhoneNumberResponse> getNumber(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        return ResponseEntity.ok(phoneNumberService.getNumber(id, tenantId));
    }

    @GetMapping("/by-number/{phoneNumber}")
    @Operation(summary = "Get phone number by E.164", description = "Get details by phone number string")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Phone number details"),
        @ApiResponse(responseCode = "404", description = "Phone number not found")
    })
    public ResponseEntity<PhoneNumberResponse> getNumberByPhoneNumber(
            @PathVariable String phoneNumber,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        return ResponseEntity.ok(phoneNumberService.getNumberByPhoneNumber(phoneNumber, tenantId));
    }

    @PostMapping("/purchase")
    @Operation(summary = "Purchase numbers", description = "Purchase one or more phone numbers")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Numbers purchased and order created"),
        @ApiResponse(responseCode = "409", description = "One or more numbers are not available")
    })
    public ResponseEntity<OrderResponse> purchaseNumbers(
            @Valid @RequestBody PurchaseNumbersRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        OrderResponse response = phoneNumberService.purchaseNumbers(request, tenantId, organizationId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update phone number", description = "Update configuration of a phone number")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Phone number updated"),
        @ApiResponse(responseCode = "404", description = "Phone number not found")
    })
    public ResponseEntity<PhoneNumberResponse> updateNumber(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePhoneNumberRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        return ResponseEntity.ok(phoneNumberService.updateNumber(id, request, tenantId));
    }

    @PostMapping("/{id}/release")
    @Operation(summary = "Release phone number", description = "Release a phone number back to the pool")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Phone number released"),
        @ApiResponse(responseCode = "404", description = "Phone number not found")
    })
    public ResponseEntity<Void> releaseNumber(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        phoneNumberService.releaseNumber(id, tenantId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete phone number", description = "Permanently delete a phone number record")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Phone number deleted"),
        @ApiResponse(responseCode = "404", description = "Phone number not found")
    })
    public ResponseEntity<Void> deleteNumber(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        phoneNumberService.deleteNumber(id, tenantId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Get number statistics", description = "Get phone number counts by status")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statistics returned")
    })
    public ResponseEntity<Map<String, Long>> getStats(
            @RequestHeader("X-Tenant-Id") String tenantId) {
        return ResponseEntity.ok(phoneNumberService.getNumberStats(tenantId));
    }

    @PostMapping("/reserve")
    @Operation(summary = "Reserve a phone number", description = "Temporarily reserve a phone number for 5 minutes")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Number reserved"),
        @ApiResponse(responseCode = "409", description = "Number not available")
    })
    public ResponseEntity<Void> reserveNumber(
            @Valid @RequestBody ReserveNumberRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        phoneNumberService.reserveNumber(request.getPhoneNumber(), tenantId, organizationId, userId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/reserve/{phoneNumber}")
    @Operation(summary = "Release reservation", description = "Release a reserved phone number")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Reservation released")
    })
    public ResponseEntity<Void> releaseReservation(
            @PathVariable String phoneNumber,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        phoneNumberService.releaseReservation(phoneNumber, tenantId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/orders")
    @Operation(summary = "List orders", description = "Get paginated list of number purchase orders")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "List of orders")
    })
    public ResponseEntity<List<OrderResponse>> listOrders(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.listOrders(tenantId, organizationId, page, size));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Get order", description = "Get details of a specific order")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order details"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id) {
        OrderResponse response = orderService.getOrder(id);
        return response != null ? ResponseEntity.ok(response) : ResponseEntity.notFound().build();
    }

    @GetMapping("/orders/by-reference/{orderReference}")
    @Operation(summary = "Get order by reference", description = "Get order details by order reference number")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order details"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> getOrderByReference(@PathVariable String orderReference) {
        OrderResponse response = orderService.getOrderByReference(orderReference);
        return response != null ? ResponseEntity.ok(response) : ResponseEntity.notFound().build();
    }

    @PostMapping("/ports/in")
    @Operation(summary = "Create port-in request", description = "Submit a number port-in request from another carrier")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Port-in request created"),
        @ApiResponse(responseCode = "409", description = "Number already has a port request")
    })
    public ResponseEntity<PortResponse> createPortIn(
            @Valid @RequestBody PortInRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        PortResponse response = portService.createPortIn(request, tenantId, organizationId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/ports/out/{phoneNumber}")
    @Operation(summary = "Create port-out request", description = "Submit a number port-out request to another carrier")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Port-out request created"),
        @ApiResponse(responseCode = "409", description = "Number already has a port request")
    })
    public ResponseEntity<PortResponse> createPortOut(
            @PathVariable String phoneNumber,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        PortResponse response = portService.createPortOut(phoneNumber, tenantId, organizationId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/ports")
    @Operation(summary = "List port requests", description = "Get paginated list of number port requests")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "List of port requests")
    })
    public ResponseEntity<List<PortResponse>> listPorts(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-Organization-Id", required = false) String organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(portService.listPorts(tenantId, organizationId, page, size));
    }

    @GetMapping("/ports/{id}")
    @Operation(summary = "Get port request", description = "Get details of a specific port request")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Port request details"),
        @ApiResponse(responseCode = "404", description = "Port request not found")
    })
    public ResponseEntity<PortResponse> getPort(@PathVariable UUID id) {
        return ResponseEntity.ok(portService.getPort(id));
    }
}
