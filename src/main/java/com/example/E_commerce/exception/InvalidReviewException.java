package com.example.E_commerce.exception;

public class InvalidReviewException extends RuntimeException{
    public InvalidReviewException(String message){
        super(message);
    }
}
