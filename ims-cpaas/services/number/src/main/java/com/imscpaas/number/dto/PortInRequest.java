package com.imscpaas.number.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortInRequest {
    @NotBlank
    private String phoneNumber;

    @NotBlank
    private String losingCarrier;

    @NotBlank
    private String accountNumber;

    @NotBlank
    private String authorizedName;

    private String serviceAddress;
    private String pin;
    private String btl;
    private LocalDate requestedPortDate;
    private String notes;
}
