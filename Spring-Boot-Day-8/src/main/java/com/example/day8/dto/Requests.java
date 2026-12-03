package com.example.day8.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class Requests {
    private Requests() {}
    public record DepartmentRequest(@NotBlank String name) {}
    public record StudentRequest(@NotBlank String name, @Email @NotBlank String email,
                                 @NotNull Long departmentId) {}
    public record CourseRequest(@NotBlank String code, @NotBlank String title) {}
    public record EnrollmentRequest(@NotNull Long studentId, @NotNull Long courseId, String grade) {}
}
