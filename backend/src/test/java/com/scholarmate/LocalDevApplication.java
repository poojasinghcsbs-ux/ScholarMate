package com.scholarmate;

import org.springframework.boot.builder.SpringApplicationBuilder;

/**
 * Starts the API with the in-memory "h2" database, so the frontend can be tried without MySQL:
 *
 * <pre>./mvnw spring-boot:test-run</pre>
 */
public class LocalDevApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(ScholarMateApplication.class)
                .profiles("h2")
                .run(args);
    }
}
