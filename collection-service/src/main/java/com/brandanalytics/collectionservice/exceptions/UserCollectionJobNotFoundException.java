package com.brandanalytics.collectionservice.exceptions;

public class UserCollectionJobNotFoundException extends RuntimeException{

    public UserCollectionJobNotFoundException() {
        super("User collection's job not found");
    }
}
