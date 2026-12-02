package com.example.studentcrud.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class StudentSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @BeforeEach
    void clearStudents() {
        studentRepository.deleteAll();
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCanViewStudentsButCannotOpenAdminFormsOrCreateRecords() throws Exception {
        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(view().name("students/list"));

        mockMvc.perform(get("/students/new"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/students").with(csrf())
                        .param("name", "Taylor Student")
                        .param("email", "taylor@example.com")
                        .param("course", "Biology")
                        .param("age", "20"))
                .andExpect(status().isForbidden());

        assertThat(studentRepository.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateUpdateAndDeleteStudents() throws Exception {
        mockMvc.perform(post("/students").with(csrf())
                        .param("name", "Taylor Student")
                        .param("email", "taylor@example.com")
                        .param("course", "Biology")
                        .param("age", "20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/students"));

        Student student = studentRepository.findAll().get(0);
        assertThat(student.getName()).isEqualTo("Taylor Student");

        mockMvc.perform(post("/students/{id}", student.getId())
                        .with(csrf())
                        .param("name", "Taylor Updated")
                        .param("email", "taylor@example.com")
                        .param("course", "Chemistry")
                        .param("age", "21"))
                .andExpect(status().is3xxRedirection());

        assertThat(studentRepository.findById(student.getId()).orElseThrow().getCourse())
                .isEqualTo("Chemistry");

        mockMvc.perform(post("/students/{id}/delete", student.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(studentRepository.existsById(student.getId())).isFalse();
    }

    @Test
    @WithMockUser(roles = "USER")
    void searchFiltersStudentsByNameOrCourse() throws Exception {
        Student s1 = new Student();
        s1.setName("Alice Johnson");
        s1.setEmail("alice@example.com");
        s1.setCourse("Computer Science");
        s1.setAge(20);
        studentRepository.save(s1);

        Student s2 = new Student();
        s2.setName("Bob Smith");
        s2.setEmail("bob@example.com");
        s2.setCourse("Physics");
        s2.setAge(22);
        studentRepository.save(s2);

        mockMvc.perform(get("/students").param("q", "Computer"))
                .andExpect(status().isOk())
                .andExpect(view().name("students/list"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Alice Johnson")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Bob Smith"))));
    }
}
