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
        String uid = String.valueOf(System.nanoTime());
        User user = new User("kianqtyyy_" + uid, "kiandaveigh.estigoy." + uid + "@lorma.edu", LocalDateTime.now());
        user.setProfile(new UserProfile("BSIT-II student", "09171234567"));
        User savedUser = userRepository.save(user);
        assertNotNull(savedUser.getId());
        assertNotNull(savedUser.getProfile().getId());

        String deptName = "Engineering-" + uid;
        Department dept = new Department(deptName);
        dept.addEmployee(new Employee("Alice Cruz", "Developer"));
        dept.addEmployee(new Employee("Ben Santos", "QA Engineer"));
        Department savedDept = departmentRepository.save(dept);

        assertEquals(2, savedDept.getEmployees().size());
        transactionTemplate.executeWithoutResult(status -> {
            Department loaded = departmentRepository.findById(savedDept.getId()).orElseThrow();
            assertEquals(2, loaded.getEmployees().size());
            assertEquals(deptName, loaded.getEmployees().get(0).getDepartment().getName());
        });
    }

    @Test
    void task2_enrollmentAssociationEntityRejectsDuplicate() {
        String uid = String.valueOf(System.nanoTime());
        Student student = studentRepository.save(new Student("Maria Clara"));
        Course course = courseRepository.save(new Course("IT-" + uid, "Web Development 2"));

        Enrollment first = enrollmentRepository.save(
                new Enrollment(student, course, LocalDate.of(2026, 9, 1), "1.25"));
        assertNotNull(first.getId());

        Enrollment duplicate = new Enrollment(student, course, LocalDate.of(2026, 9, 2), "1.50");
        assertThrows(DataIntegrityViolationException.class, () -> enrollmentRepository.saveAndFlush(duplicate));
    }

    @Test
    void task3_lazyInitializationReproducedAndFixedTwoWays() {
        String uid = String.valueOf(System.nanoTime());
        String deptName = "Clinic Ops-" + uid;
        Department dept = new Department(deptName);
        Employee emp = new Employee("Dr. Reyes", "Coordinator");
        dept.addEmployee(emp);
        Department savedDept = departmentRepository.save(dept);
        Long empId = savedDept.getEmployees().get(0).getId();

        Employee detachedEmp = employeeLookupService.getEmployeeNonTransactional(empId);
        LazyInitializationException lazyEx = assertThrows(LazyInitializationException.class,
                () -> detachedEmp.getDepartment().getName());
        assertNotNull(lazyEx.getMessage());

        assertEquals(deptName, employeeLookupService.getDepartmentNameTransactional(empId));
        assertEquals(deptName, employeeLookupService.getDepartmentNameWithJoinFetch(empId));
    }

    @Test
    void task4_orphanRemovalAndSharedCourseSurvival() {
        String uid = String.valueOf(System.nanoTime());
        Department dept = new Department("Diagnostics-" + uid);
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

        Student student = studentRepository.save(new Student("Kevin Lim"));
        Course sharedCourse = courseRepository.save(new Course("IM-" + uid, "Information Management"));
        enrollmentRepository.save(new Enrollment(student, sharedCourse, LocalDate.of(2026, 9, 5), "1.50"));

        studentRepository.deleteById(student.getId());
        assertTrue(studentRepository.findById(student.getId()).isEmpty());
        assertTrue(courseRepository.findById(sharedCourse.getId()).isPresent(), "Shared Course must survive Student delete");
    }

    @Test
    void task5_capstoneVetClinicObjectGraphSmokeTest() {
        String uid = String.valueOf(System.nanoTime());
        Owner owner = new Owner("kianqtyyy", "kiandaveigh.estigoy." + uid + "@lorma.edu", "09175551234");
        Pet pet = new Pet("MC-CAP-" + uid, "Coco", "Dog", "Poodle");
        owner.addPet(pet);
        Owner savedOwner = ownerRepository.save(owner);

        Veterinarian vet = veterinarianRepository.save(
                new Veterinarian("VET-" + uid, "Dr. Elena Ramos", "Small Animals"));

        Appointment appt = appointmentRepository.save(
                new Appointment(savedOwner.getPets().get(0), vet, LocalDate.of(2026, 11, 20), "Annual Vaccination", "SCHEDULED"));

        Appointment loaded = appointmentRepository.findByIdWithDetails(appt.getId()).orElseThrow();
        assertEquals("Coco", loaded.getPet().getName());
        assertEquals("Dr. Elena Ramos", loaded.getVeterinarian().getFullName());
        assertEquals("SCHEDULED", loaded.getStatus());
    }
}
