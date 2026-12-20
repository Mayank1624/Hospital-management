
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

    // GET LOGGED-IN USER
    private User getLoggedInUser(HttpServletRequest request) {

        Integer userId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (userId == null) {
            return null;
        }

        User user = userRepository.findById(userId)
                .orElse(null);

        if (user == null) {
            request.getSession().invalidate();
        }

        return user;
    }

    // VIEW PROFILE
    @GetMapping("/profile")
    public String showProfile(
            HttpServletRequest request,
            Model model) {

        User user = getLoggedInUser(request);

        if (user == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", user);

        return "views/profile";
    }

    // UPDATE PROFILE
    @PostMapping("/profile/update")
    public String updateProfile(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String address,
            HttpServletRequest request) {

        User user = getLoggedInUser(request);

        if (user == null) {
            return "redirect:/login";
        }

        // VALIDATE INPUT
        if (name == null || name.trim().isEmpty()
                || phone == null || phone.trim().isEmpty()
                || gender == null || gender.trim().isEmpty()
                || address == null || address.trim().isEmpty()) {

            return "redirect:/profile?error=empty";
        }

        // UPDATE ONLY ALLOWED PROFILE FIELDS
        user.setName(name.trim());
        user.setPhone(phone.trim());
        user.setGender(gender.trim());
        user.setAddress(address.trim());

        userRepository.save(user);

        return "redirect:/profile?updated=true";
    }
}
