package com.example.ioc.Controller;

import com.example.ioc.Model.Student;
import com.example.ioc.Service.StudentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("students")
    public List<Student> getAllStudent() {
        return studentService.getAllStudents();
    }

    @GetMapping("students/{rno}")
    public Student getStudentByRollNO(@PathVariable("rno") int rollno) {
        return studentService.getStudentByRollNo(rollno);
    }

    @PostMapping("students")
    public String addStudent(@RequestBody Student std) {
        studentService.addStudent(std);
        return "added";
    }

    @PutMapping("students")
    public String updateStudent(@RequestBody Student std) {
        return studentService.updateStudent(std);
    }

    @DeleteMapping("students/{rno}")
    public String deleteById(@PathVariable("rno") int rollno) {
        return studentService.deleteStudentByRollNo(rollno);
    }
}
