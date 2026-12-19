package com.nexaservices.document;

public class DocumentStorageException extends RuntimeException {
    public DocumentStorageException(Throwable cause) {
        super("Document storage operation failed", cause);
    }
}
