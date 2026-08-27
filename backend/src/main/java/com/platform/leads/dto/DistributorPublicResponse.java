package com.platform.leads.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.Product;
import com.platform.distributors.dto.ProductResponse;
import com.platform.ratings.dto.RatingSummaryResponse;

import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DistributorPublicResponse(
        UUID id,
        String companyName,
        String commercialDescription,
        String city,
        String province,
        List<CatalogItemResponse> categories,
        List<CatalogItemResponse> establishmentTypes,
        List<String> coverageAreaNames,
        List<ProductResponse> products,
        boolean catalogPdfPublic,
        boolean catalogAvailable,
        String catalogOriginalName,
        RatingSummaryResponse rating,
        String contactName,
        String phone,
        String email
) {
    public static DistributorPublicResponse shopWindow(
            Distributor distributor,
            List<String> coverageAreaNames,
            List<Product> products,
            boolean revealContact,
            RatingSummaryResponse rating
    ) {
        boolean catalogVisible = distributor.hasCatalogPdf()
                && (distributor.isCatalogPdfPublic() || revealContact);
        return new DistributorPublicResponse(
                distributor.getId(),
                distributor.getCompanyName(),
                distributor.getCommercialDescription(),
                distributor.getCity(),
                distributor.getProvince(),
                distributor.getCategories().stream().map(CatalogItemResponse::from).toList(),
                distributor.getEstablishmentTypes().stream().map(CatalogItemResponse::from).toList(),
                coverageAreaNames,
                products.stream().filter(Product::isActive).map(ProductResponse::from).toList(),
                distributor.isCatalogPdfPublic(),
                catalogVisible,
                catalogVisible ? distributor.getCatalogPdfOriginalName() : null,
                rating == null ? RatingSummaryResponse.empty() : rating,
                revealContact ? distributor.getContactName() : null,
                revealContact ? distributor.getPhone() : null,
                revealContact ? distributor.getEmail() : null
        );
    }
}
