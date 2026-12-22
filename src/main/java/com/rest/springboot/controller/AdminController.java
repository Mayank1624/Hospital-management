package com.rest.springboot.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.dao.DepartmentRepository;
import com.rest.springboot.dao.MedicalRecordRepository;
import com.rest.springboot.dao.BillingRepository;
import com.rest.springboot.dao.PrescriptionRepository;

import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;
import com.rest.springboot.entity.Department;

@Controller
public class AdminController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final DepartmentRepository departmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final BillingRepository billingRepository;
    private final PrescriptionRepository prescriptionRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AdminController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            DepartmentRepository departmentRepository,
            MedicalRecordRepository medicalRecordRepository,
            BillingRepository billingRepository,
            PrescriptionRepository prescriptionRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.departmentRepository = departmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.billingRepository = billingRepository;
        this.prescriptionRepository = prescriptionRepository;
    }

    // CHECK ADMIN
    private boolean isAdmin(HttpServletRequest request) {
        return "Admin".equalsIgnoreCase(
                (String) request.getSession().getAttribute("userRole"));
    }

    // CHECK PATIENT
    private boolean isPatient(User user) {
        return user != null
                && "Patient".equalsIgnoreCase(user.getRole());
    }

    // CHECK DOCTOR
    private boolean isDoctor(User user) {
        return user != null
                && "Doctor".equalsIgnoreCase(user.getRole());
    }

    // ADMIN DASHBOARD
    @GetMapping("/admin-dashboard")
    public String adminDashboard(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("totalPatients",
                userRepository.findByRoleIgnoreCase("Patient").size());

        model.addAttribute("totalDoctors",
                userRepository.findByRoleIgnoreCase("Doctor").size());

        model.addAttribute("totalAppointments",
                appointmentRepository.count());

        model.addAttribute("totalDepartments",
                departmentRepository.count());

        model.addAttribute("recentAppointments",
                appointmentRepository.findTop5ByOrderByIdDesc());

        return "views/admin-dashboard";
    }

    // PATIENT LIST
    @GetMapping("/patients")
    public String patients(
            @RequestParam(required = false) String keyword,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<User> patients;

        if (keyword == null || keyword.trim().isEmpty()) {
            patients = userRepository.findByRoleIgnoreCase("Patient");
        } else {
            patients = userRepository
                    .findByRoleIgnoreCaseAndNameContainingIgnoreCase(
                            "Patient", keyword.trim());

            patients.addAll(userRepository
                    .findByRoleIgnoreCaseAndPhoneContaining(
                            "Patient", keyword.trim()));
        }

        model.addAttribute("patients", patients);
        model.addAttribute("keyword", keyword);

        return "views/patients";
    }

    // EDIT PATIENT
    @GetMapping("/patients/edit/{id}")
    public String editPatient(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (!isPatient(patient)) {
            return "redirect:/patients";
        }

        model.addAttribute("patient", patient);

        return "views/edit-patient";
    }

    // UPDATE PATIENT
    @PostMapping("/patients/update/{id}")
    public String updatePatient(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String gender,
            @RequestParam String address,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (!isPatient(patient)) {
            return "redirect:/patients";
        }

        User existingUser =
                userRepository.findByEmail(email.trim()).orElse(null);

        if (existingUser != null
                && !Objects.equals(
                        existingUser.getId(), patient.getId())) {

            return "redirect:/patients?error=emailExists";
        }

        patient.setName(name);
        patient.setEmail(email.trim());
        patient.setPhone(phone);
        patient.setGender(gender);
        patient.setAddress(address);

        userRepository.save(patient);

        return "redirect:/patients?updated=true";
    }

    // DELETE PATIENT
    @PostMapping("/patients/delete/{id}")
    public String deletePatient(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (!isPatient(patient)) {
            return "redirect:/patients";
        }

        if (appointmentRepository.countByPatient_Id(id) > 0
                || medicalRecordRepository.countByPatient_Id(id) > 0
                || billingRepository.countByPatient_Id(id) > 0
                || !prescriptionRepository.findByPatient_Id(id).isEmpty()) {

            return "redirect:/patients?error=linkedRecords";
        }

        userRepository.delete(patient);

        return "redirect:/patients?deleted=true";
    }

    // DOCTORS LIST
    @GetMapping("/doctors")
    public String doctors(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("doctors",
                userRepository.findByRoleIgnoreCase("Doctor"));

        return "views/doctors";
    }

    // ADD DOCTOR PAGE
    @GetMapping("/doctors/add")
    public String addDoctorPage(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("departments", departmentRepository.findAll());

        return "views/add-doctor";
    }

    // SAVE DOCTOR
    @PostMapping("/doctors/add")
    public String addDoctor(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String gender,
            @RequestParam String address,
            @RequestParam String password,
            @RequestParam Integer departmentId,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (userRepository.existsByEmail(email.trim())) {
            return "redirect:/doctors/add?error=emailExists";
        }

        Department department =
                departmentRepository.findById(departmentId).orElse(null);

        if (department == null) {
            return "redirect:/doctors/add?error=invalidDepartment";
        }

        User doctor = new User();

        doctor.setName(name);
        doctor.setEmail(email.trim());
        doctor.setPhone(phone);
        doctor.setGender(gender);
        doctor.setAddress(address);
        doctor.setPassword(passwordEncoder.encode(password));
        doctor.setRole("Doctor");
        doctor.setDepartment(department);

        userRepository.save(doctor);

        return "redirect:/doctors?added=true";
    }

    // EDIT DOCTOR
    @GetMapping("/doctors/edit/{id}")
    public String editDoctor(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(id).orElse(null);

        if (!isDoctor(doctor)) {
            return "redirect:/doctors";
        }

        model.addAttribute("doctor", doctor);
        model.addAttribute("departments", departmentRepository.findAll());

        return "views/edit-doctor";
    }

    // UPDATE DOCTOR
    @PostMapping("/doctors/update/{id}")
    public String updateDoctor(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String gender,
            @RequestParam String address,
            @RequestParam Integer departmentId,
            @RequestParam(required = false) String password,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(id).orElse(null);

        if (!isDoctor(doctor)) {
            return "redirect:/doctors";
        }

        User existingUser =
                userRepository.findByEmail(email.trim()).orElse(null);

        if (existingUser != null
                && !Objects.equals(
                        existingUser.getId(), doctor.getId())) {

            return "redirect:/doctors?error=emailExists";
        }

        Department department =
                departmentRepository.findById(departmentId).orElse(null);

        if (department == null) {
            return "redirect:/doctors/edit/" + id
                    + "?error=invalidDepartment";
        }

        doctor.setName(name);
        doctor.setEmail(email.trim());
        doctor.setPhone(phone);
        doctor.setGender(gender);
        doctor.setAddress(address);
        doctor.setDepartment(department);

        if (password != null && !password.trim().isEmpty()) {
            doctor.setPassword(passwordEncoder.encode(password));
        }

        userRepository.save(doctor);

        return "redirect:/doctors?updated=true";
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

        if (!isDoctor(doctor)) {
            return "redirect:/doctors";
        }

        String doctorName = doctor.getName();

        if (appointmentRepository.countByDoctorNameContainingIgnoreCase(
                    doctorName) > 0
                || medicalRecordRepository.countByDoctorNameIgnoreCase(
                    doctorName) > 0
                || prescriptionRepository.countByDoctorNameIgnoreCase(
                    doctorName) > 0) {

            return "redirect:/doctors?error=linkedRecords";
        }

        userRepository.delete(doctor);

        return "redirect:/doctors?deleted=true";
    }

    // DEPARTMENTS LIST
    @GetMapping("/departments")
    public String departments(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("departments", departmentRepository.findAll());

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

        if (departmentRepository.existsByName(name.trim())) {
            return "redirect:/departments?error=exists";
        }

        Department department = new Department();

        department.setName(name.trim());
        department.setDescription(description.trim());

        departmentRepository.save(department);

        return "redirect:/departments?added=true";
    }

    // EDIT DEPARTMENT
    @GetMapping("/departments/edit/{id}")
    public String editDepartment(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        Department department =
                departmentRepository.findById(id).orElse(null);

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

        Department department =
                departmentRepository.findById(id).orElse(null);

        if (department == null) {
            return "redirect:/departments";
        }

        department.setName(name.trim());
        department.setDescription(description.trim());

        departmentRepository.save(department);

        return "redirect:/departments?updated=true";
    }

    // DELETE DEPARTMENT
    @PostMapping("/departments/delete/{id}")
    public String deleteDepartment(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (userRepository.countByDepartment_Id(id) > 0) {
            return "redirect:/departments?error=linkedDoctors";
        }

        if (!departmentRepository.existsById(id)) {
            return "redirect:/departments";
        }

        departmentRepository.deleteById(id);

        return "redirect:/departments?deleted=true";
    }

    // APPOINTMENTS LIST AND SEARCH
    @GetMapping("/appointments")
    public String appointments(
            @RequestParam(required = false) String keyword,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<Appointment> appointments = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {

            appointments = appointmentRepository.findAll();

        } else {

            appointments.addAll(
                    appointmentRepository
                            .findByPatient_NameContainingIgnoreCase(keyword));

            for (Appointment appointment :
                    appointmentRepository
                            .findByDoctorNameContainingIgnoreCase(keyword)) {

                boolean alreadyExists = false;

                for (Appointment existing : appointments) {
                    if (Objects.equals(
                            existing.getId(), appointment.getId())) {

                        alreadyExists = true;
                        break;
                    }
                }

                if (!alreadyExists) {
                    appointments.add(appointment);
                }
            }

            try {
                Integer appointmentId =
                        Integer.parseInt(keyword.trim());

                java.util.Optional<Appointment> foundAppointment =
                        appointmentRepository.findById(appointmentId);

                if (foundAppointment.isPresent()) {

                    Appointment found = foundAppointment.get();

                    boolean alreadyExists = false;

                    for (Appointment existing : appointments) {
                        if (Objects.equals(
                                existing.getId(), found.getId())) {

                            alreadyExists = true;
                            break;
                        }
                    }

                    if (!alreadyExists) {
                        appointments.add(found);
                    }
                }

            } catch (NumberFormatException ignored) {
            }
        }

        model.addAttribute("appointments", appointments);
        model.addAttribute("keyword", keyword);

        return "views/appointments";
    }

    // EDIT APPOINTMENT
    @GetMapping("/appointments/edit/{id}")
    public String editAppointment(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        Appointment appointment =
                appointmentRepository.findById(id).orElse(null);

        if (appointment == null) {
            return "redirect:/appointments";
        }

        model.addAttribute("appointment", appointment);

        return "views/edit-appointment";
    }

    // UPDATE APPOINTMENT
    @PostMapping("/appointments/update/{id}")
    public String updateAppointment(
            @PathVariable Integer id,
            @RequestParam String appointmentDate,
            @RequestParam String appointmentTime,
            @RequestParam String status,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        Appointment appointment =
                appointmentRepository.findById(id).orElse(null);

        if (appointment == null) {
            return "redirect:/appointments";
        }

        appointment.setAppointmentDate(
                LocalDate.parse(appointmentDate));

        appointment.setAppointmentTime(
                LocalTime.parse(appointmentTime));

        appointment.setStatus(status);

        appointmentRepository.save(appointment);

        return "redirect:/appointments?updated=true";
    }

    // DELETE APPOINTMENT
    @PostMapping("/delete-appointment/{id}")
    public String deleteAppointment(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (!appointmentRepository.existsById(id)) {
            return "redirect:/appointments";
        }

        appointmentRepository.deleteById(id);

        return "redirect:/appointments?deleted=true";
    }

    // VIEW ALL PRESCRIPTIONS
    @GetMapping("/admin/prescriptions")
    public String viewAllPrescriptions(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("prescriptions",
                prescriptionRepository.findAll());

        return "views/admin-prescriptions";
    }

    // DELETE PRESCRIPTION
    @PostMapping("/admin/prescriptions/delete/{id}")
    public String deletePrescription(
            @PathVariable Integer id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        if (prescriptionRepository.existsById(id)) {
            prescriptionRepository.deleteById(id);
        }

        return "redirect:/admin/prescriptions?deleted=true";
    }

    // VIEW ALL BILLS
    @GetMapping("/admin/bills")
    public String viewAllBills(
            HttpServletRequest request, Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("bills", billingRepository.findAll());

        return "views/admin-bills";
    }
}