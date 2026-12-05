package com.example.E_commerce.dto.requests;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class OrderRequest {

    @NotNull
    private Long customerId;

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

    private List<@Valid OrderItemLineRequest> items;
}
