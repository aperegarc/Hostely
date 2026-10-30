package com.platform.distributors.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorStatus;
import com.platform.distributors.LeadTime;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public record DistributorResponse(
        UUID id,
        String companyName,
        String taxId,
        String contactName,
        String phone,
        String email,
        String address,
        String city,
        String province,
        String commercialDescription,
        boolean acceptingOpportunities,
        boolean catalogPdfPublic,
        boolean catalogAvailable,
        String catalogOriginalName,
        DistributorStatus status,
        List<CatalogItemResponse> categories,
        List<CatalogItemResponse> establishmentTypes,
        List<DayOfWeek> deliveryDays,
        Integer minOrderEuros,
        LeadTime leadTime
) {
    public static DistributorResponse from(Distributor distributor) {
        return new DistributorResponse(
                distributor.getId(),
                distributor.getCompanyName(),
                distributor.getTaxId(),
                distributor.getContactName(),
                distributor.getPhone(),
                distributor.getEmail(),
                distributor.getAddress(),
                distributor.getCity(),
                distributor.getProvince(),
                distributor.getCommercialDescription(),
                distributor.isAcceptingOpportunities(),
                distributor.isCatalogPdfPublic(),
                distributor.hasCatalogPdf(),
                distributor.getCatalogPdfOriginalName(),
                distributor.getStatus(),
                distributor.getCategories().stream().map(CatalogItemResponse::from).toList(),
                distributor.getEstablishmentTypes().stream().map(CatalogItemResponse::from).toList(),
                distributor.getDeliveryDays(),
                distributor.getMinOrderEuros(),
                distributor.getLeadTime()
        );
    }
}
