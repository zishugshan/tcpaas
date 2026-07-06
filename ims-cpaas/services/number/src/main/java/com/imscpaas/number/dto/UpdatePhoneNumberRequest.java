package com.imscpaas.number.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePhoneNumberRequest {
    private String billingGroup;
    private Boolean autoRenew;
    private Boolean smsEnabled;
    private Boolean voiceEnabled;
    private Boolean mmsEnabled;
    private Set<String> capabilities;
    private String notes;
}
