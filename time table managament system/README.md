# ChronoFlow — Timetable Management System

A full-stack **Timetable Management System** built with **Java 17**, **Spring Boot 3**, **Spring Data JPA**, **H2 Database**, and an interactive modern dashboard UI.

## Key Features
- **Interactive Weekly Timetable Grid**: View schedules by **Batch**, **Teacher**, **Room**, or **Master View** (Monday–Friday, with optional Saturday toggle).
- **Drag-and-Drop Rescheduling**: Drag any class card to a different day or time slot with automatic server-side conflict validation.
- **Real-Time Conflict Detection**: Live checks prevent teacher double-booking, room double-booking, batch overlap, and scheduling during break intervals, plus soft warnings for room capacity and lab requirements.
- **Smart Auto-Scheduler**: Automatically builds conflict-free timetables from Course Allocations, prioritizing lab rooms and balancing sessions across the week.
- **Analytics & Workload Dashboard**: Track room utilization, faculty weekly teaching hours vs. limits, and batch allocation fulfillment.
- **Master Data CRUD**: Full management UI & REST APIs for Batches, Teachers, Subjects (with color tags & lab flags), Rooms, Time Slots, and Course Allocations.
- **Export & Print**: One-click CSV export and print-friendly layout, plus Dark / Light theme toggle.

## Run Locally
```bash
mvn spring-boot:run
```
Then open: [http://localhost:8080](http://localhost:8080)

H2 Database Console: [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:file:./data/timetabledb`, User: `sa`, Password: empty).

## Run Tests
```bash
mvn test
```
