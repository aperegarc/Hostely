package com.platform.leads.dto;

import com.platform.hostelries.Hostelry;

public record HostelryContactResponse(
        String tradeName,
        String contactName,
        String phone,
        String email,
        String address,
        String city,
        String province
) {
    public static HostelryContactResponse from(Hostelry hostelry) {
        return new HostelryContactResponse(
                hostelry.getTradeName(),
                hostelry.getContactName(),
                hostelry.getPhone(),
                hostelry.getEmail(),
                hostelry.getAddress(),
                hostelry.getCity(),
                hostelry.getProvince()
        );
    }
}
