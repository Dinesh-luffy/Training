package com.example.day8.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "courses")
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 120)
    private String title;

    protected Course() {}
    public Course(String code, String title) { this.code = code; this.title = title; }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
}
