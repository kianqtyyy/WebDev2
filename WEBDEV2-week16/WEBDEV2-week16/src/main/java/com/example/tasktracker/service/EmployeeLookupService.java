package com.example.tasktracker.service;

import com.example.tasktracker.model.Employee;
import com.example.tasktracker.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeLookupService {

    private final EmployeeRepository employeeRepository;

    public EmployeeLookupService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    // Deliberately non-transactional: triggers LazyInitializationException when caller reads employee.getDepartment().getName()
    public Employee getEmployeeNonTransactional(Long id) {
        return employeeRepository.findById(id).orElseThrow();
    }

    // Fix (a): wrap read + association access in @Transactional (2 queries: employee, then lazy department)
    @Transactional(readOnly = true)
    public String getDepartmentNameTransactional(Long id) {
        Employee employee = employeeRepository.findById(id).orElseThrow();
        return employee.getDepartment().getName();
    }

    // Fix (b): fetch join loads employee and department in 1 query
    public String getDepartmentNameWithJoinFetch(Long id) {
        Employee employee = employeeRepository.findByIdWithDepartment(id).orElseThrow();
        return employee.getDepartment().getName();
    }
}
