package com.platform.leads.dto;

import jakarta.validation.constraints.Size;

public record SaveIntroductionTemplateRequest(
        @Size(max = 200) String subject,
        @Size(max = 8000) String body
) {
}
