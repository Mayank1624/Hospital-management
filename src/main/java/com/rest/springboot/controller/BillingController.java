
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.rest.springboot.dao.BillingRepository;
import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.entity.Billing;
import com.rest.springboot.entity.User;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class BillingController {

    private final BillingRepository billingRepository;
    private final UserRepository userRepository;

    public BillingController(
            BillingRepository billingRepository,
            UserRepository userRepository) {

        this.billingRepository = billingRepository;
        this.userRepository = userRepository;
    }

    private boolean isAdmin(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Admin");
    }

    private boolean isDoctor(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Doctor");
    }

    private boolean isPatient(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Patient");
    }

    // BILLING PAGE
    @GetMapping("/billing")
    public String billing(
            HttpServletRequest request,
            Model model) {

        Object loggedInUser = request.getSession()
                .getAttribute("loggedInUser");

        String role = (String) request.getSession()
                .getAttribute("userRole");

        if (loggedInUser == null || role == null) {
            return "redirect:/login";
        }

        List<Billing> bills;

        if (isPatient(request)) {

            Integer patientId;

            try {
                patientId = Integer.valueOf(
                        loggedInUser.toString());
            } catch (NumberFormatException e) {
                return "redirect:/login";
            }

            bills = billingRepository.findAll()
                    .stream()
                    .filter(bill ->
                            bill.getPatient() != null
                            && Objects.equals(
                                    bill.getPatient().getId(),
                                    patientId))
                    .toList();

        } else if (isAdmin(request) || isDoctor(request)) {

            bills = billingRepository.findAll();

        } else {
            return "redirect:/login";
        }

        model.addAttribute("bills", bills);

        return "views/billing";
    }


 // DEMO PAYMENT
 @PostMapping("/demo-pay/{billId}")
 public String demoPay(
         @PathVariable Integer billId,
         HttpServletRequest request) {

     if (!isPatient(request)) {
         return "redirect:/login";
     }

     Object loggedInUser = request.getSession()
             .getAttribute("loggedInUser");

     if (loggedInUser == null) {
         return "redirect:/login";
     }

     Integer patientId;

     try {
         patientId = Integer.valueOf(loggedInUser.toString());
     } catch (NumberFormatException e) {
         return "redirect:/login";
     }

     Billing bill = billingRepository.findById(billId)
             .orElse(null);

     if (bill == null || bill.getPatient() == null
             || !java.util.Objects.equals(
                     bill.getPatient().getId(), patientId)) {
         return "redirect:/billing";
     }

     // Already paid bill
     if ("PAID".equalsIgnoreCase(bill.getStatus())) {
         return "redirect:/billing";
     }

     // DEMO PAYMENT SUCCESS
     bill.setStatus("PAID");
     bill.setPaymentMode("DEMO");

     billingRepository.save(bill);

     return "redirect:/billing";
 }

    // GENERATE BILL PAGE
    @GetMapping("/generate-bill")
    public String showGenerateBill(
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request) && !isDoctor(request)) {
            return "redirect:/login";
        }

        model.addAttribute("patients",
                userRepository.findByRoleIgnoreCase("Patient"));

        return "views/generate-bill";
    }

    // SAVE BILL
    @PostMapping("/generate-bill")
    public String saveBill(
            @RequestParam Integer patientId,
            @RequestParam String service,
            @RequestParam Double amount,
            @RequestParam String status,
            HttpServletRequest request) {

        if (!isAdmin(request) && !isDoctor(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {

            return "redirect:/generate-bill";
        }

        Billing bill = new Billing();

        bill.setPatient(patient);
        bill.setService(service);
        bill.setAmount(amount);
        bill.setStatus(status);
        bill.setBillDate(LocalDate.now());

        billingRepository.save(bill);

        return "redirect:/generate-bill";
    }
}
