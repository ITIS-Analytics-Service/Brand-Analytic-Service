package com.brandanalytics.collectionservice.exceptions;

public class ActiveCollectionJobAlreadyExistsException extends RuntimeException {

    public ActiveCollectionJobAlreadyExistsException() {
        super("Job already exists and is active");
    }

    public ActiveCollectionJobAlreadyExistsException(String message) {
        super(message);
    }

    public ActiveCollectionJobAlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }
}
