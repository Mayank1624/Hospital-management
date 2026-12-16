package com.rest.springboot.controller;

import java.util.List;

import com.rest.springboot.dao.BillingRepository;
import com.rest.springboot.dao.UserRepository;
import com.rest.springboot.dao.AppointmentRepository;
import com.rest.springboot.dao.MedicalRecordRepository;
import com.rest.springboot.dao.DepartmentRepository;
import com.rest.springboot.dao.PrescriptionRepository;

import com.rest.springboot.entity.Billing;
import com.rest.springboot.entity.User;
import com.rest.springboot.entity.Appointment;
import com.rest.springboot.entity.MedicalRecord;
import com.rest.springboot.entity.Department;
import com.rest.springboot.entity.Prescription;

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
    private final PrescriptionRepository prescriptionRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserController(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            MedicalRecordRepository medicalRecordRepository,
            BillingRepository billingRepository,
            DepartmentRepository departmentRepository,
            PrescriptionRepository prescriptionRepository){
    		

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.billingRepository = billingRepository;
        this.departmentRepository = departmentRepository;
        this.prescriptionRepository = prescriptionRepository;
    }

    // HOME
    @GetMapping("/")
    public String home() {
        return "redirect:/index";
    }

 // STATIC PAGES
    @GetMapping({
        "/index",
        "/login"
    })
    public String pages(HttpServletRequest request) {
        String path = request.getServletPath();
        return "views/" + path.substring(1);
    }

    // PATIENT REGISTRATION PAGE
    @GetMapping("/register")
    public String showRegisterPage(Model model) {

        User user = new User();
        user.setEmail("");

        model.addAttribute("user", user);

        return "views/register";
    }
//VIEW PROFILE
@GetMapping("/profile")
public String showProfile(
      HttpServletRequest request,
      Model model) {

  Integer userId = (Integer) request.getSession()
          .getAttribute("loggedInUser");

  if (userId == null) {
      return "redirect:/login";
  }

  User user = userRepository.findById(userId)
          .orElse(null);

  if (user == null) {
      request.getSession().invalidate();
      return "redirect:/login";
  }

  model.addAttribute("user", user);

  return "views/profile";
}

//UPDATE PROFILE
@PostMapping("/profile/update")
public String updateProfile(
     @RequestParam String name,
     @RequestParam String phone,
     @RequestParam String gender,
     @RequestParam String address,
     HttpServletRequest request) {

 Integer userId = (Integer) request.getSession()
         .getAttribute("loggedInUser");

 if (userId == null) {
     return "redirect:/login";
 }

 User user = userRepository.findById(userId)
         .orElse(null);

 if (user == null) {
     request.getSession().invalidate();
     return "redirect:/login";
 }

 if (name.trim().isEmpty()
         || phone.trim().isEmpty()
         || gender.trim().isEmpty()
         || address.trim().isEmpty()) {
     return "redirect:/profile?error=empty";
 }

 user.setName(name.trim());
 user.setPhone(phone.trim());
 user.setGender(gender.trim());
 user.setAddress(address.trim());

 userRepository.save(user);

 return "redirect:/profile?updated=true";
}

//PATIENT DASHBOARD
@GetMapping("/patient-dashboard")
public String patientDashboard(
      HttpServletRequest request,
      Model model) {

  if (!isPatient(request)) {
      return "redirect:/login";
  }

  Integer patientId = (Integer) request.getSession()
          .getAttribute("loggedInUser");

  User patient = userRepository.findById(patientId)
          .orElse(null);

  if (patient == null) {
      request.getSession().invalidate();
      return "redirect:/login";
  }

  model.addAttribute("patientName", patient.getName());

  return "views/patient-dashboard";
}

 // ADMIN DASHBOARD WITH LIVE STATISTICS
 @GetMapping("/admin-dashboard")
 public String adminDashboard(
         HttpServletRequest request,
         Model model) {

     if (!isAdmin(request)) {
         return "redirect:/login";
     }

     long totalPatients =
             userRepository.findByRoleIgnoreCase("Patient").size();

     long totalDoctors =
             userRepository.findByRoleIgnoreCase("Doctor").size();

     long totalAppointments =
             appointmentRepository.count();

     long totalDepartments =
             departmentRepository.count();

     model.addAttribute("totalPatients", totalPatients);
     model.addAttribute("totalDoctors", totalDoctors);
     model.addAttribute("totalAppointments", totalAppointments);
     model.addAttribute("totalDepartments", totalDepartments);
  // RECENT 5 APPOINTMENTS
     List<Appointment> recentAppointments =
             appointmentRepository.findTop5ByOrderByIdDesc();

     model.addAttribute("recentAppointments", recentAppointments);

     System.out.println("Recent Appointments Count: " + recentAppointments.size());
     return "views/admin-dashboard";
 }
