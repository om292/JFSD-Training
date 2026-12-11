package com.training.employeemanagement.repository;

import com.training.employeemanagement.model.Employee;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends MongoRepository<Employee, Integer> {
    Optional<Employee> findByEmailIgnoreCase(String email);
    Optional<Employee> findByMobileNumber(String mobileNumber);
    List<Employee> findByDepartment(String department);
    List<Employee> findByEmploymentType(String employmentType);
}
