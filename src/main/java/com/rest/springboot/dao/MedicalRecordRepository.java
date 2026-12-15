
package com.rest.springboot.dao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.MedicalRecord;

public interface MedicalRecordRepository
        extends JpaRepository<MedicalRecord, Integer> {

    List<MedicalRecord> findByPatient_Id(Integer patientId);

    // Count patient medical records
    long countByPatient_Id(Integer patientId);
    
    long countByDoctorNameIgnoreCase(String doctorName);
}
