package com.platform.leads.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.LeadTime;
import com.platform.distributors.Product;
import com.platform.distributors.dto.ProductResponse;
import com.platform.ratings.dto.RatingSummaryResponse;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * What a hostelero sees of a distributor. Until the connection is accepted the distributor is
 * anonymous: no company name, contact or catalogue PDF, only what it offers and how it delivers.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DistributorPublicResponse(
        UUID id,
        String companyName,
        String alias,
        String commercialDescription,
        String city,
        String province,
        List<CatalogItemResponse> categories,
        List<CatalogItemResponse> establishmentTypes,
        List<String> coverageAreaNames,
        List<ProductResponse> products,
        List<DayOfWeek> deliveryDays,
        Integer minOrderEuros,
        LeadTime leadTime,
        boolean catalogPdfPublic,
        boolean catalogAvailable,
        String catalogOriginalName,
        RatingSummaryResponse rating,
        String contactName,
        String phone,
        String email
) {
    static final String HIDDEN_NAME = "[nombre oculto]";

    public static DistributorPublicResponse shopWindow(
            Distributor distributor,
            List<String> coverageAreaNames,
            List<Product> products,
            boolean revealContact,
            RatingSummaryResponse rating
    ) {
        boolean catalogVisible = revealContact && distributor.hasCatalogPdf();
        return new DistributorPublicResponse(
                distributor.getId(),
                revealContact ? distributor.getCompanyName() : null,
                alias(distributor),
                revealContact
                        ? distributor.getCommercialDescription()
                        : hideName(distributor.getCommercialDescription(), distributor.getCompanyName()),
                distributor.getCity(),
                distributor.getProvince(),
                distributor.getCategories().stream().map(CatalogItemResponse::from).toList(),
                distributor.getEstablishmentTypes().stream().map(CatalogItemResponse::from).toList(),
                coverageAreaNames.stream()
                        .map(zone -> revealContact ? zone : hideName(zone, distributor.getCompanyName()))
                        .toList(),
                products.stream().filter(Product::isActive).map(ProductResponse::from).toList(),
                distributor.getDeliveryDays(),
                distributor.getMinOrderEuros(),
                distributor.getLeadTime(),
                false,
                catalogVisible,
                catalogVisible ? distributor.getCatalogPdfOriginalName() : null,
                rating == null ? RatingSummaryResponse.empty() : rating,
                revealContact ? distributor.getContactName() : null,
                revealContact ? distributor.getPhone() : null,
                revealContact ? distributor.getEmail() : null
        );
    }

    /** "Distribuidor de Bebidas · Vigo": enough to tell offers apart, not to identify the company. */
    public static String alias(Distributor distributor) {
        String category = distributor.getCategories().stream()
                .map(item -> item.getName())
                .sorted()
                .findFirst()
                .orElse("hostelería");
        String extra = distributor.getCategories().size() > 1
                ? " y " + (distributor.getCategories().size() - 1) + " más"
                : "";
        String place = distributor.getCity() == null ? "" : " · " + distributor.getCity();
        return "Distribuidor de " + category.toLowerCase(Locale.ROOT) + extra + place;
    }

    /** Removes the company name (and its distinctive words) from free text written by the distributor. */
    public static String hideName(String text, String companyName) {
        if (text == null || companyName == null || companyName.isBlank()) {
            return text;
        }
        String hidden = text.replaceAll("(?i)" + Pattern.quote(companyName.trim()), HIDDEN_NAME);
        for (String word : companyName.trim().split("[\\s,.]+")) {
            if (word.length() >= 5 && !GENERIC_WORDS.contains(word.toLowerCase(Locale.ROOT))) {
                hidden = hidden.replaceAll("(?iU)\\b" + Pattern.quote(word) + "\\b", HIDDEN_NAME);
            }
        }
        return hidden;
    }

    private static final java.util.Set<String> GENERIC_WORDS = java.util.Set.of(
            "distribuciones", "distribucion", "distribución", "distribuidora", "bebidas", "galicia",
            "comercial", "suministros", "hostelería", "hosteleria", "alimentación", "alimentacion",
            "frescos", "congelados", "limpieza", "higiene", "productos", "cafés", "cafes"
    );
}
