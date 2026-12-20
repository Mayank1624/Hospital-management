
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.PrescriptionRepository;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Prescription;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class PrescriptionController {

    private final UserRepository userRepository;
    private final PrescriptionRepository prescriptionRepository;

    public PrescriptionController(
            UserRepository userRepository,
            PrescriptionRepository prescriptionRepository) {

        this.userRepository = userRepository;
        this.prescriptionRepository = prescriptionRepository;
    }

    // VERIFY LOGGED-IN USER
    private User getLoggedInUser(
            HttpServletRequest request, String expectedRole) {

        Integer userId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (userId == null) {
            return null;
        }

        User user = userRepository.findById(userId)
                .orElse(null);

        if (user == null
                || user.getRole() == null
                || !expectedRole.equalsIgnoreCase(user.getRole())) {
            return null;
        }

        return user;
    }

    // ADD PRESCRIPTION PAGE
    @GetMapping("/add-prescription")
    public String showAddPrescription(
            HttpServletRequest request, Model model) {

        User doctor = getLoggedInUser(request, "Doctor");

        if (doctor == null) {
            return "redirect:/login";
        }

        model.addAttribute("patients",
                userRepository.findByRoleIgnoreCase("Patient"));

        return "views/add-prescription";
    }

    // SAVE PRESCRIPTION
    @PostMapping("/add-prescription")
    public String savePrescription(
            @RequestParam Integer patientId,
            @RequestParam String medicine,
            @RequestParam String dosage,
            @RequestParam String duration,
            @RequestParam(required = false) String instructions,
            HttpServletRequest request) {

        User doctor = getLoggedInUser(request, "Doctor");

        if (doctor == null) {
            return "redirect:/login";
        }

        // VALIDATE INPUT
        if (patientId == null
                || medicine == null || medicine.trim().isEmpty()
                || dosage == null || dosage.trim().isEmpty()
                || duration == null || duration.trim().isEmpty()) {

            return "redirect:/add-prescription";
        }

        // VERIFY PATIENT
        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {

            return "redirect:/add-prescription";
        }

        // CREATE PRESCRIPTION
        Prescription prescription = new Prescription();

        prescription.setPatient(patient);
        prescription.setDoctorName(doctor.getName());
        prescription.setMedicine(medicine.trim());
        prescription.setDosage(dosage.trim());
        prescription.setDuration(duration.trim());

        prescription.setInstructions(
                instructions == null ? "" : instructions.trim());

        prescription.setPrescriptionDate(LocalDate.now());

        prescriptionRepository.save(prescription);

        return "redirect:/doctor-dashboard";
    }

    // PATIENT PRESCRIPTIONS
    @GetMapping("/prescription")
    public String showPrescriptions(
            HttpServletRequest request, Model model) {

        User patient = getLoggedInUser(request, "Patient");

        if (patient == null) {
            return "redirect:/login";
        }

        List<Prescription> prescriptions =
                prescriptionRepository.findByPatient_Id(patient.getId());

        model.addAttribute("prescriptions", prescriptions);

        return "views/prescription";
    }
}
