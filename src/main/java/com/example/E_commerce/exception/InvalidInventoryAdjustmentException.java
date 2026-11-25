package com.example.E_commerce.exception;

public class InvalidInventoryAdjustmentException extends RuntimeException{
    public InvalidInventoryAdjustmentException(String message){
        super(message);
    }
}
