
package com.rest.springboot.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import jakarta.servlet.http.HttpServletRequest;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.dao.MedicalRecordRepository;

import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;
import com.rest.springboot.entity.MedicalRecord;

@Controller
public class UserController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            MedicalRecordRepository medicalRecordRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/index";
    }

    @GetMapping({
        "/admin-dashboard", "/billing",
        "/departments", "/doctor-dashboard", "/doctors",
        "/index", "/login", "/patient-dashboard",
        "/prescription", "/profile", "/register"
    })
    public String pages(HttpServletRequest request) {
        String path = request.getServletPath();
        return "views/" + path.substring(1);
    }

    @PostMapping("/register")
    public String register(@ModelAttribute User user, Model model) {

        if (userRepository.existsByEmail(user.getEmail())) {
            model.addAttribute("error", "Email already registered!");
            return "views/register";
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("Patient");

        userRepository.save(user);

        model.addAttribute("message",
                "Registration successful! Please login.");

        return "views/login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String role,
            Model model,
            HttpServletRequest request) {

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null
                || !passwordEncoder.matches(password, user.getPassword())
                || !role.equalsIgnoreCase(user.getRole())) {

            model.addAttribute("error",
                    "Invalid email, password or role!");

            return "views/login";
        }

        request.getSession().setAttribute("loggedInUser", user.getId());
        request.getSession().setAttribute("userRole", user.getRole());

        switch (user.getRole().toLowerCase()) {
            case "patient":
                return "redirect:/patient-dashboard";
            case "doctor":
                return "redirect:/doctor-dashboard";
            case "admin":
                return "redirect:/admin-dashboard";
            default:
                request.getSession().invalidate();
                model.addAttribute("error", "Invalid user role!");
                return "views/login";
        }
    }

    @GetMapping("/appointment")
    public String showAppointment(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        String role = (String) request.getSession()
                .getAttribute("userRole");

        if (patientId == null || role == null
                || !role.equalsIgnoreCase("Patient")) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId).orElse(null);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        model.addAttribute("patientName", patient.getName());

        return "views/appointment";
    }

    @PostMapping("/appointment")
    public String bookAppointment(
            @RequestParam String doctorName,
            @RequestParam String department,
            @RequestParam String appointmentDate,
            @RequestParam String appointmentTime,
            HttpServletRequest request) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        String role = (String) request.getSession()
                .getAttribute("userRole");

        if (patientId == null || role == null
                || !role.equalsIgnoreCase("Patient")) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId).orElse(null);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctorName(doctorName);
        appointment.setDepartment(department);
        appointment.setAppointmentDate(
                java.time.LocalDate.parse(appointmentDate));
        appointment.setAppointmentTime(
                java.time.LocalTime.parse(appointmentTime));

        appointmentRepository.save(appointment);

        return "redirect:/my-appointments";
    }

    @GetMapping("/my-appointments")
    public String myAppointments(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        String role = (String) request.getSession()
                .getAttribute("userRole");

        if (patientId == null || role == null
                || !role.equalsIgnoreCase("Patient")) {
            return "redirect:/login";
        }

        List<Appointment> appointments =
                appointmentRepository.findByPatient_Id(patientId);

        model.addAttribute("appointments", appointments);

        return "views/my-appointments";
    }

    @GetMapping("/medical-records")
    public String medicalRecords(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        String role = (String) request.getSession()
                .getAttribute("userRole");

        // Debug: check login session
        System.out.println("Logged In User ID: " + patientId);
        System.out.println("User Role: " + role);

        if (patientId == null || role == null
                || !role.equalsIgnoreCase("Patient")) {
            return "redirect:/login";
        }

        List<MedicalRecord> records =
                medicalRecordRepository.findByPatient_Id(patientId);

        // Debug: check database query result
        System.out.println("Medical Records Found: " + records.size());

        model.addAttribute("records", records);

        return "views/medical-records";
    }

@GetMapping("/add-medical-record")
public String showAddMedicalRecord(
        HttpServletRequest request, Model model) {

    String role = (String) request.getSession()
            .getAttribute("userRole");

    if (role == null || !role.equalsIgnoreCase("Doctor")) {
        return "redirect:/login";
    }

    List<User> patients = userRepository.findAll();

    model.addAttribute("patients", patients);

    return "views/add-medical-record";
}

@PostMapping("/add-medical-record")
public String saveMedicalRecord(
        @RequestParam Integer patientId,
        @RequestParam String doctorName,
        @RequestParam String diagnosis,
        @RequestParam String recordDate,
        @RequestParam String notes,
        HttpServletRequest request) {

    String role = (String) request.getSession()
            .getAttribute("userRole");

    if (role == null || !role.equalsIgnoreCase("Doctor")) {
        return "redirect:/login";
    }

    User patient = userRepository.findById(patientId)
            .orElse(null);

    if (patient == null) {
        return "redirect:/add-medical-record";
    }

    MedicalRecord record = new MedicalRecord();
    record.setPatient(patient);
    record.setDoctorName(doctorName);
    record.setDiagnosis(diagnosis);
    record.setRecordDate(
            java.time.LocalDate.parse(recordDate));
    record.setNotes(notes);

    medicalRecordRepository.save(record);

    return "redirect:/doctor-dashboard";
}

    
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/login";
    }
}