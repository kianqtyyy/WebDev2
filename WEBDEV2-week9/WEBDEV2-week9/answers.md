# WEBDEV2 — Lab 9: Capstone Milestone 2 — Database Integration + JPA Entity Model

**Name:** kian  
**Student ID:** 2511051  
**Repository:** https://github.com/kianqtyyy/WebDev2/tree/week9  
**Date:** 2026-12-09

---

## Task 1 — One-to-One + One-to-Many Mappings

### Entity Snippets
- **`User` (owning side of `@OneToOne`) & `UserProfile` (inverse side):**
  ```java
  // User.java
  @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
  @JoinColumn(name = "profile_id")
  private UserProfile profile;

  // UserProfile.java
  @OneToOne(mappedBy = "profile", fetch = FetchType.LAZY)
  private User user;
  ```
- **`Department` (`@OneToMany`) & `Employee` (owning `@ManyToOne`):**
  ```java
  // Department.java
  @OneToMany(mappedBy = "department", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
  private List<Employee> employees = new ArrayList<>();

  public void addEmployee(Employee employee) {
      employees.add(employee);
      employee.setDepartment(this);
  }
  public void removeEmployee(Employee employee) {
      employees.remove(employee);
      employee.setDepartment(null);
  }

  // Employee.java
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "department_id", nullable = false)
  private Department department;
  ```

### Verification Output
`RelationshipAndCapstoneTests.task1_oneToOneAndOneToManyPersistAndLink()` saved `User` (`kian_lab9`) with `UserProfile` (`profile_id` populated) and `Department` (`Engineering-T1`) with 2 `Employee`s (`Alice Cruz`, `Ben Santos`), reading back both linked sides cleanly.

---

## Task 2 — Many-to-Many Join Table + Association Entity

### Evolution Summary
1. **Commit `ab32311` (`@ManyToMany` with `student_course` join table):** `Student` held `@ManyToMany @JoinTable(name = "student_course", joinColumns = @JoinColumn(name = "student_id"), inverseJoinColumns = @JoinColumn(name = "course_id"))` and `Course` held `mappedBy = "courses"`.
2. **Commit `6c7d2bf` (Association entity `Enrollment`):** Replaced direct `@ManyToMany` with `Enrollment` carrying `enrollment_date`, `grade`, `student_id`, `course_id`, and composite unique constraint `uk_student_course`:
   ```java
   @Entity
   @Table(
       name = "enrollment",
       uniqueConstraints = @UniqueConstraint(name = "uk_student_course", columnNames = {"student_id", "course_id"})
   )
   public class Enrollment {
       @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
       private Long id;
       @Column(name = "enrollment_date", nullable = false)
       private LocalDate enrollmentDate;
       @Column(length = 10)
       private String grade;
       @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "student_id", nullable = false)
       private Student student;
       @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "course_id", nullable = false)
       private Course course;
   }
   ```

### Duplicate Rejection Output
`RelationshipAndCapstoneTests.task2_enrollmentAssociationEntityRejectsDuplicate()` inserted `(Maria Clara, IT201)` once, then rejected the duplicate `(Maria Clara, IT201)` with `DataIntegrityViolationException`:
```text
WARN org.hibernate.orm.jdbc.error : HHH000247: ErrorCode: 1062, SQLState: 23000
WARN org.hibernate.orm.jdbc.error : Duplicate entry '2-2' for key 'enrollment.uk_student_course'
```

---

## Task 3 — Fetch Strategies Experiment (`LAZY` vs `EAGER`)

### 1. Reproduced `LazyInitializationException`
Calling `employeeLookupService.getEmployeeNonTransactional(empId)` (outside a transaction, with `spring.jpa.open-in-view=false`) issued **1 SQL `SELECT`** on `employees`, and accessing `detachedEmp.getDepartment().getName()` threw:
```text
org.hibernate.LazyInitializationException: Could not initialize proxy [com.example.tasktracker.model.Department#3] - no session
```

### 2. Fixed Two Ways & SQL Query Count Comparison
- **Fix (a) — `@Transactional(readOnly = true)` (`EmployeeLookupService.getDepartmentNameTransactional`):**
  Issued **2 SQL queries**:
  1. `select e1_0.id, e1_0.department_id, e1_0.full_name, e1_0.role_title from employees e1_0 where e1_0.id=?`
  2. `select d1_0.id, d1_0.name from departments d1_0 where d1_0.id=?`
