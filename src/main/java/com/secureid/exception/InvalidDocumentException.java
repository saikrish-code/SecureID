package com.secureid.exception;

/** Thrown when a document breaks a format or consistency rule. */
public class InvalidDocumentException extends RuntimeException {

    public InvalidDocumentException(String message) {
        super(message);
    }
}
