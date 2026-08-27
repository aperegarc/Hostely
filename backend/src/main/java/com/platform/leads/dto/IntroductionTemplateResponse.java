package com.platform.leads.dto;

import com.platform.leads.CatalogSource;

public record IntroductionTemplateResponse(
        String subject,
        String body,
        boolean usingDefaultSubject,
        boolean usingDefaultBody,
        boolean catalogAvailable,
        String catalogOriginalName,
        CatalogSource defaultCatalogSource
) {
}