- **Fix (b) — `JOIN FETCH` (`EmployeeRepository.findByIdWithDepartment`):**
  ```java
  @Query("SELECT e FROM Employee e JOIN FETCH e.department WHERE e.id = :id")
  Optional<Employee> findByIdWithDepartment(@Param("id") Long id);
  ```
  Issued **1 SQL query**:
  1. `select e1_0.id, e1_0.department_id, d1_0.id, d1_0.name, e1_0.full_name, e1_0.role_title from employees e1_0 join departments d1_0 on d1_0.id=e1_0.department_id where e1_0.id=?`

**Observation:** Keeping `@ManyToOne` and `@OneToMany` `FetchType.LAZY` by default prevents blanket `EAGER` loading from pulling huge object graphs or causing `N+1` / Cartesian join explosions across unrelated endpoints. When a specific use case needs related data, `JOIN FETCH` fetches both tables in a single SQL statement, while `@Transactional` keeps the session open when incremental reads are appropriate.

---

## Task 4 — Cascade + `orphanRemoval` — Safe vs. Dangerous

- **Safe Composition (`Department` → `Employee`):**
  Configured `@OneToMany(mappedBy = "department", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)`. Saving `Department` cascaded inserts to both `Employee` rows; calling `managed.removeEmployee(toRemove)` + `saveAndFlush(managed)` deleted that `Employee` row (`employeeRepository.findById(orphanId).isEmpty() == true`).
- **Dangerous Shared-Reference Avoided (`Student` ↔ `Enrollment` ↔ `Course`):**
  Neither `Student.enrollments` nor `Enrollment.course` cascades `CascadeType.REMOVE` or `CascadeType.ALL` to `Course`. `RelationshipAndCapstoneTests.task4_orphanRemovalAndSharedCourseSurvival()` deleted `Student` (`Kevin Lim`), removing only his `Enrollment` row while proving the shared `Course` (`IT202`) remained present in `courses`.

---

## Task 5 — Capstone Milestone 2: Vet Clinic ERD to JPA Entity Model

### Capstone ERD & Entity Mapping Table

```text
[owners] 1 ───< 0..N [pet] 1 ───< 0..N [appointments] N >─── 1 [veterinarians]
```

| Entity Class | Table | Primary Key | Relationships, Owning Side & FK | Fetch & Cascade Justification |
|---|---|---|---|---|
| `Owner` | `owners` | `id` (`IDENTITY`) | Inverse `1:N` → `Pet` (`mappedBy = "owner"`) | `LAZY` default; `{PERSIST, MERGE}, orphanRemoval = true` so owner pets persist/merge and removed owned pets are cleaned up |
| `Pet` | `pet` | `id` (`IDENTITY`) | Owns `N:1` → `Owner` (`@JoinColumn(name = "owner_id")`); Inverse `1:N` → `Appointment` | `FetchType.LAZY` on `owner`; `{PERSIST, MERGE}` on `appointments` (never `REMOVE` shared vet records) |
| `Veterinarian` | `veterinarians` | `id` (`IDENTITY`) | Inverse `1:N` → `Appointment` (`mappedBy = "veterinarian"`) | `LAZY` default; `{PERSIST, MERGE}` only so deleting/updating doesn't wipe shared clinic appointment audit unexpectedly |
| `Appointment` | `appointments` | `id` (`IDENTITY`) | Owns `N:1` → `Pet` (`pet_id`) & `N:1` → `Veterinarian` (`vet_id`); `uk_pet_appointment_date` | `FetchType.LAZY` on both `@ManyToOne` sides (loaded via `JOIN FETCH` when details are requested) |

### Smoke Test & MySQL Verification
`RelationshipAndCapstoneTests.task5_capstoneVetClinicObjectGraphSmokeTest()` saved `Owner` (`kian`) with `Pet` (`MC-CAP-001` `Coco`), saved `Veterinarian` (`VET-8801` `Dr. Elena Ramos`), created `Appointment` (`2026-11-20`, `SCHEDULED`), and read back the full graph via `appointmentRepository.findByIdWithDetails(id)`.

Running `.\mvnw.cmd test` against `webdev2_week9` passed **`12/12`** tests (`PetIntegrationTests`: 3, `RelationshipAndCapstoneTests`: 5, `TasktrackerApplicationTests`: 4), and MySQL CLI confirmed all 11 tables and persisted capstone rows (`owners`, `pet`, `veterinarians`, `appointments`).
