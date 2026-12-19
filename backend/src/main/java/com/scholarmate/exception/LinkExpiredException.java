package com.scholarmate.exception;

/** A document link that has expired, or was never valid. */
public class LinkExpiredException extends RuntimeException {
    public LinkExpiredException() {
        super("This link has expired. Open the document again from My Documents.");
    }
}
