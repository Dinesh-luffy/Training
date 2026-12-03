# Spring Boot Day 8 – Database Normalization

A Spring Boot REST API demonstrating relational database normalization using four related tables:
`departments`, `students`, `courses`, and `enrollments`.

## Why This Is Normalized
- Department details are stored once in `departments`; students store only `department_id`.
- Student details are stored once in `students`.
- Course details are stored once in `courses`.
- The many-to-many Student–Course relationship is represented by `enrollments`.
- Primary keys and foreign keys link the tables; a unique constraint prevents the same student from being enrolled in the same course twice.
- Columns store single values (1NF); entity facts are separated (2NF/3NF-oriented design).

## Technology
Java 17+, Spring Boot 3.4, Spring Web, Spring Data JPA, Validation, and H2 database.

H2 is embedded and file-backed, so no external MySQL installation is required. Data is stored under `./data`.

## Run Locally
Inside the `Spring-Boot-Day-8` folder, run:

```powershell
mvn spring-boot:run
```

The API runs at `http://localhost:8086`.

H2 console: `http://localhost:8086/h2-console`
- JDBC URL: `jdbc:h2:file:./data/day8db`
- User: `sa`
- Password: leave blank

## Endpoints
- `POST /api/departments` / `GET /api/departments`
- `POST /api/students` / `GET /api/students` / `GET /api/students/by-department/{departmentId}`
- `POST /api/courses` / `GET /api/courses`
- `POST /api/enrollments` / `GET /api/enrollments` / `GET /api/enrollments/by-student/{studentId}` / `DELETE /api/enrollments/{id}`

## Example PowerShell Requests

```powershell
$dept = @{ name = "Artificial Intelligence" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/departments" -Method POST -ContentType "application/json" -Body $dept

$student = @{ name = "Arun Kumar"; email = "arun@example.com"; departmentId = 1 } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/students" -Method POST -ContentType "application/json" -Body $student

$course = @{ code = "AI101"; title = "Introduction to AI" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/courses" -Method POST -ContentType "application/json" -Body $course

$enrollment = @{ studentId = 1; courseId = 1; grade = "A" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/enrollments" -Method POST -ContentType "application/json" -Body $enrollment
```
