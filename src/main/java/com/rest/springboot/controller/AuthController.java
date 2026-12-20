
package com.rest.springboot.controller;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.User;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class AuthController {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // LOGIN
    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String role,
            Model model,
            HttpServletRequest request) {

        User user = userRepository
                .findByEmail(email.trim())
                .orElse(null);

        if (user == null
                || !passwordEncoder.matches(password, user.getPassword())
                || !role.equalsIgnoreCase(user.getRole())) {

            model.addAttribute("error",
                    "Invalid email, password or role!");

            return "views/login";
        }

        request.getSession().setAttribute(
                "loggedInUser", user.getId());

        request.getSession().setAttribute(
                "userRole", user.getRole());

        return switch (user.getRole().toLowerCase()) {
            case "patient" -> "redirect:/patient-dashboard";
            case "doctor" -> "redirect:/doctor-dashboard";
            case "admin" -> "redirect:/admin-dashboard";
            default -> {
                request.getSession().invalidate();
                yield "redirect:/login";
            }
        };
    }

    // REGISTER PATIENT
    @PostMapping("/register")
    public String register(
            @ModelAttribute User user,
            Model model) {

        if (userRepository.existsByEmail(
                user.getEmail().trim())) {

            model.addAttribute(
                    "error", "Email already registered!");

            return "views/register";
        }

        user.setEmail(user.getEmail().trim());
        user.setPassword(
                passwordEncoder.encode(user.getPassword()));

        user.setRole("Patient");

        userRepository.save(user);

        model.addAttribute(
                "message",
                "Registration successful! Please login.");

        return "views/login";
    }

    // LOGOUT
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {

        request.getSession().invalidate();

        return "redirect:/login";
    }
}
