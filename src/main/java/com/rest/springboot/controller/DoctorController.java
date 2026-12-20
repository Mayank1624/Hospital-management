
package com.rest.springboot.controller;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class DoctorController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;

    public DoctorController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
    }

    private boolean isDoctor(HttpServletRequest request) {
        String role = (String) request.getSession()
                .getAttribute("userRole");

        return role != null && role.equalsIgnoreCase("Doctor");
    }

    // DOCTOR APPOINTMENTS
    @GetMapping("/doctor-appointments")
    public String doctorAppointments(
            HttpServletRequest request,
            Model model) {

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

        if (doctor == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        List<Appointment> appointments =
                appointmentRepository
                .findByDoctorNameContainingIgnoreCase(doctor.getName());

        model.addAttribute("appointments", appointments);

        return "views/doctor-appointments";
    }

    // UPDATE APPOINTMENT STATUS
    @PostMapping("/update-appointment-status")
    public String updateAppointmentStatus(
            @RequestParam Integer appointmentId,
            @RequestParam String status,
            HttpServletRequest request) {

        if (!isDoctor(request)) {
            return "redirect:/login";
        }

        Integer doctorId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (doctorId == null) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(doctorId)
                .orElse(null);

        if (doctor == null) {
            return "redirect:/login";
        }

        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElse(null);

        if (appointment == null
                || appointment.getDoctorName() == null
                || !appointment.getDoctorName()
                        .equalsIgnoreCase(doctor.getName())) {
            return "redirect:/doctor-appointments";
        }

        if (!status.equals("CONFIRMED")
                && !status.equals("COMPLETED")
                && !status.equals("CANCELLED")) {
            return "redirect:/doctor-appointments";
        }

        appointment.setStatus(status);
        appointmentRepository.save(appointment);

        return "redirect:/doctor-appointments";
    }

    // DOCTOR DASHBOARD
    @GetMapping("/doctor-dashboard")
    public String doctorDashboard(
            HttpServletRequest request,
            Model model) {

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

        if (doctor == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        List<Appointment> appointments =
                appointmentRepository
                .findByDoctorNameContainingIgnoreCase(doctor.getName());

        long totalAppointments = appointments.size();

        long totalPatients = appointments.stream()
                .filter(a -> a.getPatient() != null)
                .map(a -> a.getPatient().getId())
                .distinct()
                .count();

        model.addAttribute("totalPatients", totalPatients);
        model.addAttribute("totalAppointments", totalAppointments);
        model.addAttribute("doctorName", doctor.getName());

        return "views/doctor-dashboard";
    }

    // DOCTOR PATIENT LIST
    @GetMapping("/doctor-patients")
    public String doctorPatients(
            HttpServletRequest request,
            Model model) {

        if (!isDoctor(request)) {
            return "redirect:/login";
        }

        Integer doctorId = (Integer) request.getSession()
                .getAttribute("loggedInUser");

        if (doctorId == null) {
            return "redirect:/login";
        }

        User doctor = userRepository.findById(doctorId)
                .orElse(null);

        if (doctor == null) {
            return "redirect:/login";
        }

        List<Appointment> appointments =
                appointmentRepository
                .findByDoctorNameContainingIgnoreCase(doctor.getName());

        Map<Integer, User> uniquePatients = new LinkedHashMap<>();

        for (Appointment appointment : appointments) {
            if (appointment.getPatient() != null) {
                User patient = appointment.getPatient();
                uniquePatients.put(patient.getId(), patient);
            }
        }

        List<User> patients = List.copyOf(uniquePatients.values());

        model.addAttribute("patients", patients);

        return "views/doctor-patients";
    }
}
