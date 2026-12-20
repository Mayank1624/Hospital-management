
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

    // ADD PRESCRIPTION PAGE
    @GetMapping("/add-prescription")
    public String showAddPrescription(
            HttpServletRequest request, Model model) {

        if (!isDoctor(request)) {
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

        if (!isDoctor(request)) {
            return "redirect:/login";
        }

        Integer doctorId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (doctorId == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        User doctor = userRepository.findById(doctorId)
                .orElse(null);

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (doctor == null
                || !"Doctor".equalsIgnoreCase(doctor.getRole())) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        if (patient == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {
            return "redirect:/add-prescription";
        }

        Prescription prescription = new Prescription();

        prescription.setPatient(patient);
        prescription.setDoctorName(doctor.getName());
        prescription.setMedicine(medicine);
        prescription.setDosage(dosage);
        prescription.setDuration(duration);
        prescription.setInstructions(instructions);
        prescription.setPrescriptionDate(LocalDate.now());

        prescriptionRepository.save(prescription);

        return "redirect:/doctor-dashboard";
    }

    // PATIENT PRESCRIPTIONS
    @GetMapping("/prescription")
    public String showPrescriptions(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
            return "redirect:/login";
        }

        List<Prescription> prescriptions =
                prescriptionRepository.findByPatient_Id(patientId);

        model.addAttribute("prescriptions", prescriptions);

        return "views/prescription";
    }
}
