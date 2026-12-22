
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.util.ArrayList;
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

    // SAVE MULTIPLE MEDICINES
    @PostMapping("/add-prescription")
    public String savePrescription(
            @RequestParam Integer patientId,
            @RequestParam("medicine") List<String> medicines,
            @RequestParam("dosage") List<String> dosages,
            @RequestParam("frequency") List<String> frequencies,
            @RequestParam("timeOfDay") List<String> timesOfDay,
            @RequestParam("foodTiming") List<String> foodTimings,
            @RequestParam("duration") List<String> durations,
            @RequestParam(required = false) String instructions,
            HttpServletRequest request) {

        User doctor = getLoggedInUser(request, "Doctor");

        if (doctor == null) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {
            return "redirect:/add-prescription";
        }

        int count = medicines.size();

        if (count == 0
                || dosages.size() != count
                || frequencies.size() != count
                || timesOfDay.size() != count
                || foodTimings.size() != count
                || durations.size() != count) {

            return "redirect:/add-prescription";
        }

        List<Prescription> prescriptionList = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            if (medicines.get(i).trim().isEmpty()
                    || dosages.get(i).trim().isEmpty()
                    || frequencies.get(i).trim().isEmpty()
                    || timesOfDay.get(i).trim().isEmpty()
                    || foodTimings.get(i).trim().isEmpty()
                    || durations.get(i).trim().isEmpty()) {

                return "redirect:/add-prescription";
            }

            Prescription prescription = new Prescription();

            prescription.setPatient(patient);
            prescription.setDoctorName(doctor.getName());

            prescription.setMedicine(medicines.get(i).trim());
            prescription.setDosage(dosages.get(i).trim());
            prescription.setFrequency(frequencies.get(i).trim());
            prescription.setTimeOfDay(timesOfDay.get(i).trim());
            prescription.setFoodTiming(foodTimings.get(i).trim());
            prescription.setDuration(durations.get(i).trim());

            prescription.setInstructions(
                    instructions == null ? "" : instructions.trim());

            prescription.setPrescriptionDate(LocalDate.now());

            prescriptionList.add(prescription);
        }

        prescriptionRepository.saveAll(prescriptionList);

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
