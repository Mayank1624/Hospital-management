
package com.rest.springboot.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.rest.springboot.entity.Prescription;

public interface PrescriptionRepository extends JpaRepository<Prescription, Integer> {

	List<Prescription> findByPatient_Id(Integer patientId);
	
	long countByDoctorNameIgnoreCase(String doctorName);

}

