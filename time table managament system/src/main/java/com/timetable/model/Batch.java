package com.timetable.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "batches")
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Batch name is required")
    @Column(nullable = false, unique = true)
    private String name;

    @NotBlank(message = "Department/Program is required")
    @Column(nullable = false)
    private String department;

    private String semester;

    @Min(value = 1, message = "Student count must be at least 1")
    private int studentCount = 30;

    public Batch() {
    }

    public Batch(String name, String department, String semester, int studentCount) {
        this.name = name;
        this.department = department;
        this.semester = semester;
        this.studentCount = studentCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String semester) {
        this.semester = semester;
    }

    public int getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(int studentCount) {
        this.studentCount = studentCount;
    }
}
