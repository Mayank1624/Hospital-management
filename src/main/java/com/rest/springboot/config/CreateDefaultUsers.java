
package com.rest.springboot.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.User;

@Component
public class CreateDefaultUsers implements CommandLineRunner {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public CreateDefaultUsers(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {

        createUser("Hospital Admin",
                "admin@hospital.com",
                "Admin@123", "Admin");

        createUser("Hospital Doctor",
                "doctor@hospital.com",
                "Doctor@123", "Doctor");

        createUser("Hospital Patient",
                "patient@hospital.com",
                "Patient@123", "Patient");

        System.out.println("All three accounts checked!");
    }

    private void createUser(String name, String email,
                            String password, String role) {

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

