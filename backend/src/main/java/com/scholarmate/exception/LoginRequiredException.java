package com.scholarmate.exception;

/** A public endpoint was asked for something that needs the student's profile. */
public class LoginRequiredException extends RuntimeException {
    public LoginRequiredException(String message) {
        super(message);
    }
}
