package com.awsflashcards.auth.exception;

public class DisplayNameTakenException extends RuntimeException {
    public DisplayNameTakenException() {
        super("Display name already taken");
    }
}
