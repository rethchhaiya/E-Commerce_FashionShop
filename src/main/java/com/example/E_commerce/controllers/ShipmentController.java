package com.example.E_commerce.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.E_commerce.dto.requests.ShipmentRequest;
import com.example.E_commerce.dto.requests.ShipmentStatusRequest;
import com.example.E_commerce.dto.responses.ShipmentResponse;
import com.example.E_commerce.services.ShipmentService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/shipment")
@Tag(name = "Shipments", description = "Shipments for customer orders")
public class ShipmentController {

    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService){
        this.shipmentService = shipmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShipmentResponse> create(@Valid @RequestBody ShipmentRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(shipmentService.create(request));
    }

    @GetMapping
    public List<ShipmentResponse> getAll(@RequestParam(required = false) Long orderId){
        return shipmentService.getAll(orderId);
    }

    @GetMapping("/{id}")
    public ShipmentResponse getById(@PathVariable Long id){
        return shipmentService.getById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ShipmentResponse update(@PathVariable Long id, @Valid @RequestBody ShipmentRequest request){
        return shipmentService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ShipmentResponse updateStatus(@PathVariable Long id, @Valid @RequestBody ShipmentStatusRequest request){
        return shipmentService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id){
        shipmentService.delete(id);
    }
}
