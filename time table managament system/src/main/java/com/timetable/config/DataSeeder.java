package com.timetable.config;

import com.timetable.model.*;
import com.timetable.repository.*;
import com.timetable.service.TimetableService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalTime;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedDatabase(
            BatchRepository batchRepo,
            TeacherRepository teacherRepo,
            SubjectRepository subjectRepo,
            RoomRepository roomRepo,
            TimeSlotRepository timeSlotRepo,
            CourseAllocationRepository allocationRepo,
            TimetableService timetableService) {
        return args -> {
            if (batchRepo.count() > 0 || timeSlotRepo.count() > 0) {
                return;
            }

            // 1. Time Slots
            timeSlotRepo.saveAll(List.of(
                    new TimeSlot(1, "09:00 - 10:00", LocalTime.of(9, 0), LocalTime.of(10, 0), false),
                    new TimeSlot(2, "10:00 - 11:00", LocalTime.of(10, 0), LocalTime.of(11, 0), false),
                    new TimeSlot(3, "11:00 - 12:00", LocalTime.of(11, 0), LocalTime.of(12, 0), false),
                    new TimeSlot(4, "12:00 - 13:00", LocalTime.of(12, 0), LocalTime.of(13, 0), true), // Lunch Break
                    new TimeSlot(5, "13:00 - 14:00", LocalTime.of(13, 0), LocalTime.of(14, 0), false),
                    new TimeSlot(6, "14:00 - 15:00", LocalTime.of(14, 0), LocalTime.of(15, 0), false),
                    new TimeSlot(7, "15:00 - 16:00", LocalTime.of(15, 0), LocalTime.of(16, 0), false)
            ));

            // 2. Rooms
            roomRepo.saveAll(List.of(
                    new Room("LH-101", "Academic Block A", 60, Room.RoomType.LECTURE),
                    new Room("LH-102", "Academic Block A", 60, Room.RoomType.LECTURE),
                    new Room("LH-201", "Academic Block B", 45, Room.RoomType.LECTURE),
                    new Room("CS-Lab 1", "Tech Center", 40, Room.RoomType.LAB),
                    new Room("AI-Lab 2", "Tech Center", 40, Room.RoomType.LAB),
                    new Room("Sem-301", "Innovation Wing", 35, Room.RoomType.SEMINAR)
            ));

            // 3. Teachers
            Teacher t1 = teacherRepo.save(new Teacher("Dr. Ananya Sharma", "ananya.sharma@campus.edu", "Computer Science", "Algorithms & Systems", 18));
            Teacher t2 = teacherRepo.save(new Teacher("Prof. Vikram Rao", "vikram.rao@campus.edu", "Computer Science", "Spring Boot & Microservices", 18));
            Teacher t3 = teacherRepo.save(new Teacher("Dr. Meera Nair", "meera.nair@campus.edu", "Data Science", "Machine Learning & AI", 16));
            Teacher t4 = teacherRepo.save(new Teacher("Prof. Arjun Verma", "arjun.verma@campus.edu", "Computer Science", "Database Engineering", 18));
            Teacher t5 = teacherRepo.save(new Teacher("Ms. Priya Kulkarni", "priya.k@campus.edu", "Training & Soft Skills", "System Design & Architecture", 16));

            // 4. Subjects
            Subject s1 = subjectRepo.save(new Subject("CS301", "Data Structures & Algorithms", "Computer Science", 4, false, "#4f46e5"));
            Subject s2 = subjectRepo.save(new Subject("CS302", "Java & Spring Boot", "Computer Science", 4, false, "#0ea5e9"));
            Subject s3 = subjectRepo.save(new Subject("CS303L", "Full-Stack Lab", "Computer Science", 2, true, "#10b981"));
            Subject s4 = subjectRepo.save(new Subject("CS304", "Database Systems", "Computer Science", 3, false, "#f59e0b"));
            Subject s5 = subjectRepo.save(new Subject("AI401", "Applied Machine Learning", "Data Science", 3, false, "#8b5cf6"));
            Subject s6 = subjectRepo.save(new Subject("AI402L", "Deep Learning Lab", "Data Science", 2, true, "#ec4899"));
            Subject s7 = subjectRepo.save(new Subject("TR201", "System Design Workshop", "Training & Soft Skills", 2, false, "#14b8a6"));

            // 5. Batches
            Batch b1 = batchRepo.save(new Batch("CS-Sem4-A", "Computer Science", "Semester 4", 42));
            Batch b2 = batchRepo.save(new Batch("Java-Bootcamp-01", "Enterprise Training", "Cohort 2026", 32));
            Batch b3 = batchRepo.save(new Batch("AI-ML-Batch-A", "Data Science", "Semester 6", 35));

            // 6. Course Allocations
            allocationRepo.saveAll(List.of(
                    new CourseAllocation(b1, s1, t1, 4),
                    new CourseAllocation(b1, s2, t2, 4),
                    new CourseAllocation(b1, s3, t2, 2),
                    new CourseAllocation(b1, s4, t4, 3),
                    new CourseAllocation(b1, s7, t5, 2),

                    new CourseAllocation(b2, s2, t2, 4),
                    new CourseAllocation(b2, s3, t1, 2),
                    new CourseAllocation(b2, s4, t4, 3),
                    new CourseAllocation(b2, s7, t5, 2),

                    new CourseAllocation(b3, s5, t3, 4),
                    new CourseAllocation(b3, s6, t3, 2),
                    new CourseAllocation(b3, s4, t4, 3),
                    new CourseAllocation(b3, s1, t1, 3)
            ));

            // 7. Auto-generate initial conflict-free schedule
            timetableService.autoGenerate(null, true);
        };
    }
}
