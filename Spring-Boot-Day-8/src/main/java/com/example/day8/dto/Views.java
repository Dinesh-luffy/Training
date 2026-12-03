package com.example.day8.dto;

import java.time.LocalDate;

public final class Views {
    private Views() {}
    public record DepartmentView(Long id, String name) {}
    public record StudentView(Long id, String name, String email, Long departmentId, String departmentName) {}
    public record CourseView(Long id, String code, String title) {}
    public record EnrollmentView(Long id, Long studentId, String studentName, Long courseId,
                                 String courseTitle, LocalDate enrolledOn, String grade) {}
}
