package com.example.E_commerce.exception;

public class InvalidOrderRequestException extends RuntimeException{
    public InvalidOrderRequestException(String message){
        super(message);
    }
}
