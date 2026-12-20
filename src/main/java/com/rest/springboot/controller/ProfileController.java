
package com.rest.springboot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.User;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class ProfileController {

    private final UserRepository userRepository;

    public ProfileController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // VIEW PROFILE
    @GetMapping("/profile")
    public String showProfile(
            HttpServletRequest request,
            Model model) {

        Integer userId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(userId)
                .orElse(null);

        if (user == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        model.addAttribute("user", user);

        return "views/profile";
    }

    // UPDATE PROFILE
    @PostMapping("/profile/update")
    public String updateProfile(
            @RequestParam String name,
            @RequestParam String phone,
            @RequestParam String gender,
            @RequestParam String address,
            HttpServletRequest request) {

        Integer userId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(userId)
                .orElse(null);

        if (user == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        if (name.trim().isEmpty()
                || phone.trim().isEmpty()
                || gender.trim().isEmpty()
                || address.trim().isEmpty()) {

            return "redirect:/profile?error=empty";
        }

        user.setName(name.trim());
        user.setPhone(phone.trim());
        user.setGender(gender.trim());
        user.setAddress(address.trim());

        userRepository.save(user);

        return "redirect:/profile?updated=true";
    }
}
