package com.example.E_commerce.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.E_commerce.dto.requests.CartConversionRequest;
import com.example.E_commerce.dto.requests.CartRequest;
import com.example.E_commerce.dto.responses.CartResponse;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.services.CartService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cart")
@Tag(name = "Carts", description = "Customer shopping carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService){
        this.cartService = cartService;
    }

    @PostMapping
    public ResponseEntity<CartResponse> create(@Valid @RequestBody CartRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.create(request));
    }

    @GetMapping
    public List<CartResponse> getAll(@RequestParam(required = false) Long customerId){
        return cartService.getAll(customerId);
    }

    @GetMapping("/{id}")
    public CartResponse getById(@PathVariable Long id){
        return cartService.getById(id);
    }

    @PostMapping("/{id}/convert")
    public ResponseEntity<OrderResponse> convert(@PathVariable Long id, @Valid @RequestBody CartConversionRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.convert(id, request));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id){
        cartService.delete(id);
    }
}
