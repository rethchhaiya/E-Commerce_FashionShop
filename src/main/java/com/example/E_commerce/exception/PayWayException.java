package com.example.E_commerce.exception;

public class PayWayException extends RuntimeException {

    public PayWayException(String message){
        super(message);
    }

    public PayWayException(String message, Throwable cause){
        super(message, cause);
    }
}
