
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.MedicalRecordRepository;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.MedicalRecord;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class MedicalRecordController {

    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    public MedicalRecordController(
            UserRepository userRepository,
            MedicalRecordRepository medicalRecordRepository) {

        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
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

        if (user == null || user.getRole() == null
                || !expectedRole.equalsIgnoreCase(user.getRole())) {
            return null;
        }

        return user;
    }

    // ADD MEDICAL RECORD PAGE
    @GetMapping("/add-medical-record")
    public String showAddMedicalRecord(
            HttpServletRequest request, Model model) {

        User doctor = getLoggedInUser(request, "Doctor");

        if (doctor == null) {
            return "redirect:/login";
        }

        model.addAttribute("patients",
                userRepository.findByRoleIgnoreCase("Patient"));

        return "views/add-medical-record";
    }

    // SAVE MEDICAL RECORD
    @PostMapping("/add-medical-record")
    public String saveMedicalRecord(
            @RequestParam Integer patientId,
            @RequestParam String diagnosis,
            @RequestParam String recordDate,
            @RequestParam String notes,
            HttpServletRequest request) {

        User doctor = getLoggedInUser(request, "Doctor");

        if (doctor == null) {
            return "redirect:/login";
        }

        // VALIDATE INPUT
        if (patientId == null
                || diagnosis == null || diagnosis.trim().isEmpty()
                || recordDate == null || recordDate.trim().isEmpty()
                || notes == null || notes.trim().isEmpty()
                || notes.length() > 2000) {

            return "redirect:/add-medical-record";
        }

        // VALIDATE DATE
        LocalDate parsedDate;

        try {
            parsedDate = LocalDate.parse(recordDate);

            if (parsedDate.isAfter(LocalDate.now())) {
                return "redirect:/add-medical-record";
            }

        } catch (DateTimeParseException e) {
            return "redirect:/add-medical-record";
        }

        // VERIFY PATIENT
        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {

            return "redirect:/add-medical-record";
        }

        // CREATE MEDICAL RECORD
        MedicalRecord record = new MedicalRecord();

        record.setPatient(patient);
        record.setDoctorName(doctor.getName());
        record.setDiagnosis(diagnosis.trim());
        record.setRecordDate(parsedDate);
        record.setNotes(notes.trim());

        medicalRecordRepository.save(record);

        return "redirect:/doctor-dashboard";
    }

    // PATIENT MEDICAL RECORDS
    @GetMapping("/medical-records")
    public String medicalRecords(
            HttpServletRequest request, Model model) {

        User patient = getLoggedInUser(request, "Patient");

        if (patient == null) {
            return "redirect:/login";
        }

        List<MedicalRecord> records =
                medicalRecordRepository.findByPatient_Id(patient.getId());

        model.addAttribute("records", records);

        return "views/medical-records";
    }
}
