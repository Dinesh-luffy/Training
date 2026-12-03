package com.example.day8.controller;

import com.example.day8.dto.Requests.DepartmentRequest;
import com.example.day8.dto.Views.DepartmentView;
import com.example.day8.entity.Department;
import com.example.day8.repository.DepartmentRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentRepository repo;
    public DepartmentController(DepartmentRepository repo) { this.repo = repo; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DepartmentView create(@Valid @RequestBody DepartmentRequest request) {
        Department saved = repo.save(new Department(request.name()));
        return new DepartmentView(saved.getId(), saved.getName());
    }
    @GetMapping
    public List<DepartmentView> all() {
        return repo.findAll().stream().map(d -> new DepartmentView(d.getId(), d.getName())).toList();
    }
}