//DOCTOR APPOINTMENTS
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

//UPDATE APPOINTMENT STATUS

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

 if (appointment == null ||
         !appointment.getDoctorName()
                 .equalsIgnoreCase(doctor.getName())) {
     return "redirect:/doctor-appointments";
 }

 if (!status.equals("CONFIRMED") &&
         !status.equals("COMPLETED") &&
         !status.equals("CANCELLED")) {
     return "redirect:/doctor-appointments";
 }

 appointment.setStatus(status);
 appointmentRepository.save(appointment);

 return "redirect:/doctor-appointments";
}

//PATIENT DOCTORS LIST
@GetMapping("/patient-doctors")
public String patientDoctors(
     HttpServletRequest request,
     Model model) {

 if (!isPatient(request)) {
     return "redirect:/login";
 }

 List<User> doctors =
         userRepository.findByRoleIgnoreCase("Doctor");

 model.addAttribute("doctors", doctors);

 return "views/patient-doctors";
}

//DOCTOR DASHBOARD WITH DOCTOR-WISE STATISTICS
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

 long totalAppointments =
         appointmentRepository
         .countByDoctorNameContainingIgnoreCase(doctor.getName());

 long totalPatients =
         appointmentRepository
         .findByDoctorNameContainingIgnoreCase(doctor.getName())
         .stream()
         .filter(a -> a.getPatient() != null)
         .map(a -> a.getPatient().getId())
         .distinct()
         .count();

 model.addAttribute("totalPatients", totalPatients);
 model.addAttribute("totalAppointments", totalAppointments);
 model.addAttribute("doctorName", doctor.getName());
 return "views/doctor-dashboard";
}
//DOCTOR'S PATIENT LIST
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

 List<User> patients = appointmentRepository
	        .findByDoctorNameContainingIgnoreCase(doctor.getName())
	        .stream()
	        .filter(a -> a.getPatient() != null)
	        .map(a -> a.getPatient())
	        .collect(java.util.stream.Collectors.toMap(
	                User::getId,
	                p -> p,
	                (first, second) -> first,
	                java.util.LinkedHashMap::new
	        ))
	        .values()
	        .stream()
	        .toList();

 model.addAttribute("patients", patients);

 return "views/doctor-patients";
}
@GetMapping("/departments")
public String showDepartments(
        HttpServletRequest request,
        Model model) {

    if (!isAdmin(request)) {
        return "redirect:/login";
    }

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

    	User user = userRepository.findByEmail(email.trim()).orElse(null);

        if (user == null
                || !passwordEncoder.matches(password, user.getPassword())
                || !role.equalsIgnoreCase(user.getRole())) {

            model.addAttribute("error",
                    "Invalid email, password or role!");

            return "views/login";
        }

        request.getSession().setAttribute("loggedInUser", user.getId());
        System.out.println("Logged-in Doctor/User: " + user.getName()
        + " | ID: " + user.getId()
        + " | Email: " + user.getEmail());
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


    // SHOW AND SEARCH PATIENTS
    @GetMapping("/patients")
    public String showPatients(
            @RequestParam(required = false, defaultValue = "") String keyword,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<User> patients;

        if (keyword.trim().isEmpty()) {

            patients = userRepository.findByRoleIgnoreCase("Patient");

        } else {

            patients = new java.util.ArrayList<>();

            patients.addAll(
                userRepository.findByRoleIgnoreCaseAndNameContainingIgnoreCase(
                    "Patient", keyword.trim()
                )
            );

            for (User patient :
                    userRepository.findByRoleIgnoreCaseAndPhoneContaining(
                        "Patient", keyword.trim()
                    )) {

                if (!patients.contains(patient)) {
                    patients.add(patient);
                }
            }
        }

        model.addAttribute("patients", patients);
        model.addAttribute("keyword", keyword);

        return "views/patients";
    }


    // EDIT PATIENT PAGE
    @GetMapping("/patients/edit/{id}")
    public String editPatient(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (patient == null ||
                !"Patient".equalsIgnoreCase(patient.getRole())) {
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
            @RequestParam String gender,
            @RequestParam String address,
            @RequestParam String email,
            @RequestParam String phone,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (patient == null ||
                !"Patient".equalsIgnoreCase(patient.getRole())) {
            return "redirect:/patients";
        }

        User existingUser = userRepository.findByEmail(email.trim())
                .orElse(null);

        if (existingUser != null &&
                existingUser.getId() != id) {
            return "redirect:/patients/edit/" + id;
        }

        patient.setName(name.trim());
        patient.setGender(gender);
        patient.setAddress(address.trim());
        patient.setEmail(email.trim());
        patient.setPhone(phone.trim());

        userRepository.save(patient);

        return "redirect:/patients";
    }


    // DELETE PATIENT
    @PostMapping("/patients/delete/{id}")
    public String deletePatient(
            @PathVariable Integer id,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        User patient = userRepository.findById(id).orElse(null);

        if (patient == null ||
                !"Patient".equalsIgnoreCase(patient.getRole())) {
            return "redirect:/patients";
        }

        long appointments =
                appointmentRepository.countByPatient_Id(id);

        long records =
                medicalRecordRepository.countByPatient_Id(id);

        long bills =
                billingRepository.countByPatient_Id(id);

        // Do not delete patient if linked records exist
        if (appointments > 0 || records > 0 || bills > 0) {
            return "redirect:/patients?error=linkedRecords";
        }

        userRepository.delete(patient);

        return "redirect:/patients?deleted=true";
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
    public String showAddDoctor(
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        model.addAttribute("departments",
                departmentRepository.findAll());

        return "views/add-doctor";
    }

    // SAVE NEW DOCTOR

 // SAVE NEW DOCTOR
 @PostMapping("/doctors/add")
 public String addDoctor(
         @RequestParam String name,
         @RequestParam String gender,
         @RequestParam String address,
         @RequestParam String email,
         @RequestParam String phone,
         @RequestParam String password,
         @RequestParam Integer departmentId,
         HttpServletRequest request,
         Model model) {

     if (!isAdmin(request)) {
         return "redirect:/login";
     }

     Department department = departmentRepository
             .findById(departmentId)
             .orElse(null);

     if (department == null) {
         return "redirect:/doctors/add";
     }

     if (userRepository.existsByEmail(email.trim())) {

         model.addAttribute("error", "Email already registered!");

         model.addAttribute("departments",
                 departmentRepository.findAll());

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
     doctor.setDepartment(department);

     userRepository.save(doctor);

     return "redirect:/doctors";
 }


    // EDIT DOCTOR PAGE
//EDIT DOCTOR PAGE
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

  model.addAttribute("departments",
          departmentRepository.findAll());

  return "views/edit-doctor";
}


//UPDATE DOCTOR
@PostMapping("/doctors/update/{id}")
public String updateDoctor(
     @PathVariable Integer id,
     @RequestParam String name,
     @RequestParam String gender,
     @RequestParam String address,
     @RequestParam String email,
     @RequestParam String phone,
     @RequestParam(required = false, defaultValue = "") String password,
     @RequestParam Integer departmentId,
     HttpServletRequest request) {

 if (!isAdmin(request)) {
     return "redirect:/login";
 }

 User doctor = userRepository.findById(id).orElse(null);

 if (doctor == null ||
         !"Doctor".equalsIgnoreCase(doctor.getRole())) {
     return "redirect:/doctors";
 }

 // Check duplicate email
 User existingUser = userRepository.findByEmail(email.trim())
         .orElse(null);

 if (existingUser != null &&
	        existingUser.getId() != doctor.getId()) {
     return "redirect:/doctors/edit/" + id;
 }

 // Find selected department
 Department department = departmentRepository
         .findById(departmentId)
         .orElse(null);

 if (department == null) {
     return "redirect:/doctors/edit/" + id;
 }

 // Update doctor details
 doctor.setName(name.trim());
 doctor.setGender(gender);
 doctor.setAddress(address.trim());
 doctor.setEmail(email.trim());
 doctor.setPhone(phone.trim());
 if (password != null && !password.trim().isEmpty()) {
	    doctor.setPassword(passwordEncoder.encode(password.trim()));
	}
 doctor.setDepartment(department);

 userRepository.save(doctor);

 return "redirect:/doctors";
}


//DELETE DOCTOR
@PostMapping("/doctors/delete/{id}")
public String deleteDoctor(
     @PathVariable Integer id,
     HttpServletRequest request) {
	System.out.println("DELETE DOCTOR REQUEST RECEIVED: " + id);
 if (!isAdmin(request)) {
     return "redirect:/login";
 }

 User doctor = userRepository.findById(id).orElse(null);

 if (doctor == null
         || !"Doctor".equalsIgnoreCase(doctor.getRole())) {
     return "redirect:/doctors";
 }

 String doctorName = doctor.getName();

 long appointments =
         appointmentRepository
         .countByDoctorNameContainingIgnoreCase(doctorName);

 long records =
         medicalRecordRepository
         .countByDoctorNameIgnoreCase(doctorName);

 long prescriptions =
         prescriptionRepository
         .countByDoctorNameIgnoreCase(doctorName);
 System.out.println("Appointments: " + appointments);
 System.out.println("Medical Records: " + records);
 System.out.println("Prescriptions: " + prescriptions);

 if (appointments > 0 || records > 0 || prescriptions > 0) {
     return "redirect:/doctors?error=linkedRecords";
 }

 userRepository.delete(doctor);

 return "redirect:/doctors?deleted=true";
}


    // ADMIN - SHOW AND SEARCH APPOINTMENTS
    @GetMapping("/appointments")
    public String showAllAppointments(
            @RequestParam(required = false, defaultValue = "") String keyword,
            HttpServletRequest request,
            Model model) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        List<Appointment> appointments;

        if (keyword.trim().isEmpty()) {

            appointments = appointmentRepository.findAll();

        } else {

            appointments = new java.util.ArrayList<>();

            appointments.addAll(
                appointmentRepository
                    .findByPatient_NameContainingIgnoreCase(keyword)
            );

            for (Appointment appointment :
                    appointmentRepository
                        .findByDoctorNameContainingIgnoreCase(keyword)) {

                if (!appointments.contains(appointment)) {
                    appointments.add(appointment);
                }
            }

            try {
                int id = Integer.parseInt(keyword);

                appointmentRepository.findById(id).ifPresent(appointment -> {
                    if (!appointments.contains(appointment)) {
                        appointments.add(appointment);
                    }
                });

            } catch (NumberFormatException e) {
                // Search keyword is not an ID
            }
        }

        model.addAttribute("appointments", appointments);
        model.addAttribute("keyword", keyword);

        return "views/appointments";
    }

 // SHOW APPOINTMENT PAGE
    @GetMapping("/appointment")
    public String showAppointment(
            @RequestParam(required = false) String doctorName,
            HttpServletRequest request,
            Model model) {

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

        model.addAttribute("doctors",
                userRepository.findByRoleIgnoreCase("Doctor"));

        model.addAttribute("selectedDoctorName", doctorName);

        return "views/appointment";
    }

    // ADMIN - EDIT APPOINTMENT PAGE
    @GetMapping("/appointments/edit/{id}")
    public String editAppointment(
            @PathVariable int id,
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

    // ADMIN - UPDATE APPOINTMENT
    @PostMapping("/appointments/update/{id}")
    public String updateAppointment(
            @PathVariable int id,
            @RequestParam String doctorName,
            @RequestParam String department,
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

        appointment.setDoctorName(doctorName);
        appointment.setDepartment(department);
        appointment.setAppointmentDate(
                java.time.LocalDate.parse(appointmentDate));
        appointment.setAppointmentTime(
                java.time.LocalTime.parse(appointmentTime));
        appointment.setStatus(status);

        appointmentRepository.save(appointment);

        return "redirect:/appointments";
    }

    
 // ADMIN - DELETE APPOINTMENT
    @PostMapping("/delete-appointment/{id}")
    public String deleteAppointment(
            @PathVariable int id,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return "redirect:/login";
        }

        appointmentRepository.deleteById(id);

        return "redirect:/appointments";
    }
    
    // BOOK APPOINTMENT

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

        User patient = userRepository.findById(patientId)
                .orElse(null);

        if (patient == null) {
            request.getSession().invalidate();
            return "redirect:/login";
        }

        // Verify doctor belongs to selected department
        User doctor = userRepository
                .findByNameIgnoreCaseAndRoleIgnoreCaseAndDepartment_Name(
                        doctorName.trim(),
                        "Doctor",
                        department.trim())
                .orElse(null);

        if (doctor == null) {
            return "redirect:/appointment?error=invalidDoctor";
        }
     // Check duplicate doctor appointment
        java.time.LocalDate date =
                java.time.LocalDate.parse(appointmentDate);

        java.time.LocalTime time =
                java.time.LocalTime.parse(appointmentTime);

        boolean alreadyBooked =
                appointmentRepository
                .existsByDoctorNameIgnoreCaseAndAppointmentDateAndAppointmentTime(
                        doctor.getName(), date, time);

        if (alreadyBooked) {
            return "redirect:/appointment?error=slotBooked";
        }
        
        Appointment appointment = new Appointment();

        appointment.setPatient(patient);
        appointment.setDoctorName(doctor.getName());
        appointment.setDepartment(department);

        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(time);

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

        User doctor = userRepository.findById(doctorId).orElse(null);
        User patient = userRepository.findById(patientId).orElse(null);

        if (doctor == null || patient == null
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
        prescription.setPrescriptionDate(java.time.LocalDate.now());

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

        if (!departmentRepository.existsById(id)) {
            return "redirect:/departments";
        }

        long assignedUsers = userRepository.countByDepartment_Id(id);

        if (assignedUsers > 0) {
            return "redirect:/departments?error=linkedDoctors";
        }

        departmentRepository.deleteById(id);

        return "redirect:/departments?deleted=true";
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
