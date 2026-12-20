
package com.rest.springboot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.rest.springboot.entity.User;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class UserController {

    // HOME PAGE
    @GetMapping("/")
    public String home() {
        return "redirect:/index";
    }

    // STATIC PAGES
    @GetMapping({
        "/index",
        "/login"
    })
    public String pages(HttpServletRequest request) {

        String path = request.getServletPath();

        return "views/" + path.substring(1);
    }

    // PATIENT REGISTRATION PAGE
    @GetMapping("/register")
    public String showRegisterPage(Model model) {

        User user = new User();

        // Prevent previously entered email from appearing
        user.setEmail("");

        model.addAttribute("user", user);

        return "views/register";
    }
}
