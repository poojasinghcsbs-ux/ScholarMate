package com.scholarmate;

import com.scholarmate.entity.Role;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.repository.StudentProfileRepository;
import com.scholarmate.repository.UserRepository;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Starts the API with the in-memory "h2" database, so the frontend can be tried without MySQL:
 *
 * <pre>./mvnw spring-boot:test-run</pre>
 *
 * To try the admin area, set DEV_ADMIN_PASSWORD (at least 8 characters) first: an admin account
 * admin@example.test with that password is created in the throwaway database.
 */
public class LocalDevApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = new SpringApplicationBuilder(ScholarMateApplication.class)
                .profiles("h2")
                .run(args);
        String password = System.getenv("DEV_ADMIN_PASSWORD");
        if (password != null && password.length() >= 8) {
            UserRepository users = context.getBean(UserRepository.class);
            User admin = new User("ScholarMate Admin", "admin@example.test",
                    context.getBean(PasswordEncoder.class).encode(password));
            admin.setRole(Role.ADMIN);
            users.save(admin);
            context.getBean(StudentProfileRepository.class).save(new StudentProfile(admin));
            System.out.println("Dev admin account: admin@example.test");
        }
    }
}
