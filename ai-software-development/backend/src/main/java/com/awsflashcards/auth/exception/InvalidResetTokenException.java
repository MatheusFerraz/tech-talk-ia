package com.awsflashcards.auth.exception;

public class InvalidResetTokenException extends RuntimeException {
    public InvalidResetTokenException() {
        super("Reset link expired or already used. Request a new one.");
    }
}
