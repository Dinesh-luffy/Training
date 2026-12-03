package com.example.day8.controller;

import com.example.day8.dto.Requests.StudentRequest;
import com.example.day8.dto.Views.StudentView;
import com.example.day8.entity.Department;
import com.example.day8.entity.Student;
import com.example.day8.repository.DepartmentRepository;
import com.example.day8.repository.StudentRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentRepository students;
    private final DepartmentRepository departments;
    public StudentController(StudentRepository students, DepartmentRepository departments) {
        this.students = students; this.departments = departments;
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public StudentView create(@Valid @RequestBody StudentRequest request) {
        Department department = departments.findById(request.departmentId())
            .orElseThrow(() -> new IllegalArgumentException("Department not found: " + request.departmentId()));
        return view(students.save(new Student(request.name(), request.email(), department)));
    }
    @GetMapping
    public List<StudentView> all() { return students.findAll().stream().map(this::view).toList(); }
    @GetMapping("/by-department/{departmentId}")
    public List<StudentView> byDepartment(@PathVariable Long departmentId) {
        return students.findByDepartmentId(departmentId).stream().map(this::view).toList();
    }
    private StudentView view(Student s) {
        return new StudentView(s.getId(), s.getName(), s.getEmail(),
            s.getDepartment().getId(), s.getDepartment().getName());
    }
}
