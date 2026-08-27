package com.platform.admin.dto;

import com.platform.needs.Need;
import com.platform.needs.NeedStatus;

import java.util.UUID;

public record AdminNeedResponse(
        UUID id,
        String title,
        String categoryName,
        NeedStatus status,
        UUID hostelryId,
        String hostelryName,
        String city,
        String hosteleroEmail
) {
    public static AdminNeedResponse from(Need need) {
        var hostelry = need.getHostelry();
        String title = need.getTitle() == null || need.getTitle().isBlank()
                ? need.getCategory().getName()
                : need.getTitle();
        return new AdminNeedResponse(
                need.getId(),
                title,
                need.getCategory().getName(),
                need.getStatus(),
                hostelry.getId(),
                hostelry.getTradeName(),
                hostelry.getCity(),
                hostelry.getUser().getEmail()
        );
    }
}
