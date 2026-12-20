
package com.rest.springboot.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.dao.DepartmentRepository;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;
import com.rest.springboot.entity.Department;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class PatientController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final DepartmentRepository departmentRepository;

    public PatientController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            DepartmentRepository departmentRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.departmentRepository = departmentRepository;
    }

    private boolean isPatient(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Patient");
    }

    private User getLoggedInPatient(HttpServletRequest request) {

        Integer patientId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (patientId == null) {
            return null;
        }

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null
                || patient.getRole() == null
                || !patient.getRole().equalsIgnoreCase("Patient")) {
            return null;
        }

        return patient;
    }

    private void addAppointmentFormData(
            Model model, User patient, String doctorName) {

        model.addAttribute("patient", patient);
        model.addAttribute("doctors",
                userRepository.findByRoleIgnoreCase("Doctor"));
        model.addAttribute("departments",
                departmentRepository.findAll());
        model.addAttribute("doctorName", doctorName);
    }

    // PATIENT DASHBOARD
    @GetMapping("/patient-dashboard")
    public String patientDashboard(
            HttpServletRequest request,
            Model model) {

        if (!isPatient(request)) {
            return "redirect:/login";
        }

        User patient = getLoggedInPatient(request);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        model.addAttribute("patient", patient);
        model.addAttribute("totalAppointments",
                appointmentRepository.countByPatient_Id(patient.getId()));

        return "views/patient-dashboard";
    }

    // PATIENT DOCTORS
    @GetMapping("/patient-doctors")
    public String patientDoctors(
            HttpServletRequest request,
            Model model) {

        if (!isPatient(request)) {
            return "redirect:/login";
        }

        User patient = getLoggedInPatient(request);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        List<User> doctors =
                userRepository.findByRoleIgnoreCase("Doctor");

        model.addAttribute("doctors", doctors);

        return "views/patient-doctors";
    }

    // SHOW APPOINTMENT PAGE
    @GetMapping("/appointment")
    public String showAppointmentPage(
            @RequestParam(required = false) String doctorName,
            HttpServletRequest request,
            Model model) {

        if (!isPatient(request)) {
            return "redirect:/login";
        }

        User patient = getLoggedInPatient(request);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        addAppointmentFormData(model, patient, doctorName);

        return "views/appointment";
    }

    // BOOK APPOINTMENT
    @PostMapping("/appointment")
    public String bookAppointment(
            @RequestParam String doctorName,
            @RequestParam String department,
            @RequestParam String appointmentDate,
            @RequestParam String appointmentTime,
            HttpServletRequest request,
            Model model) {

        if (!isPatient(request)) {
            return "redirect:/login";
        }

        User patient = getLoggedInPatient(request);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        if (doctorName == null || doctorName.isBlank()
                || department == null || department.isBlank()) {

            model.addAttribute("error", "Please select a doctor and department.");
            addAppointmentFormData(model, patient, doctorName);
            return "views/appointment";
        }

        User doctor = userRepository
                .findByNameIgnoreCaseAndRoleIgnoreCaseAndDepartment_Name(
                        doctorName.trim(), "Doctor", department.trim())
                .orElse(null);

        if (doctor == null) {
            model.addAttribute("error",
                    "Invalid doctor or department selected.");
            addAppointmentFormData(model, patient, doctorName);
            return "views/appointment";
        }

        LocalDate date;
        LocalTime time;

        try {
            date = LocalDate.parse(appointmentDate);
            time = LocalTime.parse(appointmentTime);

        } catch (Exception e) {

            model.addAttribute("error", "Invalid date or time.");
            addAppointmentFormData(model, patient, doctorName);
            return "views/appointment";
        }

        if (date.isBefore(LocalDate.now())
                || (date.isEqual(LocalDate.now())
                && time.isBefore(LocalTime.now()))) {

            model.addAttribute("error",
                    "Please select a future appointment date and time.");
            addAppointmentFormData(model, patient, doctorName);
            return "views/appointment";
        }

        boolean slotBooked =
                appointmentRepository
                .existsByDoctorNameIgnoreCaseAndAppointmentDateAndAppointmentTimeAndStatusNotIgnoreCase(
                        doctor.getName(), date, time, "CANCELLED");

        if (slotBooked) {

            model.addAttribute("error",
                    "This appointment slot is already booked.");
            addAppointmentFormData(model, patient, doctorName);
            return "views/appointment";
        }

        Appointment appointment = new Appointment();

        appointment.setDoctorName(doctor.getName());
        appointment.setDepartment(doctor.getDepartment().getName());
        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(time);
        appointment.setPatient(patient);
        appointment.setStatus("BOOKED");

        appointmentRepository.save(appointment);

        return "redirect:/my-appointments";
    }

    // MY APPOINTMENTS
    @GetMapping("/my-appointments")
    public String myAppointments(
            HttpServletRequest request,
            Model model) {

        if (!isPatient(request)) {
            return "redirect:/login";
        }

        User patient = getLoggedInPatient(request);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        List<Appointment> appointments =
                appointmentRepository.findByPatient_Id(patient.getId());

        model.addAttribute("appointments", appointments);

        return "views/my-appointments";
    }
}
