package com.example.E_commerce.exception;

public class CartAlreadyConvertedException extends RuntimeException{
    public CartAlreadyConvertedException(String message){
        super(message);
    }
}
