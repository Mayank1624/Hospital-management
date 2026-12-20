
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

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

    private static final Set<String> ALLOWED_STATUS =
            Set.of("PENDING", "PAID", "UNPAID");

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

    private Integer getLoggedInUserId(HttpServletRequest request) {

        Object loggedInUser = request.getSession()
                .getAttribute("loggedInUser");

        if (loggedInUser == null) {
            return null;
        }

        try {
            return Integer.valueOf(loggedInUser.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // BILLING PAGE
    @GetMapping("/billing")
    public String billing(
            HttpServletRequest request,
            Model model) {

        if (isPatient(request)) {

            Integer patientId = getLoggedInUserId(request);

            if (patientId == null) {
                request.getSession().invalidate();
                return "redirect:/login";
            }

            User patient = userRepository.findById(patientId)
                    .orElse(null);

            if (patient == null
                    || patient.getRole() == null
                    || !patient.getRole().equalsIgnoreCase("Patient")) {

                request.getSession().invalidate();
                return "redirect:/login";
            }

            List<Billing> bills =
                    billingRepository.findByPatient_Id(patientId);

            model.addAttribute("bills", bills);

        } else if (isAdmin(request) || isDoctor(request)) {

            model.addAttribute("bills",
                    billingRepository.findAll());

        } else {
            return "redirect:/login";
        }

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

        Integer patientId = getLoggedInUserId(request);

        if (patientId == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !patient.getRole().equalsIgnoreCase("Patient")) {

            request.getSession().invalidate();
            return "redirect:/login";
        }

        Billing bill = billingRepository.findById(billId)
                .orElse(null);

        if (bill == null || bill.getPatient() == null
                || !patientId.equals(bill.getPatient().getId())) {

            return "redirect:/billing";
        }

        if ("PAID".equalsIgnoreCase(bill.getStatus())) {
            return "redirect:/billing";
        }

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

        if (patientId == null
                || service == null
                || service.isBlank()
                || amount == null
                || !Double.isFinite(amount)
                || amount <= 0
                || status == null
                || !ALLOWED_STATUS.contains(
                        status.trim().toUpperCase())) {

            return "redirect:/generate-bill";
        }

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !patient.getRole().equalsIgnoreCase("Patient")) {

            return "redirect:/generate-bill";
        }

        Billing bill = new Billing();

        bill.setPatient(patient);
        bill.setService(service.trim());
        bill.setAmount(amount);
        bill.setStatus(status.trim().toUpperCase());
        bill.setBillDate(LocalDate.now());

        billingRepository.save(bill);

        return "redirect:/generate-bill";
    }
}
