
package com.rest.springboot;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.rest.springboot.dao.DepartmentRepository;
import com.rest.springboot.entity.Department;

@Component
public class CreateDefaultDepartments implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;

    public CreateDefaultDepartments(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Override
    public void run(String... args) {

        addDepartment("Cardiology", "Heart related treatment.");

        addDepartment("Dermatology", "Skin related treatment.");

        addDepartment("General Medicine", "General health consultation.");
    }

    private void addDepartment(String name, String description) {

        if (!departmentRepository.existsByName(name)) {

            Department department = new Department();

            department.setName(name);
            department.setDescription(description);

            departmentRepository.save(department);
        }
    }
}

