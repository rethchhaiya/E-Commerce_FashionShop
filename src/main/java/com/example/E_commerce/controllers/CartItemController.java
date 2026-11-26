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

import com.example.E_commerce.dto.requests.CartItemRequest;
import com.example.E_commerce.dto.responses.CartItemResponse;
import com.example.E_commerce.services.CartItemService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cart-items")
@Tag(name = "Cart-Items", description = "Line items of customer carts")
public class CartItemController {

    private final CartItemService cartItemService;

    public CartItemController(CartItemService cartItemService){
        this.cartItemService = cartItemService;
    }

    @PostMapping
    public ResponseEntity<CartItemResponse> create(@Valid @RequestBody CartItemRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(cartItemService.create(request));
    }

    @GetMapping
    public List<CartItemResponse> getAll(@RequestParam(required = false) Long cartId){
        return cartItemService.getAll(cartId);
    }

    @GetMapping("/{id}")
    public CartItemResponse getById(@PathVariable Long id){
        return cartItemService.getById(id);
    }

    @PutMapping("/{id}")
    public CartItemResponse update(@PathVariable Long id, @Valid @RequestBody CartItemRequest request){
        return cartItemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id){
        cartItemService.delete(id);
    }
}
