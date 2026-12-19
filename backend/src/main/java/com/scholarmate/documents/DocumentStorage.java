package com.scholarmate.documents;

import java.io.IOException;
import java.io.InputStream;

/** Where uploaded files are kept. Files are named by a random key, never by what the user sent. */
public interface DocumentStorage {

    void save(String key, byte[] content) throws IOException;

    InputStream open(String key) throws IOException;

    /** Deleting a key that doesn't exist is not an error. */
    void delete(String key) throws IOException;
}
