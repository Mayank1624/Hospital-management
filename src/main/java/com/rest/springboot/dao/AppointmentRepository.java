
package com.rest.springboot.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.Appointment;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Integer> {

    List<Appointment> findByPatient_Id(int patientId);

    List<Appointment> findByPatient_NameContainingIgnoreCase(String name);

    // Exact doctor name matching
    List<Appointment> findByDoctorNameIgnoreCase(String doctorName);

    // Existing search method (other pages may use it)
    List<Appointment> findByDoctorNameContainingIgnoreCase(String doctorName);

    // Count patient appointments
    long countByPatient_Id(int patientId);

    // Exact doctor appointment count
    long countByDoctorNameIgnoreCase(String doctorName);

    // Existing count method
    long countByDoctorNameContainingIgnoreCase(String doctorName);

    // Latest 5 appointments
    List<Appointment> findTop5ByOrderByIdDesc();

    // Check duplicate appointment slot
    boolean existsByDoctorNameIgnoreCaseAndAppointmentDateAndAppointmentTimeAndStatusNotIgnoreCase(
            String doctorName,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            String status);
}
