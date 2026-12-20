
package com.rest.springboot.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.User;

@Component
public class CreateDefaultUsers implements CommandLineRunner {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    @Value("${DEMO_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${DEMO_DOCTOR_PASSWORD:}")
    private String doctorPassword;

    @Value("${DEMO_PATIENT_PASSWORD:}")
    private String patientPassword;

    public CreateDefaultUsers(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {

        createUser("Hospital Admin",
                "admin@hospital.com", adminPassword, "Admin");

        createUser("Hospital Doctor",
                "doctor@hospital.com", doctorPassword, "Doctor");

        createUser("Hospital Patient",
                "patient@hospital.com", patientPassword, "Patient");

        System.out.println("Default accounts checked!");
    }

    private void createUser(String name, String email,
                            String password, String role) {

        if (password == null || password.isBlank()) {
            System.out.println("Skipping default account: " + email);
            return;
        }

        if (!userRepository.existsByEmail(email)) {
            User user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setPassword(encoder.encode(password));
            user.setRole(role);
            userRepository.save(user);
        }
    }
}
