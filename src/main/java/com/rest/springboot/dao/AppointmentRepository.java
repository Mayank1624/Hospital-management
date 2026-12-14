
package com.rest.springboot.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.Appointment;
import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Integer> {

    List<Appointment> findByPatient_Id(int patientId);

    List<Appointment> findByPatient_NameContainingIgnoreCase(String name);

    List<Appointment> findByDoctorNameContainingIgnoreCase(String doctorName);

    // Count patient appointments
    long countByPatient_Id(int patientId);

    // Count doctor appointments
    long countByDoctorNameContainingIgnoreCase(String doctorName);

    // Latest 5 appointments
    List<Appointment> findTop5ByOrderByIdDesc();
}
