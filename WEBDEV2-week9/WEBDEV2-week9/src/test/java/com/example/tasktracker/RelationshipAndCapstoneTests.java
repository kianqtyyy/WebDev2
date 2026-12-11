package com.example.tasktracker;

import com.example.tasktracker.model.*;
import com.example.tasktracker.repository.*;
import com.example.tasktracker.service.EmployeeLookupService;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RelationshipAndCapstoneTests {

    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private EmployeeLookupService employeeLookupService;
    @Autowired private StudentRepository studentRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private OwnerRepository ownerRepository;
    @Autowired private VeterinarianRepository veterinarianRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private TransactionTemplate transactionTemplate;

    @Test
    void task1_oneToOneAndOneToManyPersistAndLink() {
        User user = new User("kian_lab9", "kian.lab9@lorma.edu", LocalDateTime.now());
        user.setProfile(new UserProfile("BSIT-II student", "09171234567"));
        User savedUser = userRepository.save(user);
        assertNotNull(savedUser.getId());
        assertNotNull(savedUser.getProfile().getId());

        Department dept = new Department("Engineering-T1");
        dept.addEmployee(new Employee("Alice Cruz", "Developer"));
        dept.addEmployee(new Employee("Ben Santos", "QA Engineer"));
        Department savedDept = departmentRepository.save(dept);

        assertEquals(2, savedDept.getEmployees().size());
        transactionTemplate.executeWithoutResult(status -> {
            Department loaded = departmentRepository.findById(savedDept.getId()).orElseThrow();
            assertEquals(2, loaded.getEmployees().size());
            assertEquals("Engineering-T1", loaded.getEmployees().get(0).getDepartment().getName());
        });
    }

    @Test
    void task2_enrollmentAssociationEntityRejectsDuplicate() {
        Student student = studentRepository.save(new Student("Maria Clara"));
        Course course = courseRepository.save(new Course("IT201", "Web Development 2"));

        Enrollment first = enrollmentRepository.save(
                new Enrollment(student, course, LocalDate.of(2026, 9, 1), "1.25"));
        assertNotNull(first.getId());

        Enrollment duplicate = new Enrollment(student, course, LocalDate.of(2026, 9, 2), "1.50");
        assertThrows(DataIntegrityViolationException.class, () -> enrollmentRepository.saveAndFlush(duplicate));
    }

    @Test
    void task3_lazyInitializationReproducedAndFixedTwoWays() {
        Department dept = new Department("Clinic Ops");
        Employee emp = new Employee("Dr. Reyes", "Coordinator");
        dept.addEmployee(emp);
        Department savedDept = departmentRepository.save(dept);
        Long empId = savedDept.getEmployees().get(0).getId();

        // 1. Reproduce LazyInitializationException outside transaction
        Employee detachedEmp = employeeLookupService.getEmployeeNonTransactional(empId);
        LazyInitializationException lazyEx = assertThrows(LazyInitializationException.class,
                () -> detachedEmp.getDepartment().getName());
        System.out.println("OBSERVED_LAZY_EX: " + lazyEx.getClass().getName() + ": " + lazyEx.getMessage());

        // 2a. Fix via @Transactional
        assertEquals("Clinic Ops", employeeLookupService.getDepartmentNameTransactional(empId));

        // 2b. Fix via JOIN FETCH
        assertEquals("Clinic Ops", employeeLookupService.getDepartmentNameWithJoinFetch(empId));
    }

    @Test
    void task4_orphanRemovalAndSharedCourseSurvival() {
        // Safe composition: Department -> Employee with orphanRemoval=true
        Department dept = new Department("Diagnostics");
        Employee e1 = new Employee("Nurse Ana", "Tech");
        Employee e2 = new Employee("Nurse Leo", "Tech");
        dept.addEmployee(e1);
        dept.addEmployee(e2);
        Department saved = departmentRepository.save(dept);
        Long orphanId = saved.getEmployees().get(0).getId();

        transactionTemplate.executeWithoutResult(status -> {
            Department managed = departmentRepository.findById(saved.getId()).orElseThrow();
            Employee toRemove = managed.getEmployees().get(0);
            managed.removeEmployee(toRemove);
            departmentRepository.saveAndFlush(managed);
        });
        assertTrue(employeeRepository.findById(orphanId).isEmpty(), "Orphan employee must be deleted");

        // Shared reference: deleting Student must NOT delete shared Course
        Student student = studentRepository.save(new Student("Kevin Lim"));
        Course sharedCourse = courseRepository.save(new Course("IT202", "Information Management"));
        enrollmentRepository.save(new Enrollment(student, sharedCourse, LocalDate.of(2026, 9, 5), "1.50"));

        studentRepository.deleteById(student.getId());
        assertTrue(studentRepository.findById(student.getId()).isEmpty());
        assertTrue(courseRepository.findById(sharedCourse.getId()).isPresent(), "Shared Course must survive Student delete");
    }

    @Test
    void task5_capstoneVetClinicObjectGraphSmokeTest() {
        Owner owner = new Owner("kian", "kian.owner@lorma.edu", "09175551234");
        Pet pet = new Pet("MC-CAP-001", "Coco", "Dog", "Poodle");
        owner.addPet(pet);
        Owner savedOwner = ownerRepository.save(owner);

        Veterinarian vet = veterinarianRepository.save(
                new Veterinarian("VET-8801", "Dr. Elena Ramos", "Small Animals"));

        Appointment appt = appointmentRepository.save(
                new Appointment(savedOwner.getPets().get(0), vet, LocalDate.of(2026, 11, 20), "Annual Vaccination", "SCHEDULED"));

        Appointment loaded = appointmentRepository.findByIdWithDetails(appt.getId()).orElseThrow();
        assertEquals("Coco", loaded.getPet().getName());
        assertEquals("Dr. Elena Ramos", loaded.getVeterinarian().getFullName());
        assertEquals("SCHEDULED", loaded.getStatus());
    }
}
