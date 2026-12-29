package com.gestcontroller.accessevent;

public class PersistenceFailedException extends RuntimeException {

    public PersistenceFailedException(String message, Throwable cause) {
        super(message, cause);
    }

    public PersistenceFailedException(String message) {
        super(message);
    }
}
