package com.example.day8;

import com.example.day8.repository.CourseRepository;
import com.example.day8.repository.DepartmentRepository;
import com.example.day8.repository.EnrollmentRepository;
import com.example.day8.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:day8testdb;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class Day8IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EnrollmentRepository enrollments;
    @Autowired private StudentRepository students;
    @Autowired private CourseRepository courses;
    @Autowired private DepartmentRepository departments;

    @BeforeEach
    void cleanup() {
        enrollments.deleteAll();
        students.deleteAll();
        courses.deleteAll();
        departments.deleteAll();
    }

    @Test
    void normalizedRelationshipsAndQueriesWork() throws Exception {
        mockMvc.perform(post("/api/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computer Science\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Computer Science"));

        Long deptId = departments.findAll().get(0).getId();

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dinesh\",\"email\":\"dinesh@example.com\",\"departmentId\":" + deptId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentName").value("Computer Science"));

        Long studentId = students.findAll().get(0).getId();

        mockMvc.perform(get("/api/students/by-department/{id}", deptId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dinesh"));

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CS101\",\"title\":\"Database Normalization\"}"))
                .andExpect(status().isCreated());

        Long courseId = courses.findAll().get(0).getId();

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + ",\"courseId\":" + courseId + ",\"grade\":\"A\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grade").value("A"));

        // Duplicate enrollment should return 409 Conflict
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + ",\"courseId\":" + courseId + ",\"grade\":\"A\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/enrollments/by-student/{id}", studentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseTitle").value("Database Normalization"));
    }
}
