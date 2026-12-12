
package com.rest.springboot.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.Appointment;
import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Integer> {

    List<Appointment> findByPatient_Id(int patientId);
}

