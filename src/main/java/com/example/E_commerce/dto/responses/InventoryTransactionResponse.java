package com.example.E_commerce.dto.responses;

import java.time.LocalDateTime;

import com.example.E_commerce.models.InventoryReason;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransactionResponse {

    private Long id;
    private Long variantId;
    private Integer changeQty;
    private InventoryReason reason;
    private Long orderId;
    private Long createdBy;
    private String note;
    private LocalDateTime createdAt;
}
