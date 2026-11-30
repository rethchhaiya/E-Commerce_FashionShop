package com.example.E_commerce.exception;

public class InvalidShipmentStatusException extends RuntimeException{
    public InvalidShipmentStatusException(String message){
        super(message);
    }
}
