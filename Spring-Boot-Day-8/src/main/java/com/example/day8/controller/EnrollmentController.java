package com.example.day8.controller;

import com.example.day8.dto.Requests.EnrollmentRequest;
import com.example.day8.dto.Views.EnrollmentView;
import com.example.day8.entity.*;
import com.example.day8.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {
    private final EnrollmentRepository enrollments;
    private final StudentRepository students;
    private final CourseRepository courses;
    public EnrollmentController(EnrollmentRepository enrollments, StudentRepository students, CourseRepository courses) {
        this.enrollments = enrollments; this.students = students; this.courses = courses;
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentView create(@Valid @RequestBody EnrollmentRequest request) {
        Student student = students.findById(request.studentId())
            .orElseThrow(() -> new IllegalArgumentException("Student not found: " + request.studentId()));
        Course course = courses.findById(request.courseId())
            .orElseThrow(() -> new IllegalArgumentException("Course not found: " + request.courseId()));
        return view(enrollments.save(new Enrollment(student, course, request.grade())));
    }
    @GetMapping
    public List<EnrollmentView> all() { return enrollments.findAll().stream().map(this::view).toList(); }
    @GetMapping("/by-student/{studentId}")
    public List<EnrollmentView> byStudent(@PathVariable Long studentId) {
        return enrollments.findByStudentId(studentId).stream().map(this::view).toList();
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!enrollments.existsById(id)) {
            throw new IllegalArgumentException("Enrollment not found: " + id);
        }
        enrollments.deleteById(id);
    }
    private EnrollmentView view(Enrollment e) {
        return new EnrollmentView(e.getId(), e.getStudent().getId(), e.getStudent().getName(),
            e.getCourse().getId(), e.getCourse().getTitle(), e.getEnrolledOn(), e.getGrade());
    }
}
