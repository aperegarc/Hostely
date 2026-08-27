package com.platform.hostelries.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryStatus;

import java.util.List;
import java.util.UUID;

public record HostelryResponse(
        UUID id,
        String tradeName,
        String legalName,
        String taxId,
        CatalogItemResponse establishmentType,
        double latitude,
        double longitude,
        String address,
        String city,
        String province,
        String contactName,
        String phone,
        String email,
        HostelryStatus status,
        String bio,
        boolean hasAvatar,
        boolean hasCover,
        List<UUID> photoIds
) {
    public static HostelryResponse from(Hostelry hostelry, List<UUID> photoIds) {
        return new HostelryResponse(
                hostelry.getId(),
                hostelry.getTradeName(),
                hostelry.getLegalName(),
                hostelry.getTaxId(),
                CatalogItemResponse.from(hostelry.getEstablishmentType()),
                hostelry.getLocation().getY(),
                hostelry.getLocation().getX(),
                hostelry.getAddress(),
                hostelry.getCity(),
                hostelry.getProvince(),
                hostelry.getContactName(),
                hostelry.getPhone(),
                hostelry.getEmail(),
                hostelry.getStatus(),
                hostelry.getBio(),
                hostelry.hasAvatar(),
                hostelry.hasCover(),
                photoIds
        );
    }

    public static HostelryResponse from(Hostelry hostelry) {
        return from(hostelry, List.of());
    }
}
