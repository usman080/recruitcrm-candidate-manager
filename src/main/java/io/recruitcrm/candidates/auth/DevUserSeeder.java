package io.recruitcrm.candidates.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DevUserSeeder {
    @Bean
    ApplicationRunner seedDevelopmentUsers(UserRepository users, PasswordEncoder encoder,
            @Value("${app.seed.enabled:false}") boolean enabled,
            @Value("${app.seed.password}") String password) {
        return args -> {
            if (!enabled) return;
            seed(users, encoder, "manager@recruitcrm.local", password, UserRole.HIRING_MANAGER);
            seed(users, encoder, "recruiter@recruitcrm.local", password, UserRole.RECRUITER);
            seed(users, encoder, "admin@recruitcrm.local", password, UserRole.ADMIN);
        };
    }
    private void seed(UserRepository users, PasswordEncoder encoder, String email, String password, UserRole role) {
        if (!users.existsByEmailIgnoreCase(email)) users.save(new AppUser(email, encoder.encode(password), role));
    }
}
