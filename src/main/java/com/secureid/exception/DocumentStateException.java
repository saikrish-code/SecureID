package com.secureid.exception;

/** Thrown when an action is not allowed in the document's current state (e.g. revoking twice). */
public class DocumentStateException extends RuntimeException {

    public DocumentStateException(String message) {
        super(message);
    }
}
