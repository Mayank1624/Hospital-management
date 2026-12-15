
package com.rest.springboot.controller;

import java.security.SecureRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.mail.MailException;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.User;

import jakarta.servlet.http.HttpSession;

@Controller
public class ForgotPasswordController {

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String mailUsername;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private static final SecureRandom random =
            new SecureRandom();

    public ForgotPasswordController(
            UserRepository userRepository,
            JavaMailSender mailSender) {

        this.userRepository = userRepository;
        this.mailSender = mailSender;
    }

    // FORGOT PASSWORD PAGE
    @GetMapping("/forgot-password")
    public String forgotPassword() {
        return "views/forgot-password";
    }

    // SEND OTP
    @PostMapping("/forgot-password")
    public String sendOtp(
            @RequestParam String email,
            HttpSession session,
            Model model) {

        String cleanEmail = email.trim().toLowerCase();

        Long lastSent = (Long) session.getAttribute("otpLastSent");

        if (lastSent != null &&
                System.currentTimeMillis() - lastSent < 60000) {

            model.addAttribute("error",
                    "Please wait one minute before requesting another OTP.");

            return "views/forgot-password";
        }

        User user = userRepository.findByEmail(cleanEmail)
                .orElse(null);

        if (user == null) {
            model.addAttribute("message",
                    "If this email is registered, an OTP has been sent.");

            return "views/forgot-password";
        }

        String otp = String.format("%06d",
                random.nextInt(1000000));

        session.setAttribute("resetEmail", cleanEmail);
        session.setAttribute("resetOtp", otp);

        session.setAttribute("resetOtpExpiry",
                System.currentTimeMillis() + 300000);

        session.setAttribute("resetOtpAttempts", 0);

        try {

            SimpleMailMessage message =
                    new SimpleMailMessage();

            message.setFrom(mailUsername);
            message.setTo(cleanEmail);

            message.setSubject(
                    "HealthCare HMS - Password Reset OTP");

            message.setText(
                    "Your password reset OTP is: " + otp +
                    "\n\nThis OTP is valid for 5 minutes." +
                    "\nDo not share this OTP with anyone."
            );

            mailSender.send(message);

            session.setAttribute("otpLastSent",
                    System.currentTimeMillis());

            // OTP sent successfully
            return "redirect:/verify-otp";

        } catch (MailException e) {

            e.printStackTrace();

            session.removeAttribute("resetEmail");
            session.removeAttribute("resetOtp");
            session.removeAttribute("resetOtpExpiry");
            session.removeAttribute("resetOtpAttempts");

            model.addAttribute("error",
                    "Unable to send OTP. Please check Gmail configuration.");

            return "views/forgot-password";
        }
    }

    // VERIFY OTP PAGE
    @GetMapping("/verify-otp")
    public String verifyOtpPage(HttpSession session) {

        if (session.getAttribute("resetOtp") == null) {
            return "redirect:/forgot-password";
        }

        return "views/verify-otp";
    }

    // VERIFY OTP
    @PostMapping("/verify-otp")
    public String verifyOtp(
            @RequestParam String otp,
            HttpSession session,
            Model model) {

        String savedOtp =
                (String) session.getAttribute("resetOtp");

        Long expiry =
                (Long) session.getAttribute("resetOtpExpiry");

        Integer attempts =
                (Integer) session.getAttribute("resetOtpAttempts");

        if (savedOtp == null || expiry == null) {
            return "redirect:/forgot-password";
        }

        if (System.currentTimeMillis() > expiry) {

            session.removeAttribute("resetOtp");
            session.removeAttribute("resetOtpExpiry");
            session.removeAttribute("resetEmail");

            model.addAttribute("error",
                    "OTP expired. Please request a new OTP.");

            return "views/forgot-password";
        }

        if (attempts == null) {
            attempts = 0;
        }

        if (attempts >= 5) {

            session.removeAttribute("resetOtp");
            session.removeAttribute("resetEmail");
            session.removeAttribute("resetOtpExpiry");
            session.removeAttribute("resetOtpAttempts");

            model.addAttribute("error",
                    "Too many incorrect attempts. Request a new OTP.");

            return "views/forgot-password";
        }

        if (!savedOtp.equals(otp.trim())) {

            session.setAttribute("resetOtpAttempts",
                    attempts + 1);

            model.addAttribute("error",
                    "Incorrect OTP. Please try again.");

            return "views/verify-otp";
        }

        session.removeAttribute("resetOtp");
        session.removeAttribute("resetOtpExpiry");
        session.removeAttribute("resetOtpAttempts");

        session.setAttribute("resetOtpVerified", true);

        return "redirect:/reset-password";
    }

    // RESET PASSWORD PAGE
    @GetMapping("/reset-password")
    public String resetPasswordPage(HttpSession session) {

        if (!Boolean.TRUE.equals(
                session.getAttribute("resetOtpVerified"))) {

            return "redirect:/forgot-password";
        }

        return "views/reset-password";
    }

    // SAVE NEW PASSWORD
    @PostMapping("/reset-password")
    public String saveNewPassword(
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            Model model) {

        if (!Boolean.TRUE.equals(
                session.getAttribute("resetOtpVerified"))) {

            return "redirect:/forgot-password";
        }

        if (newPassword.length() < 8) {

            model.addAttribute("error",
                    "Password must contain at least 8 characters.");

            return "views/reset-password";
        }

        if (!newPassword.equals(confirmPassword)) {

            model.addAttribute("error",
                    "Passwords do not match.");

            return "views/reset-password";
        }

        String email =
                (String) session.getAttribute("resetEmail");

        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null) {
            return "redirect:/forgot-password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepository.save(user);

        session.removeAttribute("resetEmail");
        session.removeAttribute("resetOtpVerified");
        session.removeAttribute("otpLastSent");

        return "redirect:/login?resetSuccess=true";
    }
}
