
package com.rest.springboot.dao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.Billing;

public interface BillingRepository
        extends JpaRepository<Billing, Integer> {

    List<Billing> findByPatient_Id(Integer patientId);

    // Count patient bills
    long countByPatient_Id(Integer patientId);
}
