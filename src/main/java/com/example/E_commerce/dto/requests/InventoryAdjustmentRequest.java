package com.example.E_commerce.dto.requests;

import com.example.E_commerce.models.InventoryReason;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InventoryAdjustmentRequest {

    @NotNull
    private Long variantId;

    @NotNull
    private Integer changeQty;

    @NotNull
    private InventoryReason reason;

    @Size(max = 255)
    private String note;
}
