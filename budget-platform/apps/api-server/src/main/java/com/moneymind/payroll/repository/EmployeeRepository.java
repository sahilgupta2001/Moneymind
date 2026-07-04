package com.moneymind.payroll.repository;

import com.moneymind.payroll.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByUserIdOrderByNameAsc(Long userId);
    Optional<Employee> findByIdAndUserId(Long id, Long userId);
}
