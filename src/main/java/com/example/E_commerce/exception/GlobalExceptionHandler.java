package com.example.E_commerce.exception;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice 
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(DuplicateResourceException exception){

        Map<String, Object> body = new HashMap<>();
        body.put("status", 409);
        body.put("error", "Duplicate");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 404);
        body.put("error", "Not found");
        body.put("message", exception.getMessage());
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    // @ExceptionHandler(DuplicateSlugException.class)
    // public ResponseEntity<Map<String, Object>> handleDuplicateSlug(DuplicateSlugException exception){
    //     Map<String, Object> body = new HashMap<>();
    //     body.put("status", 409);
    //     body.put("error", "Duplicate");
    //     body.put("message", exception.getMessage());

    //     return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    // }

    @ExceptionHandler(InvalidParentCategoryException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidParent(InvalidParentCategoryException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // @ExceptionHandler(DuplicateProductNameException.class)
    // public ResponseEntity<Map<String, Object>> handleDuplicateProductName(DuplicateProductNameException exception){
    //     Map<String, Object> body = new HashMap<>();
    //     body.put("status", 409);
    //     body.put("error", "Duplicate");
    //     body.put("message", exception.getMessage());

    //     return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    // }

    @ExceptionHandler(InvalidSortException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSort(InvalidSortException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(CategoryHasProductsException.class)
    public ResponseEntity<Map<String, Object>> handleCategoryHasProducts(CategoryHasProductsException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 409);
        body.put("error", "Conflict");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidPassword(InvalidPasswordException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(InvalidCredentialsException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 401);
        body.put("error", "Unauthorized");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(InvalidDiscountException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidDiscount(InvalidDiscountException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficientStock(InsufficientStockException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 409);
        body.put("error", "Conflict");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(InvalidInventoryAdjustmentException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidInventoryAdjustment(InvalidInventoryAdjustmentException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InvalidOrderRequestException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidOrderRequest(InvalidOrderRequestException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InvalidOrderStateException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidOrderState(InvalidOrderStateException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 409);
        body.put("error", "Conflict");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(InvalidPaymentStatusException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidPaymentStatus(InvalidPaymentStatusException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InvalidPaymentAmountException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidPaymentAmount(InvalidPaymentAmountException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(CartAlreadyConvertedException.class)
    public ResponseEntity<Map<String, Object>> handleCartAlreadyConverted(CartAlreadyConvertedException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 409);
        body.put("error", "Conflict");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(InvalidReviewException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidReview(InvalidReviewException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(InvalidShipmentStatusException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidShipmentStatus(InvalidShipmentStatusException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("error", "Bad request");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(PayWayException.class)
    public ResponseEntity<Map<String, Object>> handlePayWay(PayWayException exception){
        Map<String, Object> body = new HashMap<>();
        body.put("status", 502);
        body.put("error", "Bad gateway");
        body.put("message", exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }
}
