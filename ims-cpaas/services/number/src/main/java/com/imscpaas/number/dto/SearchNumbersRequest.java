package com.imscpaas.number.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchNumbersRequest {
    @Size(max = 20)
    private String phoneNumber;

    @Size(max = 10)
    private String countryCode;

    @Size(max = 10)
    private String region;

    @Size(max = 10)
    private String locality;

    @Size(max = 50)
    private String numberType;

    private Set<String> capabilities;

    private Boolean tollFree;

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;
}
