package com.college.meetingtracker.config;

import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            seedIfMissing(userRepository, passwordEncoder,
                    "Dr. Manjuprasad B", "hod@college.com", "Manju@123", Role.HOD, "CSE(AI&ML)");
            seedIfMissing(userRepository, passwordEncoder,
                    "Dr. Aprita Shankar S I", "faculty1@college.com", "Aprita@123", Role.FACULTY, "CSE(AI&ML)");
            seedIfMissing(userRepository, passwordEncoder,
                    "Ranjani Pradeep", "faculty2@college.com", "Ranjani@123", Role.FACULTY, "CSE(AI&ML)");
            seedIfMissing(userRepository, passwordEncoder,
                    "Dr. Chaya P", "faculty3@college.com", "Chaya@123", Role.FACULTY, "CSE(AI&ML)");
            seedIfMissing(userRepository, passwordEncoder,
                    "Geetha AL", "faculty4@college.com", "Geetha@123", Role.FACULTY, "CSE(AI&ML)");
            seedIfMissing(userRepository, passwordEncoder,
                    "Dr. Shivkumar", "principal@college.com", "Shivkumar@123", Role.PRINCIPAL, "Administration");
            seedIfMissing(userRepository, passwordEncoder,
                    "Anupama B Pandit", "security@college.com", "Anupama@123", Role.SECRETARY, "Administration");
        };
    }

    private void seedIfMissing(UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               String name,
                               String email,
                               String rawPassword,
                               Role role,
                               String department) {
        var existing = userRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            User u = existing.get();
            // Keep existing password intact; update legacy department label to CSE(AI&ML)
            if ("Computer Science".equalsIgnoreCase(u.getDepartment()) && "CSE(AI&ML)".equals(department)) {
                u.setDepartment(department);
                userRepository.save(u);
            }
            return;
        }
        User user = new User(name, email.toLowerCase(), passwordEncoder.encode(rawPassword), role, department);
        userRepository.save(user);
        log.info("Seeded demo user: {} ({})", email, role.name());
    }
}
