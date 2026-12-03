package com.example.day8.controller;

import com.example.day8.dto.Requests.CourseRequest;
import com.example.day8.dto.Views.CourseView;
import com.example.day8.entity.Course;
import com.example.day8.repository.CourseRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseRepository repo;
    public CourseController(CourseRepository repo) { this.repo = repo; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CourseView create(@Valid @RequestBody CourseRequest request) {
        Course c = repo.save(new Course(request.code(), request.title()));
        return view(c);
    }
    @GetMapping
    public List<CourseView> all() { return repo.findAll().stream().map(this::view).toList(); }
    private CourseView view(Course c) { return new CourseView(c.getId(), c.getCode(), c.getTitle()); }
}
