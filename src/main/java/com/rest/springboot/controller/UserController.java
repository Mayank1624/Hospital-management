
package com.rest.springboot.controller;

import java.util.List;

import com.rest.springboot.dao.BillingRepository;
import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.dao.MedicalRecordRepository;
import com.rest.springboot.dao.DepartmentRepository;

import com.rest.springboot.entity.Billing;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;
import com.rest.springboot.entity.MedicalRecord;
import com.rest.springboot.entity.Department;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class UserController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final BillingRepository billingRepository;
    private final DepartmentRepository departmentRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            MedicalRecordRepository medicalRecordRepository,
            BillingRepository billingRepository,
            DepartmentRepository departmentRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.billingRepository = billingRepository;
        this.departmentRepository = departmentRepository;
    }

    // HOME
    @GetMapping("/")
    public String home() {
        return "redirect:/index";
    }

    // STATIC PAGES
    @GetMapping({
        "/admin-dashboard",
        "/doctor-dashboard",
        "/index",
        "/login",
        "/patient-dashboard",
        "/prescription",
        "/profile",
        "/register"
    })
    public String pages(HttpServletRequest request) {
        String path = request.getServletPath();
        return "views/" + path.substring(1);
    }

    // SHOW DEPARTMENTS
    @GetMapping("/departments")
    public String showDepartments(Model model) {
        model.addAttribute("departments",
                departmentRepository.findAll());

        return "views/departments";
    }

    // ADD DEPARTMENT
    @PostMapping("/departments/add")
    public String addDepartment(
            @RequestParam String name,
            @RequestParam String description,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (name == null || name.trim().isEmpty()
                || description == null || description.trim().isEmpty()) {
            return "redirect:/departments";
        }

        String departmentName = name.trim();

        if (!departmentRepository.existsByName(departmentName)) {
            Department department = new Department();
            department.setName(departmentName);
            department.setDescription(description.trim());
            departmentRepository.save(department);
        }

        return "redirect:/departments";
    }

    // REGISTER PATIENT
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

    // LOGIN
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
                return "redirect:/login";
        }
    }
 // SHOW PATIENTS
    @GetMapping("/patients")
    public String showPatients(
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<User> patients =
                userRepository.findByRoleIgnoreCase("Patient");

        model.addAttribute("patients", patients);

        return "views/patients";
    }

    // SHOW DOCTORS
    @GetMapping("/doctors")
    public String showDoctors(
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<User> doctors =
                userRepository.findByRoleIgnoreCase("Doctor");

        model.addAttribute("doctors", doctors);

        return "views/doctors";
    }

    // ADD DOCTOR PAGE
    @GetMapping("/doctors/add")
    public String showAddDoctor(HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        return "views/add-doctor";
    }

    // SAVE NEW DOCTOR
    @PostMapping("/doctors/add")
    public String addDoctor(
            @RequestParam String name,
            @RequestParam String gender,
            @RequestParam String address,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String password,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (userRepository.existsByEmail(email.trim())) {
            model.addAttribute("error", "Email already registered!");
            return "views/add-doctor";
        }

        User doctor = new User();

        doctor.setName(name.trim());
        doctor.setGender(gender);
        doctor.setAddress(address.trim());
        doctor.setEmail(email.trim());
        doctor.setPhone(phone.trim());
        doctor.setPassword(passwordEncoder.encode(password));
        doctor.setRole("Doctor");

        userRepository.save(doctor);

        return "redirect:/doctors";
    }

    // EDIT DOCTOR PAGE
    @GetMapping("/doctors/edit/{id}")
    public String editDoctor(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(id).orElse(null);

        if (doctor == null
                || !"Doctor".equalsIgnoreCase(doctor.getRole())) {
            return "redirect:/doctors";
        }

        model.addAttribute("doctor", doctor);

        return "views/edit-doctor";
    }

    // UPDATE DOCTOR
    @PostMapping("/doctors/update/{id}")
    public String updateDoctor(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String gender,
            @RequestParam String address,
            @RequestParam String email,
            @RequestParam String phone,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(id).orElse(null);

        if (doctor == null
                || !"Doctor".equalsIgnoreCase(doctor.getRole())) {
            return "redirect:/doctors";
        }

        User existingUser = userRepository.findByEmail(email.trim())
                .orElse(null);

        if (existingUser != null && existingUser.getId() != id) {
            return "redirect:/doctors/edit/" + id;
        }

        doctor.setName(name.trim());
        doctor.setGender(gender);
        doctor.setAddress(address.trim());
        doctor.setEmail(email.trim());
        doctor.setPhone(phone.trim());

        userRepository.save(doctor);

        return "redirect:/doctors";
    }

    // DELETE DOCTOR
    @PostMapping("/doctors/delete/{id}")
    public String deleteDoctor(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(id).orElse(null);

        if (doctor != null
                && "Doctor".equalsIgnoreCase(doctor.getRole())) {
            userRepository.delete(doctor);
        }

        return "redirect:/doctors";
    }

    // SHOW APPOINTMENT PAGE
    @GetMapping("/appointment")
    public String showAppointment(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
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

    // BOOK APPOINTMENT
    @PostMapping("/appointment")
    public String bookAppointment(
            @RequestParam String doctorName,
            @RequestParam String department,
            @RequestParam String appointmentDate,
            @RequestParam String appointmentTime,
            HttpServletRequest request) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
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

    // MY APPOINTMENTS
    @GetMapping("/my-appointments")
    public String myAppointments(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
            return "redirect:/login";
        }

        model.addAttribute("appointments",
                appointmentRepository.findByPatient_Id(patientId));

        return "views/my-appointments";
    }

    // MEDICAL RECORDS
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

    // BILLING
    @GetMapping("/billing")
    public String showBilling(
            HttpServletRequest request, Model model) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
            return "redirect:/login";
        }

        model.addAttribute("bills",
                billingRepository.findByPatient_Id(patientId));

        return "views/billing";
    }

    // DEMO PAYMENT ONLY
    @PostMapping("/demo-pay/{billId}")
    public String demoPay(
            @PathVariable Integer billId,
            HttpServletRequest request) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null || !isPatient(request)) {
            return "redirect:/login";
        }

        Billing bill = billingRepository.findById(billId).orElse(null);

        if (bill == null || bill.getPatient() == null
                || bill.getPatient().getId() != patientId) {
            return "redirect:/billing";
        }

        if ("Pending".equalsIgnoreCase(bill.getStatus())) {
            bill.setStatus("Demo Paid");
            bill.setPaymentMode("DEMO");
            billingRepository.save(bill);
        }

        return "redirect:/billing";
    }

    // GENERATE BILL PAGE
    @GetMapping("/generate-bill")
    public String showGenerateBill(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request) && !isDoctor(request)) {
            return "redirect:/login";
        }

        List<User> patients =
                userRepository.findByRoleIgnoreCase("Patient");

        model.addAttribute("patients", patients);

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

        User patient = userRepository.findById(patientId).orElse(null);

        if (patient == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {
            return "redirect:/generate-bill";
        }

        Billing bill = new Billing();

        bill.setPatient(patient);
        bill.setService(service);
        bill.setAmount(amount);
        bill.setStatus(status);
        bill.setBillDate(java.time.LocalDate.now());

        billingRepository.save(bill);

        return "redirect:/generate-bill";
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
            @RequestParam String doctorName,
            @RequestParam String diagnosis,
            @RequestParam String recordDate,
            @RequestParam String notes,
            HttpServletRequest request) {

        if (!isDoctor(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(patientId).orElse(null);

        if (patient == null
                || !"Patient".equalsIgnoreCase(patient.getRole())) {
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

    // DELETE DEPARTMENT
    @PostMapping("/departments/delete/{id}")
    public String deleteDepartment(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (departmentRepository.existsById(id)) {
            departmentRepository.deleteById(id);
        }

        return "redirect:/departments";
    }

    // EDIT DEPARTMENT PAGE
    @GetMapping("/departments/edit/{id}")
    public String editDepartment(
            @PathVariable Integer id,
            Model model,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        Department department = departmentRepository.findById(id)
                .orElse(null);

        if (department == null) {
            return "redirect:/departments";
        }

        model.addAttribute("department", department);

        return "views/edit-department";
    }

    // UPDATE DEPARTMENT
    @PostMapping("/departments/update/{id}")
    public String updateDepartment(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String description,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        Department department = departmentRepository.findById(id)
                .orElse(null);

        if (department == null
                || name.trim().isEmpty()
                || description.trim().isEmpty()) {
            return "redirect:/departments";
        }

        department.setName(name.trim());
        department.setDescription(description.trim());

        departmentRepository.save(department);

        return "redirect:/departments";
    }

    // LOGOUT
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/login";
    }

    // ROLE CHECKS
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
}
