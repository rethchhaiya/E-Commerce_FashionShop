package com.example.E_commerce.exception;

public class InvalidDiscountException extends RuntimeException{
    public InvalidDiscountException(String message){
        super(message);
    }
}
