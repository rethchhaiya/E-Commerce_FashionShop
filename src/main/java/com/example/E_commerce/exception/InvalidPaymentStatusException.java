package com.example.E_commerce.exception;

public class InvalidPaymentStatusException extends RuntimeException{
    public InvalidPaymentStatusException(String message){
        super(message);
    }
}
