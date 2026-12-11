# WEBDEV2 — Lab 8: Database-Backed CRUD Application

**Name:** kian  
**Student ID:** 2511051  
**Repository:** https://github.com/kianqtyyy/WebDev2/tree/week8  
**Date:** 2026-12-09

---

## Task 1 — Create the Repository Interface

### `PetRepository.java`
```java
package com.example.tasktracker.repository;

import com.example.tasktracker.model.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PetRepository extends JpaRepository<Pet, Long> {

    List<Pet> findBySpeciesIgnoreCase(String species);

    List<Pet> findByNameContainingIgnoreCase(String keyword);

    @Query("SELECT DISTINCT p.species FROM Pet p")
    List<String> findAllSpecies();
}
```

### Verification (`PetDataSeeder` + `findAll()` / MySQL CLI)
`PetDataSeeder` seeds 3 clinic pets on startup when `petRepository.count() == 0`. Calling `GET /api/pets` (backed by `petRepository.findAll()`) and querying `webdev2_week8.pet` in MySQL 8.0.46 confirmed the seeded records with zero manual SQL written:
```text
+----+------------------+------------------+-------+---------+
| id | breed            | microchip_number | name  | species |
+----+------------------+------------------+-------+---------+
|  1 | Golden Retriever | MC-1001          | Buddy | Dog     |
|  2 | Siamese          | MC-1002          | Mochi | Cat     |
|  3 | Beagle           | MC-1003          | Bruno | Dog     |
+----+------------------+------------------+-------+---------+
```

---

## Task 2 — Full CRUD via Service Layer & REST Controller

### `PetService.java` (Key Snippets)
```java
@Service
public class PetService {
    private final PetRepository petRepository;

    public PetService(PetRepository petRepository) {
        this.petRepository = petRepository;
    }

    public Pet registerPet(Pet p) {
        if (p.getMicrochipNumber() == null || p.getMicrochipNumber().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Microchip number is required");
        }
        if (p.getName() == null || p.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet name is required");
        }
        if (p.getSpecies() == null || p.getSpecies().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Species is required");
        }
        return petRepository.save(p);
    }

    public List<Pet> getAllPets() {
        return petRepository.findAll();
    }

    public Pet getPetById(Long id) {
        return petRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pet with ID " + id + " not found"));
    }

    public Pet updatePet(Long id, Pet updated) {
        Pet existing = getPetById(id);
        existing.setMicrochipNumber(updated.getMicrochipNumber());
        existing.setName(updated.getName());
        existing.setSpecies(updated.getSpecies());
        existing.setBreed(updated.getBreed());
        return petRepository.save(existing);
    }

    public void removePet(Long id) {
        if (!petRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Pet with ID " + id + " not found");
        }
        petRepository.deleteById(id);
    }
}
```

### `PetController.java` (Endpoints)
- `POST /api/pets` → `201 Created`
- `GET /api/pets` → `200 OK`
- `GET /api/pets/{id}` → `200 OK` (`404 Not Found` if missing)
- `PUT /api/pets/{id}` → `200 OK` (`404 Not Found` if missing)
- `DELETE /api/pets/{id}` → `204 No Content` (`404 Not Found` if missing)

### Executed HTTP Request / Response Samples
1. **`POST /api/pets`** → **`201 Created`**
   ```json
   {"microchipNumber":"MC-2001","name":"Luna","species":"Cat","breed":"Persian","id":7}
   ```
2. **`GET /api/pets`** → **`200 OK`**
   ```json
   [
     {"microchipNumber":"MC-1001","name":"Buddy","species":"Dog","breed":"Golden Retriever","id":1},
     {"microchipNumber":"MC-1002","name":"Mochi","species":"Cat","breed":"Siamese","id":2},
     {"microchipNumber":"MC-1003","name":"Bruno","species":"Dog","breed":"Beagle","id":3}
   ]
   ```
3. **`GET /api/pets/7`** → **`200 OK`**
   ```json
   {"microchipNumber":"MC-2001","name":"Luna","species":"Cat","breed":"Persian","id":7}
   ```
4. **`PUT /api/pets/7`** → **`200 OK`**
   ```json
   {"microchipNumber":"MC-2001","name":"Luna","species":"Cat","breed":"Ragdoll","id":7}
   ```
5. **`DELETE /api/pets/7`** → **`204 No Content`**, followed by **`GET /api/pets/999`** → **`404 Not Found`**.

---

## Task 3 — Derived & Custom Query Methods

