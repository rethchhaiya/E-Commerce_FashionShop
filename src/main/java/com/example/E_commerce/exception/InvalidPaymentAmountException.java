package com.example.E_commerce.exception;

public class InvalidPaymentAmountException extends RuntimeException{
    public InvalidPaymentAmountException(String message){
        super(message);
    }
}
