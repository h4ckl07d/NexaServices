package com.nexaservices.document;

public class DocumentTooLargeException extends RuntimeException {
    public DocumentTooLargeException() {
        super("Document exceeds the 5 MB upload limit");
    }
}