Added to `PetRepository`, wired through `PetService`, and exposed in `PetController`:
1. **`GET /api/pets/species?name=dog`** (`findBySpeciesIgnoreCase`):
   ```json
   [
     {"microchipNumber":"MC-1001","name":"Buddy","species":"Dog","breed":"Golden Retriever","id":1},
     {"microchipNumber":"MC-1003","name":"Bruno","species":"Dog","breed":"Beagle","id":3}
   ]
   ```
2. **`GET /api/pets/search?keyword=bud`** (`findByNameContainingIgnoreCase`):
   ```json
   [
     {"microchipNumber":"MC-1001","name":"Buddy","species":"Dog","breed":"Golden Retriever","id":1}
   ]
   ```
3. **`GET /api/pets/species-list`** (`@Query("SELECT DISTINCT p.species FROM Pet p")`):
   ```json
   ["Dog","Cat"]
   ```

---

## Task 4 — `@Transactional` and Rollback Verification

### `batchRegister` in `PetService.java`
```java
@Transactional
public void batchRegister(List<Pet> pets) {
    for (Pet p : pets) {
        petRepository.save(p);
    }
}
```

### Observed Behavior & SQL/MySQL Evidence
Sending `POST /api/pets/batch` with two pets sharing `microchipNumber` `"MC-RB-1"` returned **`409 Conflict`**:
```json
{
  "error": "Data integrity violation (transaction rolled back)",
  "detail": "Duplicate entry 'MC-RB-1' for key 'pet.UKk92of6wx70ej50626uc0vvdm7'"
}
```
In Hibernate's SQL logs (`spring.jpa.show-sql=true`, `logging.level.org.hibernate.SQL=DEBUG`):
- The first `petRepository.save(p)` immediately executed `insert into pet (breed, microchip_number, name, species) values (?, ?, ?, ?)` inside the open transaction because `GenerationType.IDENTITY` requires obtaining the auto-increment ID immediately.
- The second `petRepository.save(p)` executed a second `insert into pet ...`, triggering MySQL `ErrorCode: 1062, SQLState: 23000 (Duplicate entry)` → `DataIntegrityViolationException`.
- Because `batchRegister` is `@Transactional`, Spring's transaction manager rolled back the entire transaction when the runtime exception exited the service boundary. Querying `SELECT * FROM pet;` in `webdev2_week8` confirmed zero rows from the failed batch (`Temp1` / `MC-RB-1`) were committed—only the 3 original pets remained.

---

## Task 5 — Debugging a Persistence Error

### Defects Identified in the Broken Code
1. **Missing `@GeneratedValue(strategy = GenerationType.IDENTITY)` on `@Id private Long id`:** Saving a new `Pet` with `id == null` fails with `IdentifierGenerationException` because JPA has no ID generation strategy and expects a manually assigned primary key.
2. **Omitted `species` field on `Pet`:** Without `private String species;`, Hibernate creates no `species` column in `pet`, causing Task 3's derived query (`findBySpeciesIgnoreCase`) and JPQL query (`SELECT DISTINCT p.species FROM Pet p`) to fail during context startup (`QueryCreationException`).
3. **`p.setMicrochipNumber(null)` violating `@Column(nullable = false)` (and missing `name` / `species` NOT NULL values):** Passing `null` for `microchipNumber` violates the database `NOT NULL` constraint on `microchip_number` and also triggers service-level validation when called through `PetService.registerPet`.

### Three-Step Debugging Process
1. **Stack Trace:** Reproducing the null `microchipNumber` save on `PetRepository` produced:
   ```text
   org.springframework.dao.DataIntegrityViolationException: could not execute statement
     [Column 'microchip_number' cannot be null]
     [insert into pet (breed,microchip_number,name,species) values (?,?,?,?)];
     constraint [microchip_number]
   Caused by: java.sql.SQLIntegrityConstraintViolationException: Column 'microchip_number' cannot be null
   ```
   *(And without `@GeneratedValue`, Hibernate fails even earlier at ID assignment before any SQL is sent.)*
2. **SQL Log Confirmation:** With `spring.jpa.show-sql=true` and `logging.level.org.hibernate.SQL=DEBUG`, Hibernate logged the `insert into pet (breed, microchip_number, name, species) values (?, ?, ?, ?)` statement right before MySQL rejected the `NULL` value for `microchip_number`.
3. **Fix Applied:** Added `@GeneratedValue(strategy = GenerationType.IDENTITY)` to `Pet.id`, restored `@Column(nullable = false) private String species;` and `@Column(nullable = false) private String name;`, enforced non-blank validation in `PetService.registerPet(...)`, and verified with `.\mvnw.cmd test` (`7/7` tests passing across `PetIntegrationTests` and `TasktrackerApplicationTests`).
