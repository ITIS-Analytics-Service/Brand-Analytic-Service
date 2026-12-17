package com.brandanalytics.collectionservice.exceptions;

public class UserBrandNotFoundException extends RuntimeException {

    public UserBrandNotFoundException() {
        super("User's brand not found");
    }
}
