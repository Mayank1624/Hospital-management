
package com.rest.springboot.controller;

import java.time.LocalDate;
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

    private boolean isDoctor(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Doctor");
    }

    // ADD MEDICAL RECORD PAGE
    @GetMapping("/add-medical-record")
    public String showAddMedicalRecord(
            HttpServletRequest request, Model model) {

        if (!isDoctor(request)) {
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

            return "redirect:/add-medical-record";
        }

        MedicalRecord record = new MedicalRecord();

        record.setPatient(patient);
        record.setDoctorName(doctor.getName());
        record.setDiagnosis(diagnosis);
        record.setRecordDate(LocalDate.parse(recordDate));
        record.setNotes(notes);

        medicalRecordRepository.save(record);

        return "redirect:/doctor-dashboard";
    }

    // PATIENT MEDICAL RECORDS
    @GetMapping("/medical-records")
    public String medicalRecords(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
            return "redirect:/login";
        }

        List<MedicalRecord> records =
                medicalRecordRepository.findByPatient_Id(patientId);

        model.addAttribute("records", records);

        return "views/medical-records";
    }

    private boolean isPatient(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Patient");
    }
}

