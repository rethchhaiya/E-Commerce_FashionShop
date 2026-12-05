package com.example.E_commerce.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CartConversionRequest {

    private Long shippingAddressId;

    @NotBlank
    @Size(max = 255)
    private String shippingRecipientName;

    @NotBlank
    @Size(max = 20)
    private String shippingPhone;

    @NotBlank
    @Size(max = 255)
    private String shippingAddressLine;

    @NotBlank
    @Size(max = 100)
    private String shippingCity;

    @NotBlank
    @Size(max = 100)
    private String shippingProvince;
}
