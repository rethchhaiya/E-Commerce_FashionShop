package com.example.E_commerce.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.E_commerce.dto.requests.InventoryAdjustmentRequest;
import com.example.E_commerce.dto.responses.InventoryTransactionResponse;
import com.example.E_commerce.services.InventoryService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Stock movement ledger")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService){
        this.inventoryService = inventoryService;
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryTransactionResponse> adjust(@Valid @RequestBody InventoryAdjustmentRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.adjust(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<InventoryTransactionResponse> getAll(@RequestParam(required = false) Long variantId, @RequestParam(required = false) Long orderId){
        return inventoryService.getAll(variantId, orderId);
    }
}
