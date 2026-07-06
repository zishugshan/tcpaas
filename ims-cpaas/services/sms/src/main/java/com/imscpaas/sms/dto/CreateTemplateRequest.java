package com.imscpaas.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTemplateRequest {

    @NotBlank(message = "Template name is required")
    @Size(max = 100)
    private String name;

    @NotBlank(message = "Template body is required")
    @Size(max = 5000)
    private String body;

    @Size(max = 500)
    private String description;

    @Size(max = 50)
    private String category;

    private String dlrUrl;

    private String fromNumberOverride;
}
