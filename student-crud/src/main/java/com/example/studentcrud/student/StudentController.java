package com.example.studentcrud.student;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/students")
public class StudentController {

    private final StudentRepository studentRepository;

    public StudentController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        String query = (q != null) ? q.trim() : "";
        var students = query.isEmpty()
                ? studentRepository.findAll()
                : studentRepository.findByNameContainingIgnoreCaseOrCourseContainingIgnoreCase(query, query);
        model.addAttribute("students", students);
        model.addAttribute("q", query);
        return "students/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("student", new Student());
        model.addAttribute("studentId", null);
        model.addAttribute("pageTitle", "Add student");
        return "students/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("student") Student student,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (student.getEmail() != null
                && studentRepository.existsByEmailIgnoreCase(student.getEmail())) {
            bindingResult.rejectValue("email", "duplicate", "A student with this email already exists");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Add student");
            return "students/form";
        }

        studentRepository.save(student);
        redirectAttributes.addFlashAttribute("successMessage", "Student added successfully.");
        return "redirect:/students";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("student", findStudent(id));
        model.addAttribute("studentId", id);
        model.addAttribute("pageTitle", "Edit student");
        return "students/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("student") Student student,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        Student existingStudent = findStudent(id);
        if (student.getEmail() != null
                && studentRepository.existsByEmailIgnoreCaseAndIdNot(student.getEmail(), id)) {
            bindingResult.rejectValue("email", "duplicate", "A student with this email already exists");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("studentId", id);
            model.addAttribute("pageTitle", "Edit student");
            return "students/form";
        }

        existingStudent.setName(student.getName());
        existingStudent.setEmail(student.getEmail());
        existingStudent.setCourse(student.getCourse());
        existingStudent.setAge(student.getAge());
        studentRepository.save(existingStudent);
        redirectAttributes.addFlashAttribute("successMessage", "Student updated successfully.");
        return "redirect:/students";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        studentRepository.delete(findStudent(id));
        redirectAttributes.addFlashAttribute("successMessage", "Student deleted successfully.");
        return "redirect:/students";
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

}
