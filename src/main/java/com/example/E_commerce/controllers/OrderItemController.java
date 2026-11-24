package com.example.E_commerce.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.E_commerce.dto.requests.OrderItemRequest;
import com.example.E_commerce.dto.responses.OrderItemResponse;
import com.example.E_commerce.services.OrderItemService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/order-items")
@Tag(name = "Order-Items", description = "Line items of customer orders")
public class OrderItemController {

    private final OrderItemService orderItemService;

    public OrderItemController(OrderItemService orderItemService){
        this.orderItemService = orderItemService;
    }

    @PostMapping
    public ResponseEntity<OrderItemResponse> create(@Valid @RequestBody OrderItemRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderItemService.create(request));
    }

    @GetMapping
    public List<OrderItemResponse> getAll(@RequestParam(required = false) Long orderId){
        return orderItemService.getAll(orderId);
    }

    @GetMapping("/{id}")
    public OrderItemResponse getById(@PathVariable Long id){
        return orderItemService.getById(id);
    }

    @PutMapping("/{id}")
    public OrderItemResponse update(@PathVariable Long id, @Valid @RequestBody OrderItemRequest request){
        return orderItemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id){
        orderItemService.delete(id);
    }
}
