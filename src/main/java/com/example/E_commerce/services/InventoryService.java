package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.E_commerce.dto.requests.InventoryAdjustmentRequest;
import com.example.E_commerce.dto.responses.InventoryTransactionResponse;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidInventoryAdjustmentException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.InventoryTransactionMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.InventoryReason;
import com.example.E_commerce.models.InventoryTransaction;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.repository.InventoryTransactionRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

@Service
public class InventoryService {

    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryTransactionMapper inventoryTransactionMapper;
    private final CurrentUserService currentUserService;

    public InventoryService(InventoryTransactionRepository inventoryTransactionRepository, ProductVariantRepository productVariantRepository, InventoryTransactionMapper inventoryTransactionMapper, CurrentUserService currentUserService){
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryTransactionMapper = inventoryTransactionMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public InventoryTransactionResponse adjust(InventoryAdjustmentRequest request){
        Customer current = currentUserService.getCurrentCustomer();
        validateAdjustment(request);

        ProductVariant variant = getVariantForUpdate(request.getVariantId());
        int newStock = variant.getStockQuantity() + request.getChangeQty();

        if(newStock < 0){
            throw new InsufficientStockException("Insufficient stock for SKU " + variant.getSku() + ": available " + variant.getStockQuantity() + ", change " + request.getChangeQty());
        }

        variant.setStockQuantity(newStock);
        productVariantRepository.save(variant);

        InventoryTransaction transaction = record(variant.getId(), request.getChangeQty(), request.getReason(), null, current.getId(), request.getNote());

        return inventoryTransactionMapper.toResponse(transaction);
    }

    void recordSale(Long variantId, int quantity, Long orderId, Long createdBy, String note){
        ProductVariant variant = getVariantForUpdate(variantId);
        recordSale(variant, quantity, orderId, createdBy, note);
    }

    void recordSale(ProductVariant variant, int quantity, Long orderId, Long createdBy, String note){
        if(quantity <= 0){
            throw new InvalidInventoryAdjustmentException("Sale quantity must be greater than zero");
        }

        if(variant.getStockQuantity() < quantity){
            throw new InsufficientStockException("Insufficient stock for SKU " + variant.getSku() + ": requested " + quantity + ", available " + variant.getStockQuantity());
        }

        variant.setStockQuantity(variant.getStockQuantity() - quantity);
        productVariantRepository.save(variant);

        record(variant.getId(), -quantity, InventoryReason.sale, orderId, createdBy, note);
    }

    void recordReturn(Long variantId, int quantity, Long orderId, Long createdBy, InventoryReason reason, String note){
        if(quantity <= 0){
            throw new InvalidInventoryAdjustmentException("Return quantity must be greater than zero");
        }

        ProductVariant variant = getVariantForUpdate(variantId);
        variant.setStockQuantity(variant.getStockQuantity() + quantity);
        productVariantRepository.save(variant);

        record(variant.getId(), quantity, reason, orderId, createdBy, note);
    }

    void closeOrder(Long orderId, Long createdBy, String note){
        Map<Long, Integer> netByVariant = new TreeMap<>();

        for(InventoryTransaction transaction : inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId)){
            netByVariant.merge(transaction.getVariantId(), transaction.getChangeQty(), Integer::sum);
        }

        netByVariant.forEach((variantId, net) -> {
            if(net < 0){
                recordReturn(variantId, -net, orderId, createdBy, InventoryReason.cancellation, note);
            }
        });
    }

    public List<InventoryTransactionResponse> getAll(Long variantId, Long orderId){
        List<InventoryTransaction> transactions;

        if(variantId != null && orderId != null){
            transactions = inventoryTransactionRepository.findByVariantIdAndOrderIdOrderByCreatedAtDesc(variantId, orderId);
        } else if(variantId != null){
            transactions = inventoryTransactionRepository.findByVariantIdOrderByCreatedAtDesc(variantId);
        } else if(orderId != null){
            transactions = inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        } else {
            transactions = inventoryTransactionRepository.findAllByOrderByCreatedAtDesc();
        }

        return transactions.stream().map(inventoryTransactionMapper::toResponse).collect(Collectors.toList());
    }

    private InventoryTransaction record(Long variantId, int changeQty, InventoryReason reason, Long orderId, Long createdBy, String note){
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setVariantId(variantId);
        transaction.setChangeQty(changeQty);
        transaction.setReason(reason);
        transaction.setOrderId(orderId);
        transaction.setCreatedBy(createdBy);
        transaction.setNote(note);
        transaction.setCreatedAt(LocalDateTime.now());

        return inventoryTransactionRepository.save(transaction);
    }

    private ProductVariant getVariantForUpdate(Long variantId){
        return productVariantRepository.findByIdForUpdate(variantId)
            .orElseThrow(() -> new ResourceNotFoundException("Product-variants not found with id: " + variantId));
    }

    private void validateAdjustment(InventoryAdjustmentRequest request){
        if(request.getChangeQty() == 0){
            throw new InvalidInventoryAdjustmentException("changeQty must not be zero");
        }

        if(request.getReason() == InventoryReason.sale){
            throw new InvalidInventoryAdjustmentException("Sales are recorded automatically from orders");
        }

        if((request.getReason() == InventoryReason.restock
                || request.getReason() == InventoryReason.returned
                || request.getReason() == InventoryReason.cancellation)
                && request.getChangeQty() < 0){
            throw new InvalidInventoryAdjustmentException("changeQty must be positive for reason " + request.getReason());
        }

        if(request.getReason() == InventoryReason.damage && request.getChangeQty() > 0){
            throw new InvalidInventoryAdjustmentException("changeQty must be negative for reason damage");
        }
    }
}
