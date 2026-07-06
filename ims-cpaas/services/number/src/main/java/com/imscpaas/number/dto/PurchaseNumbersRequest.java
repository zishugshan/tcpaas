package com.imscpaas.number.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseNumbersRequest {
    @NotEmpty
    private List<@Size(min = 4, max = 20) String> phoneNumbers;

    @Size(max = 100)
    private String notes;

    private String billingGroup;
}
