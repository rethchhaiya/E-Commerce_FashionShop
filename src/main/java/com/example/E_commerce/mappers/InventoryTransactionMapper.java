package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.InventoryTransactionResponse;
import com.example.E_commerce.models.InventoryTransaction;

@Component
public class InventoryTransactionMapper {

    public InventoryTransactionResponse toResponse(InventoryTransaction transaction){
        return new InventoryTransactionResponse(
            transaction.getId(),
            transaction.getVariantId(),
            transaction.getChangeQty(),
            transaction.getReason(),
            transaction.getOrderId(),
            transaction.getCreatedBy(),
            transaction.getNote(),
            transaction.getCreatedAt()
        );
    }
}
