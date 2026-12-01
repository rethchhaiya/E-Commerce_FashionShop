package com.example.E_commerce.controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.E_commerce.dto.requests.PayWayCallbackRequest;
import com.example.E_commerce.dto.requests.PayWayCheckoutRequest;
import com.example.E_commerce.dto.responses.PayWayCheckoutResponse;
import com.example.E_commerce.dto.responses.PaymentResponse;
import com.example.E_commerce.services.PayWayService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payway")
@Tag(name = "PayWay", description = "ABA PayWay hosted checkout")
public class PayWayController {

    private final PayWayService payWayService;

    public PayWayController(PayWayService payWayService){
        this.payWayService = payWayService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<PayWayCheckoutResponse> checkout(@Valid @RequestBody PayWayCheckoutRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(payWayService.createCheckout(request.getOrderId()));
    }

    @GetMapping("/verify/{paymentId}")
    public PaymentResponse verify(@PathVariable Long paymentId){
        return payWayService.verify(paymentId);
    }

    @PostMapping("/callback")
    public ResponseEntity<Map<String,String>> callback(@RequestBody(required = false) PayWayCallbackRequest request){
        payWayService.handleCallback(request);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}
